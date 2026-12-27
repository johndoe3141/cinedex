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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import io.github.johndoe3141.cinedex.model.SearchResultItem
import io.github.johndoe3141.cinedex.model.UserList
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import io.github.johndoe3141.cinedex.ui.theme.CineDexTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

private enum class WatchlistFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    TV("TV Shows")
}

/**
 * Displays the user's TMDB sign-in status, their TMDB Watchlist, and their custom v4 Lists.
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
    onHomeClick: () -> Unit = {}
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = Custom Lists, 1 = Watchlist
    var watchlistFilter by remember { mutableStateOf(WatchlistFilter.ALL) }

    var lists by remember { mutableStateOf<List<UserList>>(emptyList()) }
    var watchlist by remember { mutableStateOf<List<SearchResultItem>>(emptyList()) }
    var isLoadingData by remember { mutableStateOf(false) }
    var dataError by remember { mutableStateOf<String?>(null) }
    var refreshCounter by remember { mutableIntStateOf(0) }
    var removingWatchlistKey by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var isCreatingList by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val authState = authUiState.authState

    // Refresh when returning from ListDetailScreen or TitleDetailScreen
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
                lists = repository.getUserLists()
                watchlist = repository.getWatchlist()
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

                    PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = { Text(stringResource(R.string.lists_tab_custom, lists.size)) }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = { Text(stringResource(R.string.lists_tab_watchlist, watchlist.size)) }
                        )
                    }

                    when {
                        isLoadingData && lists.isEmpty() && watchlist.isEmpty() -> {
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

                        else -> {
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
    onRemoveClick: () -> Unit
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
                        imageVector = Icons.Default.BookmarkRemove,
                        contentDescription = "Remove from Watchlist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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
