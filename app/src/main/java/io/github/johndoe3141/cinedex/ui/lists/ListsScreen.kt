package io.github.johndoe3141.cinedex.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.FakeTmdbRepository
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.data.auth.AuthUiState
import io.github.johndoe3141.cinedex.model.AuthState
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.RatedItem
import io.github.johndoe3141.cinedex.model.RatedItemType
import io.github.johndoe3141.cinedex.model.SearchResultItem
import io.github.johndoe3141.cinedex.model.UserList
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import io.github.johndoe3141.cinedex.ui.theme.CineDexTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

private enum class WatchlistFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    TV("TV Shows")
}

private enum class RatingsFilter {
    ALL,
    MOVIES,
    TV,
    EPISODES
}

/**
 * Displays the user's TMDB sign-in status, custom v4 Lists, TMDB Watchlist, and personal Ratings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    repository: TmdbRepository,
    authUiState: AuthUiState,
    onSignInClick: () -> Unit,
    onCompleteSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onListClick: (listId: Int) -> Unit,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit,
    onEpisodeClick: (tvId: Int, seasonNumber: Int, episodeNumber: Int) -> Unit = { _, _, _ -> },
    onHomeClick: () -> Unit = {}
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = Lists, 1 = Watchlist, 2 = Favorites, 3 = Ratings, 4 = For You
    var watchlistFilter by remember { mutableStateOf(WatchlistFilter.ALL) }
    var favoritesFilter by remember { mutableStateOf(WatchlistFilter.ALL) }
    var ratingsFilter by remember { mutableStateOf(RatingsFilter.ALL) }
    var recsFilter by remember { mutableStateOf(WatchlistFilter.ALL) }

    var lists by remember { mutableStateOf<List<UserList>>(emptyList()) }
    var watchlist by remember { mutableStateOf<List<SearchResultItem>>(emptyList()) }
    var favorites by remember { mutableStateOf<List<SearchResultItem>>(emptyList()) }
    var ratedItems by remember { mutableStateOf<List<RatedItem>>(emptyList()) }
    var recommendations by remember { mutableStateOf<List<SearchResultItem>>(emptyList()) }
    var isLoadingData by remember { mutableStateOf(false) }
    var dataError by remember { mutableStateOf<String?>(null) }
    var refreshCounter by remember { mutableIntStateOf(0) }
    var removingWatchlistKey by remember { mutableStateOf<String?>(null) }
    var removingFavoriteKey by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var isCreatingList by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val authState = authUiState.authState

    // Refresh when returning from ListDetailScreen, TitleDetailScreen, or EpisodeDetailScreen
    LifecycleResumeEffect(authState) {
        if (authState is AuthState.SignedIn) {
            refreshCounter++
        }
        onPauseOrDispose {}
    }

    LaunchedEffect(authState, refreshCounter) {
        if (authState is AuthState.SignedIn) {
            isLoadingData = true
            dataError = null
            try {
                coroutineScope {
                    val listsDeferred = async { repository.getUserLists() }
                    val watchlistDeferred = async { repository.getWatchlist() }
                    val favoritesDeferred = async { repository.getFavorites() }
                    val ratingsDeferred = async { repository.getRatedItems() }
                    val recsDeferred = async { repository.getPersonalRecommendations() }
                    lists = listsDeferred.await()
                    watchlist = watchlistDeferred.await()
                    favorites = favoritesDeferred.await()
                    ratedItems = ratingsDeferred.await()
                    recommendations = recsDeferred.await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                dataError = e.localizedMessage ?: "Couldn't load your TMDB lists."
            } finally {
                isLoadingData = false
            }
        } else {
            lists = emptyList()
            watchlist = emptyList()
            favorites = emptyList()
            ratedItems = emptyList()
            recommendations = emptyList()
            dataError = null
            isLoadingData = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            CineDexTopAppBar(
                title = stringResource(R.string.lists_screen_title),
                onHomeClick = onHomeClick
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (authState is AuthState.SignedIn && selectedTabIndex == 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        createError = null
                        showCreateDialog = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.lists_new_button)) }
                )
            }
        }
    ) { innerPadding ->
        when (authState) {
            is AuthState.SignedOut -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.lists_sign_in_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.lists_sign_in_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (authUiState.errorMessage != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authUiState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onSignInClick,
                        enabled = !authUiState.isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (authUiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(stringResource(R.string.lists_connecting))
                        } else {
                            Text(stringResource(R.string.action_sign_in_tmdb))
                        }
                    }

                    if (authUiState.hasPendingApproval && !authUiState.isLoading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onCompleteSignInClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.lists_complete_sign_in))
                        }
                    }
                }
            }

            is AuthState.SignedIn -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Compact signed-in account bar
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.lists_signed_in_as, authState.username),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.lists_account_connected),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { refreshCounter++ },
                                enabled = !isLoadingData
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh"
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOutClick,
                                enabled = !authUiState.isLoading
                            ) {
                                Text(stringResource(R.string.action_sign_out))
                            }
                        }
                    }

                    PrimaryScrollableTabRow(
                        selectedTabIndex = selectedTabIndex,
                        edgePadding = 16.dp
                    ) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = {
                                Text(
                                    text = stringResource(R.string.lists_tab_custom, lists.size),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = {
                                Text(
                                    text = stringResource(R.string.lists_tab_watchlist, watchlist.size),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 2,
                            onClick = { selectedTabIndex = 2 },
                            text = {
                                Text(
                                    text = stringResource(R.string.lists_tab_favorites, favorites.size),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 3,
                            onClick = { selectedTabIndex = 3 },
                            text = {
                                Text(
                                    text = stringResource(R.string.lists_tab_ratings, ratedItems.size),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        Tab(
                            selected = selectedTabIndex == 4,
                            onClick = { selectedTabIndex = 4 },
                            text = {
                                Text(
                                    text = stringResource(R.string.lists_tab_for_you),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }

                    when {
                        isLoadingData && lists.isEmpty() && watchlist.isEmpty() && favorites.isEmpty() && ratedItems.isEmpty() && recommendations.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        dataError != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = dataError ?: "Failed to load TMDB data.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { refreshCounter++ }) {
                                    Text("Retry")
                                }
                            }
                        }

                        selectedTabIndex == 0 -> {
                            // --- Tab 0: Custom Lists ---
                            if (lists.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(R.string.lists_empty_custom_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.lists_empty_custom_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(lists, key = { it.id }) { userList ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onListClick(userList.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = userList.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Icon(
                                                            imageVector = if (userList.isPublic) {
                                                                Icons.Default.Public
                                                            } else {
                                                                Icons.Default.Lock
                                                            },
                                                            contentDescription = if (userList.isPublic) "Public" else "Private",
                                                            modifier = Modifier.size(16.dp),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (userList.description.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = userList.description,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = "${userList.itemCount} ${if (userList.itemCount == 1) "item" else "items"}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Open list",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        selectedTabIndex == 1 -> {
                            // --- Tab 1: TMDB Watchlist ---
                            val filteredWatchlist = remember(watchlist, watchlistFilter) {
                                when (watchlistFilter) {
                                    WatchlistFilter.ALL -> watchlist
                                    WatchlistFilter.MOVIES -> watchlist.filter { it.mediaType == MediaType.MOVIE }
                                    WatchlistFilter.TV -> watchlist.filter { it.mediaType == MediaType.TV }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(WatchlistFilter.entries) { filter ->
                                        val label = when (filter) {
                                            WatchlistFilter.ALL -> stringResource(R.string.filter_all)
                                            WatchlistFilter.MOVIES -> stringResource(R.string.filter_movies)
                                            WatchlistFilter.TV -> stringResource(R.string.filter_tv_shows)
                                        }
                                        FilterChip(
                                            selected = watchlistFilter == filter,
                                            onClick = { watchlistFilter = filter },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                if (filteredWatchlist.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lists_empty_watchlist_title),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.lists_empty_watchlist_body),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(
                                            items = filteredWatchlist,
                                            key = { idx, item -> "wl-$idx-${item.mediaType.name}-${item.id}" }
                                        ) { _, item ->
                                            val itemKey = "${item.mediaType.name}-${item.id}"
                                            WatchlistItemRow(
                                                item = item,
                                                isRemoving = removingWatchlistKey == itemKey,
                                                onClick = { onTitleClick(item.id, item.mediaType) },
                                                onRemoveClick = {
                                                    coroutineScope.launch {
                                                        removingWatchlistKey = itemKey
                                                        try {
                                                            repository.setWatchlist(item.id, item.mediaType, false)
                                                            watchlist = watchlist.filterNot {
                                                                it.id == item.id && it.mediaType == item.mediaType
                                                            }
                                                            snackbarHostState.showSnackbar(
                                                                "Removed \"${item.title}\" from Watchlist"
                                                            )
                                                        } catch (e: CancellationException) {
                                                            throw e
                                                        } catch (e: Exception) {
                                                            snackbarHostState.showSnackbar(
                                                                e.localizedMessage ?: "Couldn't update Watchlist."
                                                            )
                                                        } finally {
                                                            removingWatchlistKey = null
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        selectedTabIndex == 2 -> {
                            // --- Tab 2: TMDB Favorites ---
                            val filteredFavorites = remember(favorites, favoritesFilter) {
                                when (favoritesFilter) {
                                    WatchlistFilter.ALL -> favorites
                                    WatchlistFilter.MOVIES -> favorites.filter { it.mediaType == MediaType.MOVIE }
                                    WatchlistFilter.TV -> favorites.filter { it.mediaType == MediaType.TV }
                                }
                            }
                            val removedFavSnackbar = stringResource(R.string.snackbar_removed_favorite)

                            Column(modifier = Modifier.fillMaxSize()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(WatchlistFilter.entries) { filter ->
                                        val label = when (filter) {
                                            WatchlistFilter.ALL -> stringResource(R.string.filter_all)
                                            WatchlistFilter.MOVIES -> stringResource(R.string.filter_movies)
                                            WatchlistFilter.TV -> stringResource(R.string.filter_tv_shows)
                                        }
                                        FilterChip(
                                            selected = favoritesFilter == filter,
                                            onClick = { favoritesFilter = filter },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                if (filteredFavorites.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lists_empty_favorites_title),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.lists_empty_favorites_body),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(
                                            items = filteredFavorites,
                                            key = { idx, item -> "fav-$idx-${item.mediaType.name}-${item.id}" }
                                        ) { _, item ->
                                            val itemKey = "${item.mediaType.name}-${item.id}"
                                            WatchlistItemRow(
                                                item = item,
                                                isRemoving = removingFavoriteKey == itemKey,
                                                removeIcon = Icons.Default.Favorite,
                                                removeIconTint = MaterialTheme.colorScheme.primary,
                                                removeContentDescription = stringResource(R.string.action_remove_favorite),
                                                onClick = { onTitleClick(item.id, item.mediaType) },
                                                onRemoveClick = {
                                                    coroutineScope.launch {
                                                        removingFavoriteKey = itemKey
                                                        try {
                                                            repository.setFavorite(item.id, item.mediaType, false)
                                                            favorites = favorites.filterNot {
                                                                it.id == item.id && it.mediaType == item.mediaType
                                                            }
                                                            snackbarHostState.showSnackbar(removedFavSnackbar)
                                                        } catch (e: CancellationException) {
                                                            throw e
                                                        } catch (e: Exception) {
                                                            snackbarHostState.showSnackbar(
                                                                e.localizedMessage ?: "Couldn't update Favorites."
                                                            )
                                                        } finally {
                                                            removingFavoriteKey = null
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        selectedTabIndex == 3 -> {
                            // --- Tab 3: Personal TMDB Ratings (Movies, TV Shows & Episodes) ---
                            val filteredRatings = remember(ratedItems, ratingsFilter) {
                                when (ratingsFilter) {
                                    RatingsFilter.ALL -> ratedItems
                                    RatingsFilter.MOVIES -> ratedItems.filter { it.type == RatedItemType.MOVIE }
                                    RatingsFilter.TV -> ratedItems.filter { it.type == RatedItemType.TV }
                                    RatingsFilter.EPISODES -> ratedItems.filter { it.type == RatedItemType.EPISODE }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(RatingsFilter.entries) { filter ->
                                        val label = when (filter) {
                                            RatingsFilter.ALL -> stringResource(R.string.filter_all)
                                            RatingsFilter.MOVIES -> stringResource(R.string.filter_movies)
                                            RatingsFilter.TV -> stringResource(R.string.filter_tv_shows)
                                            RatingsFilter.EPISODES -> stringResource(R.string.filter_episodes)
                                        }
                                        FilterChip(
                                            selected = ratingsFilter == filter,
                                            onClick = { ratingsFilter = filter },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                if (filteredRatings.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lists_empty_ratings_title),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.lists_empty_ratings_body),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(
                                            items = filteredRatings,
                                            key = { idx, item -> "rated-$idx-${item.type.name}-${item.id}" }
                                        ) { _, item ->
                                            RatedItemRow(
                                                item = item,
                                                onClick = {
                                                    when (item.type) {
                                                        RatedItemType.MOVIE -> onTitleClick(item.id, MediaType.MOVIE)
                                                        RatedItemType.TV -> onTitleClick(item.id, MediaType.TV)
                                                        RatedItemType.EPISODE -> {
                                                            val tvId = item.tvId
                                                            val season = item.seasonNumber
                                                            val episode = item.episodeNumber
                                                            if (tvId != null && season != null && episode != null) {
                                                                onEpisodeClick(tvId, season, episode)
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // --- Tab 4: Personalized TMDB "For You" Recommendations ---
                            val filteredRecs = remember(recommendations, recsFilter) {
                                when (recsFilter) {
                                    WatchlistFilter.ALL -> recommendations
                                    WatchlistFilter.MOVIES -> recommendations.filter { it.mediaType == MediaType.MOVIE }
                                    WatchlistFilter.TV -> recommendations.filter { it.mediaType == MediaType.TV }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(WatchlistFilter.entries) { filter ->
                                        val label = when (filter) {
                                            WatchlistFilter.ALL -> stringResource(R.string.filter_all)
                                            WatchlistFilter.MOVIES -> stringResource(R.string.filter_movies)
                                            WatchlistFilter.TV -> stringResource(R.string.filter_tv_shows)
                                        }
                                        FilterChip(
                                            selected = recsFilter == filter,
                                            onClick = { recsFilter = filter },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                if (filteredRecs.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lists_empty_for_you_title),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.lists_empty_for_you_body),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(
                                            items = filteredRecs,
                                            key = { idx, item -> "rec-$idx-${item.mediaType.name}-${item.id}" }
                                        ) { _, item ->
                                            RecommendationItemRow(
                                                item = item,
                                                onClick = { onTitleClick(item.id, item.mediaType) }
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
    }

    if (showCreateDialog) {
        ListEditorDialog(
            dialogTitle = "Create New List",
            confirmLabel = "Create",
            isSubmitting = isCreatingList,
            errorMessage = createError,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, description, isPublic ->
                coroutineScope.launch {
                    isCreatingList = true
                    createError = null
                    try {
                        repository.createList(name, description, isPublic)
                        showCreateDialog = false
                        refreshCounter++
                        snackbarHostState.showSnackbar("Created \"$name\"")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        createError = e.localizedMessage ?: "Couldn't create list."
                    } finally {
                        isCreatingList = false
                    }
                }
            }
        )
    }
}

@Composable
private fun WatchlistItemRow(
    item: SearchResultItem,
    isRemoving: Boolean,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
    removeIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.BookmarkRemove,
    removeIconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    removeContentDescription: String = "Remove from Watchlist"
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
                imageUrl = item.imageUrl,
                mediaType = item.mediaType,
                contentDescription = item.title,
                modifier = Modifier.size(width = 50.dp, height = 75.dp),
                shape = MaterialTheme.shapes.small
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.rating != null) {
                        Text(
                            text = " • ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            IconButton(
                onClick = onRemoveClick,
                enabled = !isRemoving
            ) {
                if (isRemoving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = removeIcon,
                        contentDescription = removeContentDescription,
                        tint = removeIconTint
                    )
                }
            }
        }
    }
}

@Composable
private fun RatedItemRow(
    item: RatedItem,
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
            val thumbModifier = if (item.type == RatedItemType.EPISODE) {
                Modifier.size(width = 88.dp, height = 56.dp)
            } else {
                Modifier.size(width = 50.dp, height = 75.dp)
            }
            val thumbType = when (item.type) {
                RatedItemType.MOVIE -> MediaType.MOVIE
                RatedItemType.TV, RatedItemType.EPISODE -> MediaType.TV
            }

            MediaThumbnail(
                imageUrl = item.imageUrl,
                mediaType = thumbType,
                contentDescription = item.title,
                modifier = thumbModifier,
                shape = MaterialTheme.shapes.small
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", item.userRating),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationItemRow(
    item: SearchResultItem,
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
                imageUrl = item.imageUrl,
                mediaType = item.mediaType,
                contentDescription = item.title,
                modifier = Modifier.size(width = 56.dp, height = 84.dp),
                shape = MaterialTheme.shapes.small
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.rating != null) {
                        Text(
                            text = " • ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (item.overview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.overview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ListsScreenPreview() {
    CineDexTheme {
        ListsScreen(
            repository = FakeTmdbRepository(),
            authUiState = AuthUiState(),
            onSignInClick = {},
            onCompleteSignInClick = {},
            onSignOutClick = {},
            onListClick = {},
            onTitleClick = { _, _ -> }
        )
    }
}
