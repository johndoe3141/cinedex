package io.github.johndoe3141.cinedex.ui.detail

import android.net.Uri
import android.util.Log
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.TmdbConfig
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.model.AuthState
import io.github.johndoe3141.cinedex.model.CollectionSummary
import io.github.johndoe3141.cinedex.model.CreditItem
import io.github.johndoe3141.cinedex.model.MediaAccountState
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.SearchResultItem
import io.github.johndoe3141.cinedex.model.SeasonSummary
import io.github.johndoe3141.cinedex.model.TitleDetail
import io.github.johndoe3141.cinedex.model.UserList
import io.github.johndoe3141.cinedex.model.VideoItem
import io.github.johndoe3141.cinedex.model.WatchProviderItem
import io.github.johndoe3141.cinedex.model.WatchProvidersInfo
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import io.github.johndoe3141.cinedex.ui.components.RatingDialog
import io.github.johndoe3141.cinedex.ui.lists.ListEditorDialog
import io.github.johndoe3141.cinedex.ui.theme.DeepNavy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

private const val CAST_PREVIEW_LIMIT = 4
private const val CREW_PREVIEW_LIMIT = 3

@Composable
fun TitleDetailScreen(
    titleId: Int,
    mediaType: MediaType,
    repository: TmdbRepository,
    authState: AuthState,
    onSignInClick: () -> Unit,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onPersonClick: (Int) -> Unit,
    onFullCreditsClick: () -> Unit,
    onAllReviewsClick: () -> Unit = {},
    onSeasonClick: (Int) -> Unit,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit = { _, _ -> },
    onCollectionClick: (collectionId: Int) -> Unit = {}
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val openWebUrl: (String) -> Unit = { url ->
        runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(context, Uri.parse(url))
        }.onFailure {
            runCatching { uriHandler.openUri(url) }
        }
    }
    var detail by remember { mutableStateOf<TitleDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }

    // State for Watchlist, Favorite, Rating, and "Add to TMDB List"
    var accountState by remember { mutableStateOf(MediaAccountState()) }
    var isUpdatingWatchlist by remember { mutableStateOf(false) }
    var isUpdatingFavorite by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var isSubmittingRating by remember { mutableStateOf(false) }
    var ratingError by remember { mutableStateOf<String?>(null) }

    var showSignInPrompt by remember { mutableStateOf(false) }
    var showListPicker by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var userLists by remember { mutableStateOf<List<UserList>>(emptyList()) }
    var isLoadingUserLists by remember { mutableStateOf(false) }
    var listPickerError by remember { mutableStateOf<String?>(null) }
    var addingToListId by remember { mutableStateOf<Int?>(null) }
    var isCreatingAndAdding by remember { mutableStateOf(false) }
    var createListError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(titleId, mediaType, retryCounter) {
        isLoading = true
        errorMessage = null
        try {
            detail = repository.getTitleDetail(titleId, mediaType)
            if (detail == null) {
                errorMessage = "Title not found."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to load title details."
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(titleId, mediaType, authState) {
        if (authState is AuthState.SignedIn) {
            try {
                accountState = repository.getTitleAccountState(titleId, mediaType)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("CineDex", "Failed to load title account_states", e)
                accountState = MediaAccountState()
            }
        } else {
            accountState = MediaAccountState()
        }
    }

    LaunchedEffect(showListPicker) {
        if (showListPicker && authState is AuthState.SignedIn) {
            isLoadingUserLists = true
            listPickerError = null
            try {
                userLists = repository.getUserLists()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                listPickerError = e.localizedMessage ?: "Couldn't load your lists."
            } finally {
                isLoadingUserLists = false
            }
        }
    }

    Scaffold(
        topBar = {
            CineDexTopAppBar(
                title = detail?.title ?: mediaType.label,
                onHomeClick = onHomeClick,
                onBackClick = onBackClick
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val item = detail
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
                    Text(
                        text = errorMessage ?: "Title unavailable.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { retryCounter++ }) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                val castPreview = remember(item.cast) { item.cast.take(CAST_PREVIEW_LIMIT) }
                val crewPreview = remember(item.crew) { item.crew.take(CREW_PREVIEW_LIMIT) }
                val totalCreditsCount = item.cast.size + item.crew.size

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Optional wide backdrop banner
                    if (!item.backdropUrl.isNullOrBlank()) {
                        item {
                            AsyncImage(
                                model = item.backdropUrl,
                                contentDescription = "${item.title} backdrop",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }
                    }

                    // Header row with poster and key metadata
                    item {
                        Row(verticalAlignment = Alignment.Top) {
                            MediaThumbnail(
                                imageUrl = item.posterUrl,
                                mediaType = item.mediaType,
                                contentDescription = "${item.title} poster",
                                modifier = Modifier.size(width = 108.dp, height = 162.dp)
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                if (item.tagline.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.tagline,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!item.certification.isNullOrBlank()) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        ) {
                                            Text(
                                                text = item.certification,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${item.releaseYear} • ${item.runtimeOrSeasons}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (item.status.isNotBlank()) {
                                    Text(
                                        text = item.status,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.rating > 0.0) {
                                    Spacer(modifier = Modifier.height(6.dp))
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
                    }

                    // Genre tags
                    if (item.genres.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(item.genres) { genre ->
                                    AssistChip(onClick = {}, label = { Text(genre) })
                                }
                            }
                        }
                    }

                    // Watchlist, Rate, and "Add to TMDB List" action controls
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Watchlist toggle
                                val onWatchlistToggle: () -> Unit = {
                                    if (authState is AuthState.SignedIn) {
                                        val targetState = !accountState.isInWatchlist
                                        coroutineScope.launch {
                                            isUpdatingWatchlist = true
                                            try {
                                                repository.setWatchlist(titleId, mediaType, targetState)
                                                accountState = accountState.copy(isInWatchlist = targetState)
                                                snackbarHostState.showSnackbar(
                                                    if (targetState) "Added to Watchlist" else "Removed from Watchlist"
                                                )
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                snackbarHostState.showSnackbar(
                                                    e.localizedMessage ?: "Couldn't update Watchlist."
                                                )
                                            } finally {
                                                isUpdatingWatchlist = false
                                            }
                                        }
                                    } else {
                                        showSignInPrompt = true
                                    }
                                }

                                if (accountState.isInWatchlist) {
                                    FilledTonalButton(
                                        onClick = onWatchlistToggle,
                                        enabled = !isUpdatingWatchlist,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isUpdatingWatchlist) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.BookmarkAdded,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_in_watchlist), maxLines = 1)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onWatchlistToggle,
                                        enabled = !isUpdatingWatchlist,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isUpdatingWatchlist) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.BookmarkAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_watchlist), maxLines = 1)
                                    }
                                }

                                // Rate button
                                val onRateClick: () -> Unit = {
                                    if (authState is AuthState.SignedIn) {
                                        ratingError = null
                                        showRatingDialog = true
                                    } else {
                                        showSignInPrompt = true
                                    }
                                }

                                val currentRating = accountState.userRating
                                if (currentRating != null) {
                                    FilledTonalButton(
                                        onClick = onRateClick,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.action_rated_score,
                                                String.format(Locale.US, "%.1f", currentRating)
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onRateClick,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_rate), maxLines = 1)
                                    }
                                }

                                // Favorite (heart) toggle button
                                val addedFavMsg = stringResource(R.string.snackbar_added_favorite)
                                val removedFavMsg = stringResource(R.string.snackbar_removed_favorite)
                                val favContentDesc = stringResource(
                                    if (accountState.isFavorite) {
                                        R.string.action_remove_favorite
                                    } else {
                                        R.string.action_favorite
                                    }
                                )
                                val onFavoriteToggle: () -> Unit = {
                                    if (authState is AuthState.SignedIn) {
                                        val targetState = !accountState.isFavorite
                                        coroutineScope.launch {
                                            isUpdatingFavorite = true
                                            try {
                                                repository.setFavorite(titleId, mediaType, targetState)
                                                accountState = accountState.copy(isFavorite = targetState)
                                                snackbarHostState.showSnackbar(
                                                    if (targetState) addedFavMsg else removedFavMsg
                                                )
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                snackbarHostState.showSnackbar(
                                                    e.localizedMessage ?: "Couldn't update Favorites."
                                                )
                                            } finally {
                                                isUpdatingFavorite = false
                                            }
                                        }
                                    } else {
                                        showSignInPrompt = true
                                    }
                                }

                                if (accountState.isFavorite) {
                                    FilledTonalIconButton(
                                        onClick = onFavoriteToggle,
                                        enabled = !isUpdatingFavorite
                                    ) {
                                        if (isUpdatingFavorite) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = favContentDesc,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedIconButton(
                                        onClick = onFavoriteToggle,
                                        enabled = !isUpdatingFavorite
                                    ) {
                                        if (isUpdatingFavorite) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.FavoriteBorder,
                                                contentDescription = favContentDesc
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (authState is AuthState.SignedIn) {
                                        showListPicker = true
                                    } else {
                                        showSignInPrompt = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.action_add_to_custom_list))
                            }
                        }
                    }

                    // Overview
                    item {
                        Column {
                            Text(stringResource(R.string.section_overview), style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(item.overview, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    // Trailers & Videos horizontal strip
                    if (item.videos.isNotEmpty()) {
                        item {
                            Column {
                                Text(
                                    text = stringResource(R.string.section_trailers_videos),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(
                                        items = item.videos,
                                        key = { idx, video -> "video-$idx-${video.id}" }
                                    ) { _, video ->
                                        VideoThumbnailCard(
                                            video = video,
                                            onClick = {
                                                runCatching { uriHandler.openUri(video.youtubeUrl) }
                                                    .onFailure { openWebUrl(video.youtubeUrl) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Movie Collection / Franchise banner
                    val collection = item.collection
                    if (collection != null) {
                        item {
                            CollectionBannerCard(
                                collection = collection,
                                onClick = { onCollectionClick(collection.id) }
                            )
                        }
                    }

                    // TV Seasons carousel
                    if (item.mediaType == MediaType.TV && item.seasons.isNotEmpty()) {
                        item {
                            Column {
                                Text(
                                    text = stringResource(R.string.seasons_header, item.seasons.size),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(
                                        items = item.seasons,
                                        key = { idx, season -> "season-$idx-${season.seasonNumber}" }
                                    ) { _, season ->
                                        SeasonCard(
                                            season = season,
                                            onClick = { onSeasonClick(season.seasonNumber) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Top Cast preview
                    if (castPreview.isNotEmpty()) {
                        item {
                            Text(stringResource(R.string.section_top_cast), style = MaterialTheme.typography.titleMedium)
                        }
                        itemsIndexed(
                            items = castPreview,
                            key = { idx, castMember -> "cast-$idx-${castMember.id}" }
                        ) { _, castMember ->
                            CreditRow(credit = castMember, onClick = { onPersonClick(castMember.id) })
                        }
                    }

                    // Key Crew preview
                    if (crewPreview.isNotEmpty()) {
                        item {
                            Text(stringResource(R.string.section_key_crew), style = MaterialTheme.typography.titleMedium)
                        }
                        itemsIndexed(
                            items = crewPreview,
                            key = { idx, crewMember -> "crew-$idx-${crewMember.id}" }
                        ) { _, crewMember ->
                            CreditRow(credit = crewMember, onClick = { onPersonClick(crewMember.id) })
                        }
                    }

                    // Full Cast & Crew button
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

                    // Live "Where to Watch" card powered by TMDB / JustWatch
                    item {
                        WatchProvidersCard(watchProviders = item.watchProviders)
                    }

                    // TMDB Reviews preview + Discussions link
                    item {
                        Text(
                            text = if (item.totalReviewCount > 0) {
                                stringResource(R.string.reviews_header_count, item.totalReviewCount)
                            } else {
                                stringResource(R.string.section_reviews)
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    if (item.reviewsPreview.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(R.string.reviews_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = item.reviewsPreview,
                            key = { idx, review -> "review-preview-$idx-${review.id}" }
                        ) { _, review ->
                            ReviewCard(review = review)
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (item.totalReviewCount > 0) {
                                OutlinedButton(
                                    onClick = onAllReviewsClick,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.action_see_all_reviews, item.totalReviewCount))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    openWebUrl(
                                        TmdbConfig.tmdbDiscussUrl(
                                            id = titleId,
                                            isMovie = mediaType == MediaType.MOVIE
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forum,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.action_discussions_tmdb))
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // "More Like This" per-title recommendations carousel
                    if (item.recommendations.isNotEmpty()) {
                        item {
                            Column {
                                Text(
                                    text = stringResource(R.string.section_more_like_this),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(
                                        items = item.recommendations,
                                        key = { idx, rec -> "rec-$idx-${rec.mediaType.name}-${rec.id}" }
                                    ) { _, rec ->
                                        RecommendationPosterCard(
                                            item = rec,
                                            onClick = { onTitleClick(rec.id, rec.mediaType) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Prompt to sign in when user taps Watchlist, Rate, or Add to List while signed out
    if (showSignInPrompt) {
        AlertDialog(
            onDismissRequest = { showSignInPrompt = false },
            title = { Text("Sign in to TMDB") },
            text = {
                Text("Sign in with your TMDB account to rate titles, manage your Watchlist, and save to custom lists.")
            },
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

    // Movie / TV Rating dialog
    val currentTitle = detail
    if (showRatingDialog && currentTitle != null) {
        RatingDialog(
            title = currentTitle.title,
            initialRating = accountState.userRating,
            isSubmitting = isSubmittingRating,
            errorMessage = ratingError,
            onDismiss = { showRatingDialog = false },
            onSaveRating = { score ->
                coroutineScope.launch {
                    isSubmittingRating = true
                    ratingError = null
                    val wasInWatchlist = accountState.isInWatchlist
                    try {
                        repository.rateTitle(titleId, mediaType, score)
                        // TMDB automatically removes a title from Watchlist when you rate it
                        accountState = accountState.copy(
                            userRating = score,
                            isInWatchlist = false
                        )
                        showRatingDialog = false
                        val formatted = String.format(Locale.US, "%.1f", score)
                        snackbarHostState.showSnackbar(
                            if (wasInWatchlist) {
                                "Rated $formatted / 10 (removed from Watchlist by TMDB)"
                            } else {
                                "Rated $formatted / 10"
                            }
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ratingError = e.localizedMessage ?: "Couldn't save rating."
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
                        repository.deleteTitleRating(titleId, mediaType)
                        accountState = accountState.copy(userRating = null)
                        showRatingDialog = false
                        snackbarHostState.showSnackbar("Rating removed")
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

    // Picker dialog showing user's TMDB lists + quick "+ New List" option
    if (showListPicker) {
        AlertDialog(
            onDismissRequest = { if (addingToListId == null) showListPicker = false },
            title = { Text("Save to TMDB List") },
            text = {
                when {
                    isLoadingUserLists -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    listPickerError != null -> {
                        Text(
                            text = listPickerError ?: "Couldn't load your lists.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    userLists.isEmpty() -> {
                        Text(
                            text = "You don't have any TMDB lists yet. Tap \"+ New List\" below to create one and add this title!",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                            items(userLists, key = { it.id }) { list ->
                                val isAddingThis = addingToListId == list.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = addingToListId == null) {
                                            coroutineScope.launch {
                                                addingToListId = list.id
                                                try {
                                                    repository.addItemToList(list.id, titleId, mediaType)
                                                    showListPicker = false
                                                    snackbarHostState.showSnackbar("Added to \"${list.name}\"")
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    listPickerError = e.localizedMessage ?: "Couldn't add item."
                                                } finally {
                                                    addingToListId = null
                                                }
                                            }
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = list.name,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${list.itemCount} ${if (list.itemCount == 1) "item" else "items"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isAddingThis) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (list.isPublic) Icons.Default.Public else Icons.Default.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showListPicker = false
                        createListError = null
                        showCreateListDialog = true
                    },
                    enabled = addingToListId == null
                ) {
                    Text("+ New List")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showListPicker = false },
                    enabled = addingToListId == null
                ) {
                    Text("Close")
                }
            }
        )
    }

    // Create new list & immediately add this title to it
    if (showCreateListDialog) {
        ListEditorDialog(
            dialogTitle = "Create List & Save Title",
            confirmLabel = "Create & Add",
            isSubmitting = isCreatingAndAdding,
            errorMessage = createListError,
            onDismiss = { showCreateListDialog = false },
            onConfirm = { name, description, isPublic ->
                coroutineScope.launch {
                    isCreatingAndAdding = true
                    createListError = null
                    try {
                        val newListId = repository.createList(name, description, isPublic)
                        repository.addItemToList(newListId, titleId, mediaType)
                        showCreateListDialog = false
                        snackbarHostState.showSnackbar("Created \"$name\" and added title")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        createListError = e.localizedMessage ?: "Couldn't create list."
                    } finally {
                        isCreatingAndAdding = false
                    }
                }
            }
        )
    }
}

@Composable
private fun WatchProvidersCard(
    watchProviders: WatchProvidersInfo?
) {
    val uriHandler = LocalUriHandler.current

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val title = if (watchProviders != null) {
                stringResource(R.string.where_to_watch_region, watchProviders.regionCode)
            } else {
                stringResource(R.string.section_where_to_watch)
            }
            Text(text = title, style = MaterialTheme.typography.titleMedium)

            if (watchProviders == null || !watchProviders.hasAnyProviders) {
                Text(
                    text = stringResource(R.string.where_to_watch_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (watchProviders.stream.isNotEmpty()) {
                    ProviderRowGroup(label = stringResource(R.string.where_to_watch_stream), providers = watchProviders.stream)
                }
                if (watchProviders.rent.isNotEmpty()) {
                    ProviderRowGroup(label = stringResource(R.string.where_to_watch_rent), providers = watchProviders.rent)
                }
                if (watchProviders.buy.isNotEmpty()) {
                    ProviderRowGroup(label = stringResource(R.string.where_to_watch_buy), providers = watchProviders.buy)
                }
            }

            HorizontalDivider()

            // Mandatory JustWatch logo attribution & country-specific deep link
            val deepLink = watchProviders?.justWatchLink
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = if (!deepLink.isNullOrBlank()) {
                        Modifier.clickable { uriHandler.openUri(deepLink) }
                    } else {
                        Modifier
                    }
                ) {
                    Text(
                        text = stringResource(R.string.powered_by),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = DeepNavy
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_justwatch_logo),
                            contentDescription = "JustWatch logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .height(16.dp)
                        )
                    }
                }
                if (!deepLink.isNullOrBlank()) {
                    TextButton(
                        onClick = { uriHandler.openUri(deepLink) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(stringResource(R.string.view_options))
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open watch options on TMDB / JustWatch",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderRowGroup(
    label: String,
    providers: List<WatchProviderItem>
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(providers, key = { "$label-${it.id}" }) { provider ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(56.dp)
                ) {
                    if (!provider.logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = provider.logoUrl,
                            contentDescription = provider.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoThumbnailCard(
    video: VideoItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(224.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Dark scrim + crimson play circle overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.action_watch_trailer),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = video.type,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = video.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CollectionBannerCard(
    collection: CollectionSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaThumbnail(
                imageUrl = collection.posterUrl ?: collection.backdropUrl,
                mediaType = MediaType.MOVIE,
                contentDescription = collection.name,
                modifier = Modifier.size(width = 52.dp, height = 76.dp),
                shape = MaterialTheme.shapes.small
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.collection_part_of_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.collection_view_all),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecommendationPosterCard(
    item: SearchResultItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(126.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            MediaThumbnail(
                imageUrl = item.imageUrl,
                mediaType = item.mediaType,
                contentDescription = item.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(182.dp),
                shape = MaterialTheme.shapes.small
            )
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.rating != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonCard(
    season: SeasonSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(124.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            MediaThumbnail(
                imageUrl = season.posterUrl,
                mediaType = MediaType.TV,
                contentDescription = season.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                shape = MaterialTheme.shapes.small
            )
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = season.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildList {
                    season.airYear?.let { add(it) }
                    if (season.episodeCount > 0) {
                        add("${season.episodeCount} ${if (season.episodeCount == 1) "ep" else "eps"}")
                    }
                }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditRow(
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
                val roleLine = buildString {
                    append(credit.role)
                    credit.episodeCount?.let { count ->
                        append(" • ")
                        append("$count ${if (count == 1) "ep" else "eps"}")
                    }
                }
                Text(
                    text = roleLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
