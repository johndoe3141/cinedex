package io.github.johndoe3141.cinedex.data

import io.github.johndoe3141.cinedex.data.auth.StoredSession
import io.github.johndoe3141.cinedex.data.remote.TmdbApiService
import io.github.johndoe3141.cinedex.data.remote.TmdbCreateListBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbEpisodeDetailDto
import io.github.johndoe3141.cinedex.data.remote.TmdbListItemMutationDto
import io.github.johndoe3141.cinedex.data.remote.TmdbListItemsBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbMovieDetailDto
import io.github.johndoe3141.cinedex.data.remote.TmdbPersonDetailDto
import io.github.johndoe3141.cinedex.data.remote.TmdbRatingBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbSearchResultDto
import io.github.johndoe3141.cinedex.data.remote.TmdbSeasonDetailDto
import io.github.johndoe3141.cinedex.data.remote.TmdbTvDetailDto
import io.github.johndoe3141.cinedex.data.remote.TmdbUpdateListBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbV3SessionConvertBodyDto
import io.github.johndoe3141.cinedex.data.remote.TmdbV4ApiService
import io.github.johndoe3141.cinedex.data.remote.TmdbWatchProviderDto
import io.github.johndoe3141.cinedex.data.remote.TmdbWatchProvidersResponseDto
import io.github.johndoe3141.cinedex.data.remote.TmdbWatchlistBodyDto
import io.github.johndoe3141.cinedex.model.CreditItem
import io.github.johndoe3141.cinedex.model.EpisodeDetail
import io.github.johndoe3141.cinedex.model.EpisodeItem
import io.github.johndoe3141.cinedex.model.MediaAccountState
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.PagedSearchResult
import io.github.johndoe3141.cinedex.model.PersonDetail
import io.github.johndoe3141.cinedex.model.SearchFilter
import io.github.johndoe3141.cinedex.model.SearchResultItem
import io.github.johndoe3141.cinedex.model.SeasonDetail
import io.github.johndoe3141.cinedex.model.SeasonSummary
import io.github.johndoe3141.cinedex.model.TitleCredits
import io.github.johndoe3141.cinedex.model.TitleDetail
import io.github.johndoe3141.cinedex.model.UserList
import io.github.johndoe3141.cinedex.model.UserListDetail
import io.github.johndoe3141.cinedex.model.WatchProviderItem
import io.github.johndoe3141.cinedex.model.WatchProvidersInfo
import java.util.Locale

/**
 * Live TMDB v3 implementation of TmdbRepository.
 */
class RealTmdbRepository(
    private val api: TmdbApiService,
    private val v4Api: TmdbV4ApiService,
    private val settingsProvider: () -> AppSettings = { AppSettings() },
    private val sessionProvider: () -> StoredSession? = { null }
) : TmdbRepository {

    override suspend fun search(
        query: String,
        filter: SearchFilter,
        page: Int
    ): PagedSearchResult {
        val settings = settingsProvider()
        val language = settings.resolvedLanguage
        val region = settings.resolvedRegion
        val includeAdult = settings.includeAdult

        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            val trendingPath = when (filter) {
                SearchFilter.ALL -> "all"
                SearchFilter.MOVIES -> "movie"
                SearchFilter.TV_SHOWS -> "tv"
                SearchFilter.PEOPLE -> "person"
            }
            val forcedType = when (filter) {
                SearchFilter.ALL -> null
                SearchFilter.MOVIES -> MediaType.MOVIE
                SearchFilter.TV_SHOWS -> MediaType.TV
                SearchFilter.PEOPLE -> MediaType.PERSON
            }

            // TMDB's /trending endpoints ignore include_adult, so we filter client-side.
            // For Trending People with adult filtering enabled, top up across up to 3 pages
            // so heavily filtered trending pages still fill the screen cleanly.
            val maxPagesToFetch = if (filter == SearchFilter.PEOPLE && !includeAdult) 3 else 1
            val collected = mutableListOf<SearchResultItem>()
            var currentPage = page
            var totalPages = page

            for (attempt in 0 until maxPagesToFetch) {
                val response = api.getTrending(trendingPath, language = language, page = currentPage)
                totalPages = response.totalPages
                val pageItems = response.results
                    .filter { dto ->
                        TmdbContentFilter.shouldIncludeSearchResult(
                            dto = dto,
                            forcedType = forcedType,
                            includeAdult = includeAdult,
                            isTrendingFeed = true
                        )
                    }
                    .mapNotNull { it.toSearchResult(forcedType, includeAdult = includeAdult) }
                collected += pageItems

                val uniqueSoFar = collected.distinctBy { it.mediaType to it.id }
                if (uniqueSoFar.size >= MIN_TRENDING_PAGE_ITEMS || currentPage >= totalPages) {
                    return PagedSearchResult(
                        page = currentPage,
                        totalPages = totalPages,
                        items = uniqueSoFar
                    )
                }
                currentPage++
            }

            return PagedSearchResult(
                page = currentPage,
                totalPages = totalPages,
                items = collected.distinctBy { it.mediaType to it.id }
            )
        }

        val (response, forcedType) = when (filter) {
            SearchFilter.ALL -> api.searchMulti(
                query = trimmed,
                includeAdult = includeAdult,
                language = language,
                page = page
            ) to null

            SearchFilter.MOVIES -> api.searchMovies(
                query = trimmed,
                includeAdult = includeAdult,
                language = language,
                region = region,
                page = page
            ) to MediaType.MOVIE

            SearchFilter.TV_SHOWS -> api.searchTv(
                query = trimmed,
                includeAdult = includeAdult,
                language = language,
                page = page
            ) to MediaType.TV

            SearchFilter.PEOPLE -> api.searchPeople(
                query = trimmed,
                includeAdult = includeAdult,
                language = language,
                page = page
            ) to MediaType.PERSON
        }
        val items = response.results
            .filter { dto ->
                TmdbContentFilter.shouldIncludeSearchResult(
                    dto = dto,
                    forcedType = forcedType,
                    includeAdult = includeAdult,
                    isTrendingFeed = false
                )
            }
            .mapNotNull { it.toSearchResult(forcedType, includeAdult = includeAdult) }
            .distinctBy { it.mediaType to it.id }
        return PagedSearchResult(
            page = response.page,
            totalPages = response.totalPages,
            items = items
        )
    }

    override suspend fun getTitleDetail(id: Int, mediaType: MediaType): TitleDetail? {
        val settings = settingsProvider()
        val language = settings.resolvedLanguage
        val region = settings.resolvedRegion
        return when (mediaType) {
            MediaType.MOVIE -> api.getMovieDetail(id, language = language).toTitleDetail(region)
            MediaType.TV -> api.getTvDetail(id, language = language).toTitleDetail(region)
            MediaType.PERSON -> null
        }
    }

    override suspend fun getTitleCredits(id: Int, mediaType: MediaType): TitleCredits? {
        val detail = getTitleDetail(id, mediaType) ?: return null
        return TitleCredits(
            title = detail.title,
            cast = detail.cast,
            crew = detail.crew
        )
    }

    override suspend fun getSeasonDetail(tvId: Int, seasonNumber: Int): SeasonDetail {
        val language = settingsProvider().resolvedLanguage
        return api.getSeasonDetail(tvId, seasonNumber, language = language).toSeasonDetail()
    }

    override suspend fun getEpisodeDetail(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): EpisodeDetail {
        val language = settingsProvider().resolvedLanguage
        return api.getEpisodeDetail(tvId, seasonNumber, episodeNumber, language = language)
            .toEpisodeDetail(tvId)
    }

    override suspend fun getEpisodeCredits(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): TitleCredits {
        val episode = getEpisodeDetail(tvId, seasonNumber, episodeNumber)
        return TitleCredits(
            title = "S${episode.seasonNumber}E${episode.episodeNumber} • ${episode.name}",
            cast = episode.cast,
            crew = episode.crew
        )
    }

    override suspend fun getPersonDetail(id: Int): PersonDetail {
        val settings = settingsProvider()
        return api.getPersonDetail(id, language = settings.resolvedLanguage)
            .toPersonDetail(includeAdult = settings.includeAdult)
    }

    override suspend fun getUserLists(): List<UserList> {
        val session = sessionProvider() ?: return emptyList()
        return v4Api.getAccountLists(
            userBearerHeader = "Bearer ${session.accessToken}",
            accountId = session.accountId
        ).results.map { dto ->
            UserList(
                id = dto.id,
                name = dto.name.ifBlank { "Untitled List" },
                description = dto.description.orEmpty(),
                itemCount = dto.numberOfItems,
                isPublic = dto.isPublicFlag
            )
        }
    }

    override suspend fun getListDetail(listId: Int): UserListDetail? {
        val session = requireSession()
        val language = settingsProvider().resolvedLanguage
        val dto = v4Api.getListDetail(
            userBearerHeader = "Bearer ${session.accessToken}",
            listId = listId,
            language = language
        )
        val mappedItems = dto.results
            .mapNotNull { it.toSearchResult(null) }
            .distinctBy { it.mediaType to it.id }

        return UserListDetail(
            id = dto.id,
            name = dto.name.ifBlank { "Untitled List" },
            description = dto.description.orEmpty(),
            isPublic = dto.isPublicFlag,
            totalItems = dto.totalResults.coerceAtLeast(mappedItems.size),
            items = mappedItems
        )
    }

    override suspend fun createList(name: String, description: String, isPublic: Boolean): Int {
        val session = requireSession()
        val settings = settingsProvider()
        val languageCode = settings.resolvedLanguage.substringBefore("-").ifBlank { "en" }
        val response = v4Api.createList(
            userBearerHeader = "Bearer ${session.accessToken}",
            body = TmdbCreateListBodyDto(
                name = name.trim(),
                description = description.trim(),
                iso6391 = languageCode,
                iso31661 = settings.resolvedRegion,
                isPublicInt = if (isPublic) 1 else 0
            )
        )
        if (!response.success || response.id == null) {
            error(response.statusMessage ?: "TMDB couldn't create the list.")
        }
        return response.id
    }

    override suspend fun updateList(
        listId: Int,
        name: String,
        description: String,
        isPublic: Boolean
    ) {
        val session = requireSession()
        val response = v4Api.updateList(
            userBearerHeader = "Bearer ${session.accessToken}",
            listId = listId,
            body = TmdbUpdateListBodyDto(
                name = name.trim(),
                description = description.trim(),
                isPublicInt = if (isPublic) 1 else 0
            )
        )
        if (!response.success) {
            error(response.statusMessage ?: "TMDB couldn't update the list.")
        }
    }

    override suspend fun deleteList(listId: Int) {
        val session = requireSession()
        val response = v4Api.deleteList(
            userBearerHeader = "Bearer ${session.accessToken}",
            listId = listId
        )
        if (!response.success) {
            error(response.statusMessage ?: "TMDB couldn't delete the list.")
        }
    }

    override suspend fun addItemToList(listId: Int, mediaId: Int, mediaType: MediaType) {
        val session = requireSession()
        val typeString = mediaType.toTmdbV4MediaType()
        val response = v4Api.addItemsToList(
            userBearerHeader = "Bearer ${session.accessToken}",
            listId = listId,
            body = TmdbListItemsBodyDto(
                items = listOf(TmdbListItemMutationDto(mediaType = typeString, mediaId = mediaId))
            )
        )
        if (!response.success) {
            error(response.statusMessage ?: "Couldn't add item to list.")
        }
    }

    override suspend fun removeItemFromList(listId: Int, mediaId: Int, mediaType: MediaType) {
        val session = requireSession()
        val typeString = mediaType.toTmdbV4MediaType()
        val response = v4Api.removeItemsFromList(
            userBearerHeader = "Bearer ${session.accessToken}",
            listId = listId,
            body = TmdbListItemsBodyDto(
                items = listOf(TmdbListItemMutationDto(mediaType = typeString, mediaId = mediaId))
            )
        )
        if (!response.success) {
            error(response.statusMessage ?: "Couldn't remove item from list.")
        }
    }

    // --- Watchlist & Ratings ---

    override suspend fun getWatchlist(): List<SearchResultItem> {
        val (accountIdV3, sessionId) = getV3AccountAndSession() ?: return emptyList()
        val language = settingsProvider().resolvedLanguage

        val movies = api.getWatchlistMovies(accountIdV3, sessionId, language = language)
            .results
            .mapNotNull { it.toSearchResult(MediaType.MOVIE) }

        val shows = api.getWatchlistTv(accountIdV3, sessionId, language = language)
            .results
            .mapNotNull { it.toSearchResult(MediaType.TV) }

        return (movies + shows).distinctBy { it.mediaType to it.id }
    }

    override suspend fun setWatchlist(mediaId: Int, mediaType: MediaType, inWatchlist: Boolean) {
        val (accountIdV3, sessionId) = requireV3AccountAndSession()
        val response = api.setWatchlistStatus(
            accountId = accountIdV3,
            sessionId = sessionId,
            body = TmdbWatchlistBodyDto(
                mediaType = mediaType.toTmdbV4MediaType(),
                mediaId = mediaId,
                watchlist = inWatchlist
            )
        )
        if (!response.success) {
            error(response.statusMessage ?: "Couldn't update watchlist.")
        }
    }

    override suspend fun getTitleAccountState(mediaId: Int, mediaType: MediaType): MediaAccountState {
        val sessionId = getOrConvertV3SessionId() ?: return MediaAccountState()
        val dto = when (mediaType) {
            MediaType.MOVIE -> api.getMovieAccountStates(mediaId, sessionId)
            MediaType.TV -> api.getTvAccountStates(mediaId, sessionId)
            MediaType.PERSON -> return MediaAccountState()
        }
        return MediaAccountState(
            isInWatchlist = dto.watchlist,
            userRating = dto.userRatingValue
        )
    }

    override suspend fun getEpisodeAccountState(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): MediaAccountState {
        val sessionId = getOrConvertV3SessionId() ?: return MediaAccountState()
        val dto = api.getEpisodeAccountStates(tvId, seasonNumber, episodeNumber, sessionId)
        return MediaAccountState(
            isInWatchlist = dto.watchlist,
            userRating = dto.userRatingValue
        )
    }

    override suspend fun rateTitle(mediaId: Int, mediaType: MediaType, rating: Double) {
        val sessionId = requireV3SessionId()
        val body = TmdbRatingBodyDto(value = rating)
        val response = when (mediaType) {
            MediaType.MOVIE -> api.rateMovie(mediaId, sessionId, body)
            MediaType.TV -> api.rateTv(mediaId, sessionId, body)
            MediaType.PERSON -> error("People cannot be rated on TMDB.")
        }
        if (!response.success) {
            error(response.statusMessage ?: "Couldn't save rating.")
        }
    }

    override suspend fun deleteTitleRating(mediaId: Int, mediaType: MediaType) {
        val sessionId = requireV3SessionId()
        val response = when (mediaType) {
            MediaType.MOVIE -> api.deleteMovieRating(mediaId, sessionId)
            MediaType.TV -> api.deleteTvRating(mediaId, sessionId)
            MediaType.PERSON -> return
        }
        if (!response.success) {
            error(response.statusMessage ?: "Couldn't remove rating.")
        }
    }

    override suspend fun rateEpisode(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int,
        rating: Double
    ) {
        val sessionId = requireV3SessionId()
        val response = api.rateEpisode(
            tvId = tvId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            sessionId = sessionId,
            body = TmdbRatingBodyDto(value = rating)
        )
        if (!response.success) {
            error(response.statusMessage ?: "Couldn't save episode rating.")
        }
    }

    override suspend fun deleteEpisodeRating(
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ) {
        val sessionId = requireV3SessionId()
        val response = api.deleteEpisodeRating(tvId, seasonNumber, episodeNumber, sessionId)
        if (!response.success) {
            error(response.statusMessage ?: "Couldn't remove episode rating.")
        }
    }

    private var cachedV3SessionForToken: Pair<String, String>? = null
    private var cachedV3AccountIdForSession: Pair<String, Int>? = null

    private suspend fun getOrConvertV3SessionId(): String? {
        val session = sessionProvider() ?: return null
        session.sessionIdV3?.takeIf { it.isNotBlank() }?.let { return it }
        cachedV3SessionForToken
            ?.takeIf { it.first == session.accessToken }
            ?.let { return it.second }

        return runCatching {
            val converted = api.convertV4AccessToken(
                TmdbV3SessionConvertBodyDto(accessToken = session.accessToken)
            )
            converted.sessionId?.takeIf { converted.success && it.isNotBlank() }?.also {
                cachedV3SessionForToken = session.accessToken to it
            }
        }.getOrNull()
    }

    private suspend fun getV3AccountAndSession(): Pair<Int, String>? {
        val sessionId = getOrConvertV3SessionId() ?: return null
        cachedV3AccountIdForSession
            ?.takeIf { it.first == sessionId }
            ?.let { return it.second to sessionId }

        val account = api.getAccountDetails(sessionId)
        if (account.id <= 0) return null
        cachedV3AccountIdForSession = sessionId to account.id
        return account.id to sessionId
    }

    private suspend fun requireV3SessionId(): String {
        return getOrConvertV3SessionId() ?: error("Please sign in to TMDB first.")
    }

    private suspend fun requireV3AccountAndSession(): Pair<Int, String> {
        return getV3AccountAndSession() ?: error("Please sign in to TMDB first.")
    }

    private var cachedLanguages: List<LocaleOption>? = null
    private var cachedRegions: List<LocaleOption>? = null

    override suspend fun getSupportedLanguages(): List<LocaleOption> {
        cachedLanguages?.let { return it }
        return runCatching {
            val tags = api.getPrimaryTranslations()
            val mapped = tags
                .map { tag ->
                    val display = Locale.forLanguageTag(tag).getDisplayName(Locale.getDefault())
                        .takeIf { it.isNotBlank() && !it.equals(tag, ignoreCase = true) }
                        ?.replaceFirstChar { it.titlecase(Locale.getDefault()) }
                    val label = if (display != null) "$display ($tag)" else tag
                    LocaleOption(code = tag, label = label)
                }
                .distinctBy { it.code }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
            (listOf(LocaleOption("", "System Default")) + mapped).also {
                cachedLanguages = it
            }
        }.getOrElse { AppSettings.SupportedLanguages }
    }

    override suspend fun getSupportedRegions(): List<LocaleOption> {
        cachedRegions?.let { return it }
        return runCatching {
            val countries = api.getCountries(language = settingsProvider().resolvedLanguage)
            val mapped = countries
                .filter { it.iso31661.length == 2 }
                .map { country ->
                    val name = country.englishName.ifBlank { country.nativeName.ifBlank { country.iso31661 } }
                    LocaleOption(
                        code = country.iso31661.uppercase(Locale.US),
                        label = "$name (${country.iso31661.uppercase(Locale.US)})"
                    )
                }
                .distinctBy { it.code }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
            (listOf(LocaleOption("", "System Default")) + mapped).also {
                cachedRegions = it
            }
        }.getOrElse { AppSettings.SupportedRegions }
    }

    private fun requireSession(): StoredSession {
        return sessionProvider() ?: error("Please sign in to TMDB first.")
    }

    private fun MediaType.toTmdbV4MediaType(): String = when (this) {
        MediaType.MOVIE -> "movie"
        MediaType.TV -> "tv"
        MediaType.PERSON -> error("TMDB lists only support movies and TV shows.")
    }

    // --- DTO → Domain Model Mappers ---

    private fun TmdbSearchResultDto.toSearchResult(
        forcedType: MediaType?,
        includeAdult: Boolean = true
    ): SearchResultItem? {
        val resolvedType = forcedType ?: when (mediaType) {
            "movie" -> MediaType.MOVIE
            "tv" -> MediaType.TV
            "person" -> MediaType.PERSON
            else -> return null
        }

        val displayTitle = when (resolvedType) {
            MediaType.MOVIE -> title ?: name
            MediaType.TV, MediaType.PERSON -> name ?: title
        }?.takeIf { it.isNotBlank() } ?: return null

        val subtitle = when (resolvedType) {
            MediaType.MOVIE -> {
                val year = releaseDate?.take(4)?.takeIf { it.isNotBlank() }
                if (year != null) "Movie • $year" else "Movie"
            }
            MediaType.TV -> {
                val year = firstAirDate?.take(4)?.takeIf { it.isNotBlank() }
                if (year != null) "TV Show • $year" else "TV Show"
            }
            MediaType.PERSON -> {
                val dept = knownForDepartment?.takeIf { it.isNotBlank() } ?: "Person"
                val credits = knownFor
                    .filter { includeAdult || !it.adult }
                    .mapNotNull { it.title ?: it.name }
                    .take(2)
                    .joinToString(", ")
                if (credits.isNotBlank()) "$dept • $credits" else dept
            }
        }

        val imageUrl = when (resolvedType) {
            MediaType.PERSON -> TmdbConfig.profileUrl(profilePath)
            MediaType.MOVIE, MediaType.TV -> TmdbConfig.posterUrl(posterPath)
        }

        val cleanRating = voteAverage?.takeIf { resolvedType != MediaType.PERSON && it > 0.0 }

        return SearchResultItem(
            id = id,
            mediaType = resolvedType,
            title = displayTitle,
            subtitle = subtitle,
            rating = cleanRating,
            overview = overview.orEmpty(),
            imageUrl = imageUrl
        )
    }

    private fun TmdbMovieDetailDto.toTitleDetail(regionCode: String): TitleDetail {
        val year = releaseDate?.take(4)?.takeIf { it.isNotBlank() } ?: "TBA"
        val runtimeText = formatRuntime(runtime)

        val fullCast = credits?.cast
            .orEmpty()
            .sortedBy { it.order }
            .map { castMember ->
                CreditItem(
                    id = castMember.id,
                    mediaType = MediaType.PERSON,
                    name = castMember.name,
                    role = castMember.character?.takeIf { it.isNotBlank() } ?: "Cast",
                    department = "Acting",
                    imageUrl = TmdbConfig.profileUrl(castMember.profilePath)
                )
            }
            .distinctBy { it.id to it.role }

        val fullCrew = credits?.crew
            .orEmpty()
            .map { crewMember ->
                CreditItem(
                    id = crewMember.id,
                    mediaType = MediaType.PERSON,
                    name = crewMember.name,
                    role = crewMember.job?.takeIf { it.isNotBlank() } ?: crewMember.department ?: "Crew",
                    department = crewMember.department?.takeIf { it.isNotBlank() } ?: "Crew",
                    imageUrl = TmdbConfig.profileUrl(crewMember.profilePath)
                )
            }
            .distinctBy { it.id to it.role }
            .sortedWith(
                compareBy<CreditItem> { crewJobPriority(it.role, it.department) }
                    .thenBy { it.department.orEmpty() }
                    .thenBy { it.name }
            )

        return TitleDetail(
            id = id,
            mediaType = MediaType.MOVIE,
            title = title,
            tagline = tagline.orEmpty(),
            releaseYear = year,
            runtimeOrSeasons = runtimeText,
            rating = voteAverage,
            genres = genres.map { it.name },
            overview = overview?.takeIf { it.isNotBlank() } ?: "No overview available.",
            cast = fullCast,
            crew = fullCrew,
            watchProviders = watchProviders.toWatchProvidersInfo(regionCode),
            posterUrl = TmdbConfig.posterUrl(posterPath, size = "w500"),
            backdropUrl = TmdbConfig.backdropUrl(backdropPath),
            voteCount = voteCount,
            status = status.orEmpty()
        )
    }

    private fun TmdbTvDetailDto.toTitleDetail(regionCode: String): TitleDetail {
        val year = firstAirDate?.take(4)?.takeIf { it.isNotBlank() } ?: "TBA"
        val seasonsText = buildList {
            numberOfSeasons?.takeIf { it > 0 }?.let { add("$it ${if (it == 1) "Season" else "Seasons"}") }
            numberOfEpisodes?.takeIf { it > 0 }?.let { add("$it ${if (it == 1) "Episode" else "Episodes"}") }
        }.joinToString(" • ").ifBlank { "TV Series" }

        val fullCast = aggregateCredits?.cast
            .orEmpty()
            .sortedBy { it.order }
            .map { castMember ->
                val rolesText = castMember.roles
                    .mapNotNull { it.character?.takeIf { name -> name.isNotBlank() } }
                    .distinct()
                    .take(2)
                    .joinToString(" / ")
                    .ifBlank { "Cast" }

                CreditItem(
                    id = castMember.id,
                    mediaType = MediaType.PERSON,
                    name = castMember.name,
                    role = rolesText,
                    department = "Acting",
                    imageUrl = TmdbConfig.profileUrl(castMember.profilePath),
                    episodeCount = castMember.totalEpisodeCount.takeIf { it > 0 }
                )
            }
            .distinctBy { it.id to it.role }

        val creators = createdBy.map { creator ->
            CreditItem(
                id = creator.id,
                mediaType = MediaType.PERSON,
                name = creator.name,
                role = "Creator",
                department = "Creating",
                imageUrl = TmdbConfig.profileUrl(creator.profilePath)
            )
        }

        val crewMembers = aggregateCredits?.crew
            .orEmpty()
            .map { crewMember ->
                val jobsText = crewMember.jobs
                    .mapNotNull { it.job?.takeIf { title -> title.isNotBlank() } }
                    .distinct()
                    .take(2)
                    .joinToString(", ")
                    .ifBlank { crewMember.department ?: "Crew" }

                CreditItem(
                    id = crewMember.id,
                    mediaType = MediaType.PERSON,
                    name = crewMember.name,
                    role = jobsText,
                    department = crewMember.department?.takeIf { it.isNotBlank() } ?: "Crew",
                    imageUrl = TmdbConfig.profileUrl(crewMember.profilePath),
                    episodeCount = crewMember.totalEpisodeCount.takeIf { it > 0 }
                )
            }

        val fullCrew = (creators + crewMembers)
            .distinctBy { it.id to it.role }
            .sortedWith(
                compareBy<CreditItem> { crewJobPriority(it.role, it.department) }
                    .thenByDescending { it.episodeCount ?: 0 }
                    .thenBy { it.name }
            )

        // Show Season 1..N first, and place Season 0 (Specials) at the end
        val mappedSeasons = seasons
            .sortedWith(compareBy<io.github.johndoe3141.cinedex.data.remote.TmdbSeasonSummaryDto> { it.seasonNumber == 0 }.thenBy { it.seasonNumber })
            .map { season ->
                SeasonSummary(
                    id = season.id,
                    seasonNumber = season.seasonNumber,
                    name = season.name.ifBlank {
                        if (season.seasonNumber == 0) "Specials" else "Season ${season.seasonNumber}"
                    },
                    episodeCount = season.episodeCount,
                    airYear = season.airDate?.take(4)?.takeIf { it.isNotBlank() },
                    posterUrl = TmdbConfig.posterUrl(season.posterPath, size = "w342"),
                    overview = season.overview.orEmpty(),
                    rating = season.voteAverage?.takeIf { it > 0.0 }
                )
            }

        return TitleDetail(
            id = id,
            mediaType = MediaType.TV,
            title = name,
            tagline = tagline.orEmpty(),
            releaseYear = year,
            runtimeOrSeasons = seasonsText,
            rating = voteAverage,
            genres = genres.map { it.name },
            overview = overview?.takeIf { it.isNotBlank() } ?: "No overview available.",
            cast = fullCast,
            crew = fullCrew,
            seasons = mappedSeasons,
            watchProviders = watchProviders.toWatchProvidersInfo(regionCode),
            posterUrl = TmdbConfig.posterUrl(posterPath, size = "w500"),
            backdropUrl = TmdbConfig.backdropUrl(backdropPath),
            voteCount = voteCount,
            status = status.orEmpty()
        )
    }

    private fun TmdbSeasonDetailDto.toSeasonDetail(): SeasonDetail {
        val mappedEpisodes = episodes
            .sortedBy { it.episodeNumber }
            .map { ep ->
                EpisodeItem(
                    id = ep.id,
                    episodeNumber = ep.episodeNumber,
                    name = ep.name.ifBlank { "Episode ${ep.episodeNumber}" },
                    overview = ep.overview?.takeIf { it.isNotBlank() } ?: "No overview available.",
                    airDate = ep.airDate?.takeIf { it.isNotBlank() },
                    runtimeMinutes = ep.runtime?.takeIf { it > 0 },
                    rating = ep.voteAverage?.takeIf { it > 0.0 },
                    stillUrl = TmdbConfig.stillUrl(ep.stillPath),
                    guestStars = ep.guestStars
                        .sortedBy { it.order }
                        .map { guest ->
                            CreditItem(
                                id = guest.id,
                                mediaType = MediaType.PERSON,
                                name = guest.name,
                                role = guest.character?.takeIf { it.isNotBlank() } ?: "Guest Star",
                                imageUrl = TmdbConfig.profileUrl(guest.profilePath)
                            )
                        }
                        .distinctBy { it.id to it.role }
                )
            }

        return SeasonDetail(
            id = id,
            seasonNumber = seasonNumber,
            name = name.ifBlank { if (seasonNumber == 0) "Specials" else "Season $seasonNumber" },
            overview = overview.orEmpty(),
            airDate = airDate?.takeIf { it.isNotBlank() },
            posterUrl = TmdbConfig.posterUrl(posterPath, size = "w342"),
            episodes = mappedEpisodes
        )
    }

    private fun TmdbEpisodeDetailDto.toEpisodeDetail(tvId: Int): EpisodeDetail {
        val regularCast = credits?.cast
            .orEmpty()
            .sortedBy { it.order }
            .map { member ->
                CreditItem(
                    id = member.id,
                    mediaType = MediaType.PERSON,
                    name = member.name,
                    role = member.character?.takeIf { it.isNotBlank() } ?: "Cast",
                    department = "Acting",
                    imageUrl = TmdbConfig.profileUrl(member.profilePath)
                )
            }

        val guestCastSource = credits?.guestStars?.takeIf { it.isNotEmpty() } ?: guestStars
        val mappedGuests = guestCastSource
            .sortedBy { it.order }
            .map { guest ->
                val character = guest.character?.takeIf { it.isNotBlank() }
                CreditItem(
                    id = guest.id,
                    mediaType = MediaType.PERSON,
                    name = guest.name,
                    role = if (character != null) "$character (Guest)" else "Guest Star",
                    department = "Guest Stars",
                    imageUrl = TmdbConfig.profileUrl(guest.profilePath)
                )
            }

        val combinedCast = (regularCast + mappedGuests).distinctBy { it.id }

        val crewSource = credits?.crew?.takeIf { it.isNotEmpty() } ?: crew
        val mappedCrew = crewSource
            .map { crewMember ->
                CreditItem(
                    id = crewMember.id,
                    mediaType = MediaType.PERSON,
                    name = crewMember.name,
                    role = crewMember.job?.takeIf { it.isNotBlank() } ?: crewMember.department ?: "Crew",
                    department = crewMember.department?.takeIf { it.isNotBlank() } ?: "Crew",
                    imageUrl = TmdbConfig.profileUrl(crewMember.profilePath)
                )
            }
            .distinctBy { it.id to it.role }
            .sortedWith(
                compareBy<CreditItem> { crewJobPriority(it.role, it.department) }
                    .thenBy { it.department.orEmpty() }
                    .thenBy { it.name }
            )

        return EpisodeDetail(
            id = id,
            tvId = tvId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            name = name.ifBlank { "Episode $episodeNumber" },
            overview = overview?.takeIf { it.isNotBlank() } ?: "No description available.",
            airDate = airDate?.takeIf { it.isNotBlank() },
            runtimeMinutes = runtime?.takeIf { it > 0 },
            rating = voteAverage,
            voteCount = voteCount,
            stillUrl = TmdbConfig.stillUrl(stillPath, size = "w780"),
            cast = combinedCast,
            crew = mappedCrew
        )
    }

    private fun TmdbPersonDetailDto.toPersonDetail(includeAdult: Boolean): PersonDetail {
        data class ScoredCredit(
            val voteCount: Int,
            val popularity: Double,
            val dateSortKey: String,
            val credit: CreditItem
        )

        val castScored = combinedCredits?.cast.orEmpty()
            .filter { includeAdult || !it.adult }
            .mapNotNull { credit ->
            val type = when (credit.mediaType) {
                "movie" -> MediaType.MOVIE
                "tv" -> MediaType.TV
                else -> return@mapNotNull null
            }
            val title = (credit.title ?: credit.name)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val rawDate = (credit.releaseDate ?: credit.firstAirDate)?.takeIf { it.isNotBlank() }
            val year = rawDate?.take(4)
            ScoredCredit(
                voteCount = credit.voteCount,
                popularity = credit.popularity,
                dateSortKey = rawDate ?: "",
                credit = CreditItem(
                    id = credit.id,
                    mediaType = type,
                    name = title,
                    role = credit.character?.takeIf { it.isNotBlank() } ?: "Cast",
                    department = "Acting",
                    imageUrl = TmdbConfig.posterUrl(credit.posterPath, size = "w342"),
                    year = year,
                    episodeCount = credit.episodeCount?.takeIf { it > 0 }
                )
            )
        }

        val crewScored = combinedCredits?.crew.orEmpty()
            .filter { includeAdult || !it.adult }
            .mapNotNull { credit ->
            val type = when (credit.mediaType) {
                "movie" -> MediaType.MOVIE
                "tv" -> MediaType.TV
                else -> return@mapNotNull null
            }
            val title = (credit.title ?: credit.name)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val rawDate = (credit.releaseDate ?: credit.firstAirDate)?.takeIf { it.isNotBlank() }
            val year = rawDate?.take(4)
            ScoredCredit(
                voteCount = credit.voteCount,
                popularity = credit.popularity,
                dateSortKey = rawDate ?: "",
                credit = CreditItem(
                    id = credit.id,
                    mediaType = type,
                    name = title,
                    role = credit.job?.takeIf { it.isNotBlank() } ?: credit.department ?: "Crew",
                    department = credit.department?.takeIf { it.isNotBlank() } ?: "Crew",
                    imageUrl = TmdbConfig.posterUrl(credit.posterPath, size = "w342"),
                    year = year,
                    episodeCount = credit.episodeCount?.takeIf { it > 0 }
                )
            )
        }

        // Known For carousel: top 10 most notable works, prioritizing primary department
        val prioritized = if (knownForDepartment.equals("Acting", ignoreCase = true)) {
            castScored + crewScored
        } else {
            crewScored + castScored
        }

        val knownForTop = prioritized
            .sortedWith(compareByDescending<ScoredCredit> { it.voteCount }.thenByDescending { it.popularity })
            .map { it.credit }
            .distinctBy { it.mediaType to it.id }
            .take(10)

        // Full filmography: every cast & crew credit sorted newest-first (undated at the end)
        val allCast = castScored
            .sortedWith(compareBy<ScoredCredit> { it.dateSortKey.isEmpty() }.thenByDescending { it.dateSortKey })
            .map { it.credit }
            .distinctBy { Triple(it.mediaType, it.id, it.role) }

        val allCrew = crewScored
            .sortedWith(compareBy<ScoredCredit> { it.dateSortKey.isEmpty() }.thenByDescending { it.dateSortKey })
            .map { it.credit }
            .distinctBy { Triple(it.mediaType, it.id, it.role) }

        return PersonDetail(
            id = id,
            name = name,
            knownForDepartment = knownForDepartment?.takeIf { it.isNotBlank() } ?: "Film & TV",
            birthday = birthday?.takeIf { it.isNotBlank() } ?: "Unknown",
            placeOfBirth = placeOfBirth?.takeIf { it.isNotBlank() } ?: "Unknown",
            biography = biography?.takeIf { it.isNotBlank() } ?: "No biography available.",
            knownForCredits = knownForTop,
            allCastCredits = allCast,
            allCrewCredits = allCrew,
            profileUrl = TmdbConfig.profileUrl(profilePath, size = "w342"),
            deathday = deathday?.takeIf { it.isNotBlank() }
        )
    }

    private fun crewJobPriority(role: String, department: String?): Int {
        return when {
            role.contains("Creator", ignoreCase = true) -> 0
            role.contains("Showrunner", ignoreCase = true) -> 1
            role.equals("Director", ignoreCase = true) -> 2
            role.contains("Screenplay", ignoreCase = true) || role.equals("Writer", ignoreCase = true) -> 3
            role.contains("Executive Producer", ignoreCase = true) -> 4
            role.equals("Producer", ignoreCase = true) -> 5
            department.equals("Directing", ignoreCase = true) -> 6
            department.equals("Writing", ignoreCase = true) -> 7
            department.equals("Production", ignoreCase = true) -> 8
            else -> 9
        }
    }

    private fun TmdbWatchProvidersResponseDto?.toWatchProvidersInfo(regionCode: String): WatchProvidersInfo? {
        val regionData = this?.results?.get(regionCode) ?: return null
        fun List<TmdbWatchProviderDto>.toDomain(): List<WatchProviderItem> =
            sortedBy { it.displayPriority }
                .distinctBy { it.providerId }
                .map { dto ->
                    WatchProviderItem(
                        id = dto.providerId,
                        name = dto.providerName,
                        logoUrl = TmdbConfig.logoUrl(dto.logoPath)
                    )
                }

        return WatchProvidersInfo(
            regionCode = regionCode,
            justWatchLink = regionData.link?.takeIf { it.isNotBlank() },
            stream = regionData.flatrate.toDomain(),
            rent = regionData.rent.toDomain(),
            buy = regionData.buy.toDomain()
        )
    }

    private fun formatRuntime(minutes: Int?): String {
        if (minutes == null || minutes <= 0) return "Runtime TBA"
        val hours = minutes / 60
        val mins = minutes % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    companion object {
        private const val MIN_TRENDING_PAGE_ITEMS = 10
    }
}

/**
 * Client-side adult & trending-people quality filter.
 *
 * TMDB's `/3/trending/{mediaType}/week` endpoints do not accept `include_adult`, and
 * `/3/trending/person/week` frequently includes adult-industry profiles (some flagged `adult: true`,
 * others with empty or very low-vote `known_for` credits). When `includeAdult` is false:
 * - Drops any result with `adult == true` or any person whose `known_for` contains an `adult == true` title.
 * - On the Trending People feed only (never on explicit searches), requires at least one non-adult
 *   `known_for` credit with at least [MIN_TRENDING_PERSON_KNOWN_FOR_VOTES] TMDB votes.
 */
internal object TmdbContentFilter {
    const val MIN_TRENDING_PERSON_KNOWN_FOR_VOTES = 50

    fun shouldIncludeSearchResult(
        dto: TmdbSearchResultDto,
        forcedType: MediaType?,
        includeAdult: Boolean,
        isTrendingFeed: Boolean
    ): Boolean {
        if (includeAdult) return true
        if (dto.adult) return false

        val resolvedType = forcedType ?: when (dto.mediaType) {
            "movie" -> MediaType.MOVIE
            "tv" -> MediaType.TV
            "person" -> MediaType.PERSON
            else -> null
        }

        if (resolvedType == MediaType.PERSON) {
            if (dto.knownFor.any { it.adult }) return false
            if (isTrendingFeed) {
                val hasMainstreamCredit = dto.knownFor.any {
                    !it.adult && it.voteCount >= MIN_TRENDING_PERSON_KNOWN_FOR_VOTES
                }
                if (!hasMainstreamCredit) return false
            }
        }
        return true
    }
}
