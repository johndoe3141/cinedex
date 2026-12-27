package io.github.johndoe3141.cinedex

import android.app.LocaleManager
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.johndoe3141.cinedex.data.FakeTmdbRepository
import io.github.johndoe3141.cinedex.data.RealTmdbRepository
import io.github.johndoe3141.cinedex.data.ThemeMode
import io.github.johndoe3141.cinedex.data.TmdbConfig
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.data.UserPreferences
import io.github.johndoe3141.cinedex.data.auth.AuthRepository
import io.github.johndoe3141.cinedex.data.auth.SecureAuthStorage
import io.github.johndoe3141.cinedex.data.remote.TmdbNetworkClient
import io.github.johndoe3141.cinedex.ui.navigation.TmdbApp
import io.github.johndoe3141.cinedex.ui.theme.CineDexTheme
import kotlinx.coroutines.launch

/**
 * The single Activity entry point for CineDex.
 */
class MainActivity : ComponentActivity() {

    private val userPreferences: UserPreferences by lazy {
        UserPreferences(applicationContext)
    }

    private val authRepository: AuthRepository by lazy {
        AuthRepository(
            storage = SecureAuthStorage(applicationContext),
            v3Api = TmdbNetworkClient.apiService,
            v4Api = TmdbNetworkClient.v4ApiService
        )
    }

    private val repository: TmdbRepository by lazy {
        if (TmdbConfig.hasApiTokenConfigured) {
            RealTmdbRepository(
                api = TmdbNetworkClient.apiService,
                v4Api = TmdbNetworkClient.v4ApiService,
                settingsProvider = { userPreferences.currentSettings },
                sessionProvider = { authRepository.currentSession() }
            )
        } else {
            FakeTmdbRepository()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleAuthDeepLink(intent)

        setContent {
            val settings by userPreferences.settings.collectAsStateWithLifecycle()
            val authUiState by authRepository.uiState.collectAsStateWithLifecycle()
            val isDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            CineDexTheme(darkTheme = isDarkTheme) {
                TmdbApp(
                    repository = repository,
                    userPreferences = userPreferences,
                    authUiState = authUiState,
                    onLanguageChange = ::applyAppLanguage,
                    onSignInClick = ::startTmdbSignIn,
                    onCompleteSignInClick = {
                        lifecycleScope.launch { authRepository.completeSignIn() }
                    },
                    onSignOutClick = {
                        lifecycleScope.launch { authRepository.signOut() }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthDeepLink(intent)
    }

    private fun applyAppLanguage(languageOverride: String) {
        userPreferences.setLanguageOverride(languageOverride)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = getSystemService(LocaleManager::class.java)
            localeManager?.applicationLocales = if (languageOverride.isBlank()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(languageOverride)
            }
        }
    }

    private fun startTmdbSignIn() {
        lifecycleScope.launch {
            authRepository.startSignIn().onSuccess { approvalUrl ->
                val customTabsIntent = CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .build()
                customTabsIntent.launchUrl(this@MainActivity, Uri.parse(approvalUrl))
            }
        }
    }

    private fun handleAuthDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "cinedex" && data.host == "auth") {
            // Clear the deep-link URI immediately so screen rotation doesn't re-run it
            intent.data = null
            lifecycleScope.launch {
                authRepository.completeSignIn()
            }
        }
    }
}
