package io.github.johndoe3141.cinedex.data.auth

import io.github.johndoe3141.cinedex.data.TmdbConfig
import io.github.johndoe3141.cinedex.data.remote.TmdbAccessTokenBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbApiService
import io.github.johndoe3141.cinedex.data.remote.TmdbRequestTokenBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbRevokeTokenBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbV3SessionConvertBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbV4ApiService
import io.github.johndoe3141.cinedex.model.AuthState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Reactive UI state for TMDB v4 User Authentication.
 */
data class AuthUiState(
    val authState: AuthState = AuthState.SignedOut,
    val isLoading: Boolean = false,
    val hasPendingApproval: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Coordinates the 3-step TMDB v4 web-approval authentication flow:
 *   1. startSignIn()    -> POST /4/auth/request_token, persists pending token, returns browser URL
 *   2. User approves in Chrome Custom Tabs -> TMDB redirects back to cinedex://auth/callback
 *   3. completeSignIn() -> POST /4/auth/access_token, fetches @username, stores encrypted session
 */
class AuthRepository(
    private val storage: SecureAuthStorage,
    private val v3Api: TmdbApiService,
    private val v4Api: TmdbV4ApiService
) {

    private var cachedSession: StoredSession? = storage.loadSession()

    private val _uiState = MutableStateFlow(
        AuthUiState(
            authState = cachedSession?.let {
                AuthState.SignedIn(username = it.username, accountId = it.accountId)
            } ?: AuthState.SignedOut,
            hasPendingApproval = storage.getPendingRequestToken() != null
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun currentSession(): StoredSession? = cachedSession

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Step 1: Ask TMDB for a temporary request_token and build the browser approval URL.
     */
    suspend fun startSignIn(): Result<String> {
        if (!TmdbConfig.hasApiTokenConfigured) {
            val message = "Add TMDB_READ_ACCESS_TOKEN to local.properties before signing in."
            _uiState.update { it.copy(errorMessage = message) }
            return Result.failure(IllegalStateException(message))
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        return try {
            val response = v4Api.createRequestToken(
                TmdbRequestTokenBodyDto(redirectTo = TmdbConfig.AUTH_REDIRECT_URI)
            )
            val requestToken = response.requestToken?.takeIf { response.success && it.isNotBlank() }
                ?: error(response.statusMessage ?: "TMDB did not return a request token.")

            storage.savePendingRequestToken(requestToken)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hasPendingApproval = true,
                    errorMessage = null
                )
            }
            Result.success("https://www.themoviedb.org/auth/access?request_token=$requestToken")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Couldn't start TMDB sign-in."
                )
            }
            Result.failure(e)
        }
    }

    /**
     * Step 3: Exchange the approved request_token for a long-lived user access_token & account_id.
     */
    suspend fun completeSignIn(): Result<AuthState.SignedIn> {
        val pendingToken = storage.getPendingRequestToken()
        if (pendingToken.isNullOrBlank()) {
            val message = "No pending TMDB sign-in found. Tap Sign in with TMDB to start again."
            _uiState.update { it.copy(hasPendingApproval = false, errorMessage = message) }
            return Result.failure(IllegalStateException(message))
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        return try {
            val tokenResponse = v4Api.createAccessToken(
                TmdbAccessTokenBodyDto(requestToken = pendingToken)
            )
            val accessToken = tokenResponse.accessToken?.takeIf { tokenResponse.success && it.isNotBlank() }
            val accountId = tokenResponse.accountId?.takeIf { it.isNotBlank() }

            if (accessToken == null || accountId == null) {
                error(tokenResponse.statusMessage ?: "Approval wasn't completed on TMDB yet.")
            }

            // Optional enrichment: convert v4 access_token to v3 session_id to look up @username
            val (sessionIdV3, username) = fetchUsernameBestEffort(accessToken)

            val session = StoredSession(
                accessToken = accessToken,
                accountId = accountId,
                username = username,
                sessionIdV3 = sessionIdV3
            )
            storage.saveSession(session)
            cachedSession = session

            val signedIn = AuthState.SignedIn(username = session.username, accountId = session.accountId)
            _uiState.update {
                it.copy(
                    authState = signedIn,
                    isLoading = false,
                    hasPendingApproval = false,
                    errorMessage = null
                )
            }
            Result.success(signedIn)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage
                        ?: "Couldn't finish sign-in. Make sure you clicked Approve on TMDB."
                )
            }
            Result.failure(e)
        }
    }

    /**
     * Revokes the user's v4 access token on TMDB (best effort) and clears local encrypted storage.
     */
    suspend fun signOut() {
        val existing = cachedSession
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        if (existing != null && TmdbConfig.hasApiTokenConfigured) {
            runCatching {
                v4Api.deleteAccessToken(TmdbRevokeTokenBodyDto(accessToken = existing.accessToken))
            }
        }

        storage.clearSession()
        cachedSession = null
        _uiState.update {
            AuthUiState(authState = AuthState.SignedOut)
        }
    }

    private suspend fun fetchUsernameBestEffort(accessToken: String): Pair<String?, String> {
        return runCatching {
            val sessionResponse = v3Api.convertV4AccessToken(
                TmdbV3SessionConvertBodyDto(accessToken = accessToken)
            )
            val sessionId = sessionResponse.sessionId?.takeIf { sessionResponse.success && it.isNotBlank() }
                ?: return@runCatching null to "TMDB User"
            val account = v3Api.getAccountDetails(sessionId)
            val displayName = account.username.ifBlank { account.name.ifBlank { "TMDB User" } }
            sessionId to displayName
        }.getOrElse { null to "TMDB User" }
    }
}
