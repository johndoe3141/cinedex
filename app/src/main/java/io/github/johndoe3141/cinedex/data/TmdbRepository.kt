package io.github.johndoe3141.cinedex.data

import io.github.johndoe3141.cinedex.model.BrowseFeed
import io.github.johndoe3141.cinedex.model.CollectionDetail
import io.github.johndoe3141.cinedex.model.CreditItem
import io.github.johndoe3141.cinedex.model.EpisodeDetail
import io.github.johndoe3141.cinedex.model.EpisodeItem
import io.github.johndoe3141.cinedex.model.MediaAccountState
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.PagedReviewsResult
import io.github.johndoe3141.cinedex.model.PagedSearchResult
import io.github.johndoe3141.cinedex.model.PersonDetail
import io.github.johndoe3141.cinedex.model.RatedItem
import io.github.johndoe3141.cinedex.model.RatedItemType
import io.github.johndoe3141.cinedex.model.ReviewItem
import io.github.johndoe3141.cinedex.model.SearchFilter
import io.github.johndoe3141.cinedex.model.SearchResultItem
import io.github.johndoe3141.cinedex.model.SeasonDetail
import io.github.johndoe3141.cinedex.model.SeasonSummary
import io.github.johndoe3141.cinedex.model.TitleCredits
import io.github.johndoe3141.cinedex.model.TitleDetail
import io.github.johndoe3141.cinedex.model.UserList
import io.github.johndoe3141.cinedex.model.UserListDetail

/**
 * Contract describing every data operation the UI needs.
 */
interface TmdbRepository {
    suspend fun search(
        query: String,
        filter: SearchFilter,
        page: Int = 1,
        browseFeed: BrowseFeed = BrowseFeed.TRENDING
    ): PagedSearchResult
    suspend fun getTitleDetail(id: Int, mediaType: MediaType): TitleDetail?
    suspend fun getTitleCredits(id: Int, mediaType: MediaType): TitleCredits?
    suspend fun getTitleReviews(id: Int, mediaType: MediaType, page: Int = 1): PagedReviewsResult
    suspend fun getCollectionDetail(collectionId: Int): CollectionDetail?
    suspend fun getSeasonDetail(tvId: Int, seasonNumber: Int): SeasonDetail?
    suspend fun getEpisodeDetail(tvId: Int, seasonNumber: Int, episodeNumber: Int): EpisodeDetail?
    suspend fun getEpisodeCredits(tvId: Int, seasonNumber: Int, episodeNumber: Int): TitleCredits?
    suspend fun getPersonDetail(id: Int): PersonDetail?
    suspend fun getUserLists(): List<UserList>
    suspend fun getListDetail(listId: Int): UserListDetail?
    suspend fun createList(name: String, description: String, isPublic: Boolean): Int
    suspend fun updateList(listId: Int, name: String, description: String, isPublic: Boolean)
    suspend fun deleteList(listId: Int)
    suspend fun addItemToList(listId: Int, mediaId: Int, mediaType: MediaType)
    suspend fun removeItemFromList(listId: Int, mediaId: Int, mediaType: MediaType)

    // Watchlist, Favorites, Ratings & Personalized Recommendations
    suspend fun getWatchlist(): List<SearchResultItem>
    suspend fun getFavorites(): List<SearchResultItem>
    suspend fun getRatedItems(): List<RatedItem>
    suspend fun getPersonalRecommendations(): List<SearchResultItem>
    suspend fun setWatchlist(mediaId: Int, mediaType: MediaType, inWatchlist: Boolean)
    suspend fun setFavorite(mediaId: Int, mediaType: MediaType, isFavorite: Boolean)
    suspend fun getTitleAccountState(mediaId: Int, mediaType: MediaType): MediaAccountState
    suspend fun getEpisodeAccountState(tvId: Int, seasonNumber: Int, episodeNumber: Int): MediaAccountState
    suspend fun rateTitle(mediaId: Int, mediaType: MediaType, rating: Double)
    suspend fun deleteTitleRating(mediaId: Int, mediaType: MediaType)
    suspend fun rateEpisode(tvId: Int, seasonNumber: Int, episodeNumber: Int, rating: Double)
    suspend fun deleteEpisodeRating(tvId: Int, seasonNumber: Int, episodeNumber: Int)

    // Dynamic TMDB Configuration
    suspend fun getSupportedLanguages(): List<LocaleOption>
    suspend fun getSupportedRegions(): List<LocaleOption>
}

/**
 * Offline placeholder implementation with sample data for Compose Previews and tokenless runs.
 */
class FakeTmdbRepository : TmdbRepository {

    private val sampleResults = listOf(
        SearchResultItem(
            id = 693134,
            mediaType = MediaType.MOVIE,
            title = "Dune: Part Two",
            subtitle = "Movie • 2024",
            rating = 8.2,
            overview = "Paul Atreides unites with Chani and the Fremen while seeking revenge against the conspirators who destroyed his family."
        ),
        SearchResultItem(
            id = 1396,
            mediaType = MediaType.TV,
            title = "Breaking Bad",
            subtitle = "TV Show • 2008–2013",
            rating = 8.9,
            overview = "A chemistry teacher diagnosed with inoperable lung cancer turns to manufacturing and selling methamphetamine to secure his family's future."
        ),
        SearchResultItem(
            id = 1190668,
            mediaType = MediaType.PERSON,
            title = "Denis Villeneuve",
            subtitle = "Directing • Dune, Arrival, Blade Runner 2049"
        ),
        SearchResultItem(
            id = 17419,
            mediaType = MediaType.PERSON,
            title = "Bryan Cranston",
            subtitle = "Acting • Breaking Bad, Malcolm in the Middle"
        )
    )

    private val sampleTitleDetails = mapOf(
        693134 to TitleDetail(
            id = 693134,
            mediaType = MediaType.MOVIE,
            title = "Dune: Part Two",
            tagline = "Long live the fighters.",
            releaseYear = "2024",
            runtimeOrSeasons = "2h 46m",
            rating = 8.2,
            genres = listOf("Science Fiction", "Adventure"),
            overview = "Follow the mythic journey of Paul Atreides as he unites with Chani and the Fremen while on a path of revenge against the conspirators who destroyed his family.",
            cast = listOf(
                CreditItem(1190669, MediaType.PERSON, "Timothée Chalamet", "Paul Atreides"),
                CreditItem(505710, MediaType.PERSON, "Zendaya", "Chani")
            ),
            crew = listOf(
                CreditItem(1190668, MediaType.PERSON, "Denis Villeneuve", "Director", department = "Directing")
            )
        ),
        1396 to TitleDetail(
            id = 1396,
            mediaType = MediaType.TV,
            title = "Breaking Bad",
            tagline = "Change the equation.",
            releaseYear = "2008",
            runtimeOrSeasons = "5 Seasons • 62 Episodes",
            rating = 8.9,
            genres = listOf("Drama", "Crime"),
            overview = "Walter White, a New Mexico chemistry teacher, is diagnosed with Stage III cancer and given a prognosis of only two years left to live.",
            cast = listOf(
                CreditItem(17419, MediaType.PERSON, "Bryan Cranston", "Walter White", episodeCount = 62)
            ),
            crew = listOf(
                CreditItem(66633, MediaType.PERSON, "Vince Gilligan", "Creator", department = "Creating")
            ),
            seasons = listOf(
                SeasonSummary(3572, 1, "Season 1", 7, "2008", overview = "High school chemistry teacher Walter White's life is suddenly transformed by a dire medical diagnosis."),
                SeasonSummary(3573, 2, "Season 2", 13, "2009", overview = "Walt and Jesse face escalating consequences as their business expands.")
            )
        )
    )

    private val samplePeople = mapOf(
        1190668 to PersonDetail(
            id = 1190668,
            name = "Denis Villeneuve",
            knownForDepartment = "Directing",
            birthday = "1967-10-03",
            placeOfBirth = "Trois-Rivières, Quebec, Canada",
            biography = "Canadian filmmaker known for acclaimed science fiction and thriller films including Arrival, Blade Runner 2049, and the Dune series.",
            knownForCredits = listOf(
                CreditItem(693134, MediaType.MOVIE, "Dune: Part Two", "Director", department = "Directing", year = "2024"),
                CreditItem(329865, MediaType.MOVIE, "Arrival", "Director", department = "Directing", year = "2016")
            ),
            allCrewCredits = listOf(
                CreditItem(693134, MediaType.MOVIE, "Dune: Part Two", "Director", department = "Directing", year = "2024"),
                CreditItem(329865, MediaType.MOVIE, "Arrival", "Director", department = "Directing", year = "2016")
            )
        )
    )

    private val sampleLists = listOf(
        UserList(
            id = 1,
            name = "Weekend Sci-Fi Marathon",
            description = "Mind-bending sci-fi films to rewatch with great sound.",
            itemCount = 12,
            isPublic = true
        ),
        UserList(
            id = 2,
            name = "Prestige TV Watchlist",
            description = "Critically acclaimed drama and mystery series.",
            itemCount = 8,
            isPublic = false
        )
    )

    override suspend fun search(
        query: String,
        filter: SearchFilter,
        page: Int,
        browseFeed: BrowseFeed
    ): PagedSearchResult {
        val byFilter = when (filter) {
            SearchFilter.ALL -> sampleResults
            SearchFilter.MOVIES -> sampleResults.filter { it.mediaType == MediaType.MOVIE }
            SearchFilter.TV_SHOWS -> sampleResults.filter { it.mediaType == MediaType.TV }
            SearchFilter.PEOPLE -> sampleResults.filter { it.mediaType == MediaType.PERSON }
        }
        val trimmed = query.trim()
        val items = if (trimmed.isEmpty()) {
            byFilter
        } else {
            byFilter.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.subtitle.contains(trimmed, ignoreCase = true)
            }
        }
        return PagedSearchResult(page = 1, totalPages = 1, items = items)
    }

    override suspend fun getTitleDetail(id: Int, mediaType: MediaType): TitleDetail? {
        return sampleTitleDetails[id]
    }

    override suspend fun getTitleCredits(id: Int, mediaType: MediaType): TitleCredits? {
        val detail = sampleTitleDetails[id] ?: return null
        return TitleCredits(
            title = detail.title,
            cast = detail.cast,
            crew = detail.crew
        )
    }

    override suspend fun getTitleReviews(
        id: Int,
        mediaType: MediaType,
        page: Int
    ): PagedReviewsResult = PagedReviewsResult(
        page = 1,
        totalPages = 1,
        totalResults = 1,
        items = listOf(
            ReviewItem(
                id = "sample-review-1",
                author = "CinemaFan",
                username = "cinemafan",
                rating = 9.0,
                content = "Stunning visuals, gripping pacing, and an unforgettable score.",
                createdDate = "2024-03-04"
            )
        )
    )

    override suspend fun getCollectionDetail(collectionId: Int): CollectionDetail = CollectionDetail(
        id = collectionId,
        name = "Dune Collection",
        overview = "Sample offline collection overview.",
        parts = sampleResults.filter { it.mediaType == MediaType.MOVIE }
    )

    override suspend fun getSeasonDetail(tvId: Int, seasonNumber: Int): SeasonDetail {
        return SeasonDetail(
            id = seasonNumber,
            seasonNumber = seasonNumber,
            name = "Season $seasonNumber",
            overview = "Sample offline season overview.",
            airDate = "2008-01-20",
            episodes = listOf(
                EpisodeItem(
                    id = 1,
                    episodeNumber = 1,
                    name = "Pilot",
                    overview = "When an unassuming high school chemistry teacher discovers he has a rare form of lung cancer, he decides to team up with a former student.",
                    airDate = "2008-01-20",
                    runtimeMinutes = 58,
                    rating = 8.4
                )
            )
        )
    }

    override suspend fun getEpisodeDetail(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): EpisodeDetail {
        return EpisodeDetail(
            id = episodeNumber,
            tvId = tvId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            name = "Pilot",
            overview = "When an unassuming high school chemistry teacher discovers he has a rare form of lung cancer, he decides to team up with a former student.",
            airDate = "2008-01-20",
            runtimeMinutes = 58,
            rating = 8.4,
            voteCount = 410,
            cast = listOf(
                CreditItem(17419, MediaType.PERSON, "Bryan Cranston", "Walter White")
            ),
            crew = listOf(
                CreditItem(66633, MediaType.PERSON, "Vince Gilligan", "Director", department = "Directing")
            )
        )
    }

    override suspend fun getEpisodeCredits(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): TitleCredits {
        val ep = getEpisodeDetail(tvId, seasonNumber, episodeNumber)
        return TitleCredits(
            title = "S${seasonNumber}E${episodeNumber} • ${ep.name}",
            cast = ep.cast,
            crew = ep.crew
        )
    }

    override suspend fun getPersonDetail(id: Int): PersonDetail? {
        return samplePeople[id] ?: samplePeople.values.first()
    }

    override suspend fun getUserLists(): List<UserList> = sampleLists

    override suspend fun getListDetail(listId: Int): UserListDetail? {
        val list = sampleLists.firstOrNull { it.id == listId } ?: return null
        return UserListDetail(
            id = list.id,
            name = list.name,
            description = list.description,
            isPublic = list.isPublic,
            totalItems = sampleResults.count { it.mediaType != MediaType.PERSON },
            items = sampleResults.filter { it.mediaType != MediaType.PERSON }
        )
    }

    override suspend fun createList(name: String, description: String, isPublic: Boolean): Int = 999

    override suspend fun updateList(listId: Int, name: String, description: String, isPublic: Boolean) = Unit

    override suspend fun deleteList(listId: Int) = Unit

    override suspend fun addItemToList(listId: Int, mediaId: Int, mediaType: MediaType) = Unit

    override suspend fun removeItemFromList(listId: Int, mediaId: Int, mediaType: MediaType) = Unit

    override suspend fun getWatchlist(): List<SearchResultItem> =
        sampleResults.filter { it.mediaType != MediaType.PERSON }

    override suspend fun getFavorites(): List<SearchResultItem> =
        sampleResults.filter { it.mediaType == MediaType.MOVIE }

    override suspend fun getRatedItems(): List<RatedItem> = listOf(
        RatedItem(
            id = 693134,
            type = RatedItemType.MOVIE,
            title = "Dune: Part Two",
            subtitle = "Movie • 2024",
            userRating = 9.0,
            tmdbRating = 8.2
        )
    )

    override suspend fun getPersonalRecommendations(): List<SearchResultItem> =
        sampleResults.filter { it.mediaType != MediaType.PERSON }

    override suspend fun setWatchlist(mediaId: Int, mediaType: MediaType, inWatchlist: Boolean) = Unit

    override suspend fun setFavorite(mediaId: Int, mediaType: MediaType, isFavorite: Boolean) = Unit

    override suspend fun getTitleAccountState(mediaId: Int, mediaType: MediaType): MediaAccountState =
        MediaAccountState()

    override suspend fun getEpisodeAccountState(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): MediaAccountState = MediaAccountState()

    override suspend fun rateTitle(mediaId: Int, mediaType: MediaType, rating: Double) = Unit

    override suspend fun deleteTitleRating(mediaId: Int, mediaType: MediaType) = Unit

    override suspend fun rateEpisode(tvId: Int, seasonNumber: Int, episodeNumber: Int, rating: Double) = Unit

    override suspend fun deleteEpisodeRating(tvId: Int, seasonNumber: Int, episodeNumber: Int) = Unit

    override suspend fun getSupportedLanguages(): List<LocaleOption> = AppSettings.SupportedLanguages

    override suspend fun getSupportedRegions(): List<LocaleOption> = AppSettings.SupportedRegions
}
