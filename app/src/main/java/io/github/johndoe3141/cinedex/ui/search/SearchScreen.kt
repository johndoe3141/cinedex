package io.github.johndoe3141.cinedex.ui.search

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.johndoe3141.cinedex.R
import io.github.johndoe3141.cinedex.data.FakeTmdbRepository
import io.github.johndoe3141.cinedex.model.BrowseFeed
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.SearchFilter
import io.github.johndoe3141.cinedex.model.SearchResultItem
import io.github.johndoe3141.cinedex.ui.components.CineDexTopAppBar
import io.github.johndoe3141.cinedex.ui.components.MediaThumbnail
import io.github.johndoe3141.cinedex.ui.theme.CineDexTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import java.util.Locale

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onResultClick: (SearchResultItem) -> Unit,
    onHomeClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchScreenContent(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onBrowseFeedChange = viewModel::onBrowseFeedChange,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadNextPage,
        onResultClick = onResultClick,
        onHomeClick = {
            viewModel.onQueryChange("")
            onHomeClick()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchScreenContent(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onBrowseFeedChange: (BrowseFeed) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onResultClick: (SearchResultItem) -> Unit,
    onHomeClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CineDexTopAppBar(
            title = null,
            onHomeClick = onHomeClick
        )

        OutlinedTextField(
            value = uiState.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.search_clear))
                    }
                }
            },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                val filterLabel = when (filter) {
                    SearchFilter.ALL -> stringResource(R.string.filter_all)
                    SearchFilter.MOVIES -> stringResource(R.string.filter_movies)
                    SearchFilter.TV_SHOWS -> stringResource(R.string.filter_tv_shows)
                    SearchFilter.PEOPLE -> stringResource(R.string.filter_people)
                }
                FilterChip(
                    selected = uiState.selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filterLabel) }
                )
            }
        }

        if (uiState.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Section header: interactive feed dropdown when browsing, static label when searching
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.isShowingTrending) {
                var feedMenuExpanded by remember { mutableStateOf(false) }
                val availableFeeds = remember(uiState.selectedFilter) {
                    BrowseFeed.availableFor(uiState.selectedFilter)
                }

                Box {
                    Row(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { feedMenuExpanded = true }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = browseFeedLabel(uiState.selectedBrowseFeed),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(R.string.browse_feed_select),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = feedMenuExpanded,
                        onDismissRequest = { feedMenuExpanded = false }
                    ) {
                        availableFeeds.forEach { feed ->
                            val isSelected = feed == uiState.selectedBrowseFeed
                            DropdownMenuItem(
                                text = { Text(browseFeedLabel(feed)) },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    feedMenuExpanded = false
                                    onBrowseFeedChange(feed)
                                }
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.search_results_header),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }

        when {
            uiState.errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.search_error_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onRetry) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }

            uiState.results.isEmpty() && !uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.search_empty_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.search_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                val listState = rememberLazyListState()

                // Scroll back to the top whenever the user switches category, feed, or query
                LaunchedEffect(uiState.selectedFilter, uiState.selectedBrowseFeed, uiState.query) {
                    listState.scrollToItem(0)
                }

                // Trigger pagination automatically when the user scrolls within 4 items of the bottom
                LaunchedEffect(listState, uiState.results.size, uiState.hasMorePages) {
                    snapshotFlow {
                        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        val totalItems = listState.layoutInfo.totalItemsCount
                        totalItems > 0 && lastVisible >= totalItems - 4
                    }
                        .distinctUntilChanged()
                        .filter { it && uiState.hasMorePages }
                        .collect { onLoadMore() }
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.results,
                        key = { "${it.mediaType.name}-${it.id}" }
                    ) { item ->
                        SearchResultCard(
                            item = item,
                            onClick = { onResultClick(item) }
                        )
                    }
                    if (uiState.isLoadingMore) {
                        item(key = "loading-more-footer") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun browseFeedLabel(feed: BrowseFeed): String = when (feed) {
    BrowseFeed.TRENDING -> stringResource(R.string.search_trending_header)
    BrowseFeed.POPULAR -> stringResource(R.string.feed_popular)
    BrowseFeed.TOP_RATED -> stringResource(R.string.feed_top_rated)
    BrowseFeed.NOW_PLAYING -> stringResource(R.string.feed_now_playing)
    BrowseFeed.UPCOMING -> stringResource(R.string.feed_upcoming)
    BrowseFeed.AIRING_TODAY -> stringResource(R.string.feed_airing_today)
    BrowseFeed.ON_THE_AIR -> stringResource(R.string.feed_on_the_air)
}

@Composable
private fun SearchResultCard(
    item: SearchResultItem,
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
            val isPerson = item.mediaType == MediaType.PERSON
            MediaThumbnail(
                imageUrl = item.imageUrl,
                mediaType = item.mediaType,
                contentDescription = item.title,
                modifier = if (isPerson) {
                    Modifier.size(60.dp)
                } else {
                    Modifier.size(width = 56.dp, height = 84.dp)
                },
                shape = if (isPerson) CircleShape else MaterialTheme.shapes.small
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.overview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.overview,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (item.rating != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Rating",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", item.rating),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchScreenPreview() {
    CineDexTheme {
        val sampleViewModel = SearchViewModel(FakeTmdbRepository())
        SearchScreen(viewModel = sampleViewModel, onResultClick = {})
    }
}
