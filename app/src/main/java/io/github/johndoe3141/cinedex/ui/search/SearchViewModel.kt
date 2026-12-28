package io.github.johndoe3141.cinedex.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.johndoe3141.cinedex.data.AppSettings
import io.github.johndoe3141.cinedex.data.TmdbRepository
import io.github.johndoe3141.cinedex.model.BrowseFeed
import io.github.johndoe3141.cinedex.model.SearchFilter
import io.github.johndoe3141.cinedex.model.SearchResultItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Immutable snapshot of everything the Search screen needs to draw, including pagination state.
 */
data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.ALL,
    val selectedBrowseFeed: BrowseFeed = BrowseFeed.TRENDING,
    val results: List<SearchResultItem> = emptyList(),
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
) {
    val isShowingTrending: Boolean
        get() = query.isBlank()

    val hasMorePages: Boolean
        get() = currentPage < totalPages
}

/**
 * Holds UI state across configuration changes and coordinates debounced, paginated TMDB search requests.
 */
class SearchViewModel(
    private val repository: TmdbRepository,
    settingsFlow: StateFlow<AppSettings>? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        runSearch(debounceMs = 0L)

        // Automatically refresh results when language, region, or adult-content filter changes
        settingsFlow
            ?.map { Triple(it.resolvedLanguage, it.resolvedRegion, it.includeAdult) }
            ?.distinctUntilChanged()
            ?.drop(1)
            ?.onEach { runSearch(debounceMs = 0L) }
            ?.launchIn(viewModelScope)
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        runSearch(debounceMs = if (newQuery.isBlank()) 0L else 350L)
    }

    fun onFilterChange(newFilter: SearchFilter) {
        if (_uiState.value.selectedFilter == newFilter) return
        val allowedFeeds = BrowseFeed.availableFor(newFilter)
        val nextFeed = if (_uiState.value.selectedBrowseFeed in allowedFeeds) {
            _uiState.value.selectedBrowseFeed
        } else {
            BrowseFeed.TRENDING
        }
        _uiState.update { it.copy(selectedFilter = newFilter, selectedBrowseFeed = nextFeed) }
        runSearch(debounceMs = 0L)
    }

    fun onBrowseFeedChange(newFeed: BrowseFeed) {
        if (_uiState.value.selectedBrowseFeed == newFeed) return
        _uiState.update { it.copy(selectedBrowseFeed = newFeed) }
        runSearch(debounceMs = 0L)
    }

    fun retry() {
        runSearch(debounceMs = 0L)
    }

    /**
     * Loads the next page of results when the user scrolls near the bottom of SearchScreen.
     */
    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMorePages) return

        val nextPage = state.currentPage + 1
        val query = state.query
        val filter = state.selectedFilter
        val feed = state.selectedBrowseFeed

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val paged = repository.search(query, filter, page = nextPage, browseFeed = feed)
                _uiState.update { current ->
                    // Ignore stale pagination responses if query/filter/feed changed mid-flight
                    if (current.query != query || current.selectedFilter != filter || current.selectedBrowseFeed != feed) {
                        current.copy(isLoadingMore = false)
                    } else {
                        val merged = (current.results + paged.items)
                            .distinctBy { it.mediaType to it.id }
                        current.copy(
                            results = merged,
                            currentPage = paged.page,
                            totalPages = paged.totalPages,
                            isLoadingMore = false
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep existing results visible if loading a subsequent page fails
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    private fun runSearch(debounceMs: Long) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        val currentQuery = _uiState.value.query
        val currentFilter = _uiState.value.selectedFilter
        val currentFeed = _uiState.value.selectedBrowseFeed

        searchJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            _uiState.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null) }
            try {
                val paged = repository.search(currentQuery, currentFilter, page = 1, browseFeed = currentFeed)
                _uiState.update {
                    it.copy(
                        results = paged.items,
                        currentPage = paged.page,
                        totalPages = paged.totalPages,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Couldn't reach TMDB. Check your connection and API token."
                    )
                }
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: TmdbRepository,
            settingsFlow: StateFlow<AppSettings>? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SearchViewModel(repository, settingsFlow) as T
                }
            }
    }
}
