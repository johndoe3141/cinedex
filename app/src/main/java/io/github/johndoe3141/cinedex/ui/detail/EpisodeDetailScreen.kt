package io.github.johndoe3141.cinedex.ui.detail

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.model.AuthState
import io.github.johndoe3141.cinedex.model.CreditItem
import io.github.johndoe3141.cinedex.model.EpisodeDetail
import io.github.johndoe3141.cinedex.model.MediaAccountState
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import io.github.johndoe3141.cinedex.ui.components.RatingDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

private const val EPISODE_CAST_PREVIEW_LIMIT = 4
private const val EPISODE_CREW_PREVIEW_LIMIT = 3

/**
 * Full details for a single TV episode: still artwork, season/episode badge,
 * title, air date/runtime, rating, personal episode rating, overview, top cast & crew, and link to full cast & crew.
 */
@Composable
fun EpisodeDetailScreen(
    tvId: Int,
    seasonNumber: Int,
    episodeNumber: Int,
    repository: TmdbRepository,
    authState: AuthState,
    onSignInClick: () -> Unit,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onPersonClick: (Int) -> Unit,
    onFullCreditsClick: () -> Unit
) {
    var episode by remember { mutableStateOf<EpisodeDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }

    var accountState by remember { mutableStateOf(MediaAccountState()) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var showSignInPrompt by remember { mutableStateOf(false) }
    var isSubmittingRating by remember { mutableStateOf(false) }
    var ratingError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(tvId, seasonNumber, episodeNumber, retryCounter) {
        isLoading = true
        errorMessage = null
        try {
            episode = repository.getEpisodeDetail(tvId, seasonNumber, episodeNumber)
            if (episode == null) {
                errorMessage = "Episode not found."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to load episode details."
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(tvId, seasonNumber, episodeNumber, authState) {
        if (authState is AuthState.SignedIn) {
            try {
                accountState = repository.getEpisodeAccountState(tvId, seasonNumber, episodeNumber)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("CineDex", "Failed to load episode account_states", e)
                accountState = MediaAccountState()
            }
        } else {
            accountState = MediaAccountState()
        }
    }

    Scaffold(
        topBar = {
            CineDexTopAppBar(
                title = "S${seasonNumber}E${episodeNumber}",
                onHomeClick = onHomeClick,
                onBackClick = onBackClick
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val item = episode
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            errorMessage != null || item == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(errorMessage ?: "Episode unavailable.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { retryCounter++ }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                val castPreview = remember(item.cast) { item.cast.take(EPISODE_CAST_PREVIEW_LIMIT) }
                val crewPreview = remember(item.crew) { item.crew.take(EPISODE_CREW_PREVIEW_LIMIT) }
                val totalCreditsCount = item.cast.size + item.crew.size

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Wide 16:9 episode still banner
                    if (!item.stillUrl.isNullOrBlank()) {
                        item {
                            AsyncImage(
                                model = item.stillUrl,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }
                    }

                    // Season/Episode badge, Title, metadata, and Rating
                    item {
                        Column {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Season ${item.seasonNumber} • Episode ${item.episodeNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.headlineSmall
                            )

                            val metaParts = buildList {
                                item.airDate?.let { add("Aired $it") }
                                item.runtimeMinutes?.let { add("${it}m") }
                            }
                            if (metaParts.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = metaParts.joinToString(" • "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (item.rating > 0.0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Rating",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val voteText = if (item.voteCount > 0) " (${item.voteCount})" else ""
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", item.rating)} / 10$voteText",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            }
                        }
                    }

                    // Personal episode rating button
                    item {
                        val onRateClick: () -> Unit = {
                            if (authState is AuthState.SignedIn) {
                                ratingError = null
                                showRatingDialog = true
                            } else {
                                showSignInPrompt = true
                            }
                        }
                        val userRating = accountState.userRating
                        if (userRating != null) {
                            FilledTonalButton(
                                onClick = onRateClick,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    stringResource(
                                        R.string.action_your_rating,
                                        String.format(Locale.US, "%.1f", userRating)
                                    )
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRateClick,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.action_rate_episode))
                            }
                        }
                    }

                    // Episode Description
                    item {
                        Column {
                            Text(stringResource(R.string.section_description), style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(item.overview, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    // Top Cast preview
                    if (castPreview.isNotEmpty()) {
                        item {
                            Text(stringResource(R.string.section_top_cast), style = MaterialTheme.typography.titleMedium)
                        }
                        itemsIndexed(
                            items = castPreview,
                            key = { idx, member -> "ep-cast-$idx-${member.id}" }
                        ) { _, member ->
                            EpisodeCreditRow(
                                credit = member,
                                onClick = { onPersonClick(member.id) }
                            )
                        }
                    }

                    // Key Crew preview
                    if (crewPreview.isNotEmpty()) {
                        item {
                            Text(stringResource(R.string.section_key_crew), style = MaterialTheme.typography.titleMedium)
                        }
                        itemsIndexed(
                            items = crewPreview,
                            key = { idx, member -> "ep-crew-$idx-${member.id}" }
                        ) { _, member ->
                            EpisodeCreditRow(
                                credit = member,
                                onClick = { onPersonClick(member.id) }
                            )
                        }
                    }

                    // Link to Full Cast & Crew screen
                    if (totalCreditsCount > 0) {
                        item {
                            OutlinedButton(
                                onClick = onFullCreditsClick,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.action_full_cast_crew, totalCreditsCount))
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSignInPrompt) {
        AlertDialog(
            onDismissRequest = { showSignInPrompt = false },
            title = { Text("Sign in to TMDB") },
            text = { Text("Sign in with your TMDB account to rate individual episodes.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignInPrompt = false
                        onSignInClick()
                    }
                ) {
                    Text("Sign in with TMDB")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignInPrompt = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val currentEpisode = episode
    if (showRatingDialog && currentEpisode != null) {
        RatingDialog(
            title = "S${currentEpisode.seasonNumber}E${currentEpisode.episodeNumber}",
            initialRating = accountState.userRating,
            isSubmitting = isSubmittingRating,
            errorMessage = ratingError,
            onDismiss = { showRatingDialog = false },
            onSaveRating = { score ->
                coroutineScope.launch {
                    isSubmittingRating = true
                    ratingError = null
                    try {
                        repository.rateEpisode(tvId, seasonNumber, episodeNumber, score)
                        accountState = accountState.copy(userRating = score)
                        showRatingDialog = false
                        snackbarHostState.showSnackbar(
                            "Rated episode ${String.format(Locale.US, "%.1f", score)} / 10"
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ratingError = e.localizedMessage ?: "Couldn't save episode rating."
                    } finally {
                        isSubmittingRating = false
                    }
                }
            },
            onDeleteRating = {
                coroutineScope.launch {
                    isSubmittingRating = true
                    ratingError = null
                    try {
                        repository.deleteEpisodeRating(tvId, seasonNumber, episodeNumber)
                        accountState = accountState.copy(userRating = null)
                        showRatingDialog = false
                        snackbarHostState.showSnackbar("Episode rating removed")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ratingError = e.localizedMessage ?: "Couldn't remove rating."
                    } finally {
                        isSubmittingRating = false
                    }
                }
            }
        )
    }
}

@Composable
private fun EpisodeCreditRow(
    credit: CreditItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaThumbnail(
                imageUrl = credit.imageUrl,
                mediaType = MediaType.PERSON,
                contentDescription = credit.name,
                modifier = Modifier.size(44.dp),
                shape = CircleShape
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = credit.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = credit.role,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
