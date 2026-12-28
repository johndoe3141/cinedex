package io.github.johndoe3141.cinedex

import io.github.johndoe3141.cinedex.data.TmdbConfig
import io.github.johndoe3141.cinedex.data.TmdbContentFilter
import io.github.johndoe3141.cinedex.data.TmdbReviewFormatter
import io.github.johndoe3141.cinedex.data.remote.TmdbAccountStatesDto
import io.github.johndoe3141.cinedex.data.remote.TmdbCollectionDetailDto
import io.github.johndoe3141.cinedex.data.remote.TmdbKnownForDto
import io.github.johndoe3141.cinedex.data.remote.TmdbMovieDetailDto
import io.github.johndoe3141.cinedex.data.remote.TmdbRatedEpisodeDto
import io.github.johndoe3141.cinedex.data.remote.TmdbReviewDto
import io.github.johndoe3141.cinedex.data.remote.TmdbSearchResultDto
import io.github.johndoe3141.cinedex.data.remote.TmdbV4ListDto
import io.github.johndoe3141.cinedex.model.BrowseFeed
import io.github.johndoe3141.cinedex.model.MediaType
import io.github.johndoe3141.cinedex.model.SearchFilter
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fast JVM unit tests verifying our Kotlinx Serialization DTOs handle TMDB's
 * real-world JSON edge cases cleanly (runs without an Android emulator!).
 */
class TmdbDtoSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun accountStates_unratedBooleanFalse_parsesAsNullRating() {
        val raw = """
            {
              "id": 693134,
              "favorite": false,
              "rated": false,
              "watchlist": true
            }
        """.trimIndent()

        val dto = json.decodeFromString<TmdbAccountStatesDto>(raw)

        assertTrue(dto.watchlist)
        assertFalse(dto.favorite)
        assertNull(dto.userRatingValue)
    }

    @Test
    fun accountStates_ratedObject_parsesNumericScore() {
        val raw = """
            {
              "id": 693134,
              "favorite": false,
              "rated": { "value": 8.5 },
              "watchlist": false
            }
        """.trimIndent()

        val dto = json.decodeFromString<TmdbAccountStatesDto>(raw)

        assertFalse(dto.watchlist)
        assertEquals(8.5, dto.userRatingValue ?: 0.0, 0.001)
    }

    @Test
    fun v4ListDto_publicHandlesBothIntegerAndBoolean() {
        val intPublic = json.decodeFromString<TmdbV4ListDto>(
            """{"id": 1, "name": "A", "public": 1, "number_of_items": 5}"""
        )
        val intPrivate = json.decodeFromString<TmdbV4ListDto>(
            """{"id": 2, "name": "B", "public": 0, "number_of_items": 0}"""
        )
        val boolPublic = json.decodeFromString<TmdbV4ListDto>(
            """{"id": 3, "name": "C", "public": true, "number_of_items": 2}"""
        )

        assertTrue(intPublic.isPublicFlag)
        assertFalse(intPrivate.isPublicFlag)
        assertTrue(boolPublic.isPublicFlag)
    }

    @Test
    fun movieDetail_parsesNestedWatchProvidersForRegion() {
        val raw = """
            {
              "id": 693134,
              "title": "Dune: Part Two",
              "unknown_future_tmdb_field": 12345,
              "watch/providers": {
                "results": {
                  "US": {
                    "link": "https://www.themoviedb.org/movie/693134/watch?locale=US",
                    "flatrate": [
                      {
                        "provider_id": 1899,
                        "provider_name": "Max",
                        "logo_path": "/max.jpg",
                        "display_priority": 9
                      }
                    ],
                    "rent": []
                  }
                }
              }
            }
        """.trimIndent()

        val dto = json.decodeFromString<TmdbMovieDetailDto>(raw)
        val usProviders = dto.watchProviders?.results?.get("US")

        assertEquals("Dune: Part Two", dto.title)
        assertEquals("https://www.themoviedb.org/movie/693134/watch?locale=US", usProviders?.link)
        assertEquals(1, usProviders?.flatrate?.size)
        assertEquals("Max", usProviders?.flatrate?.first()?.providerName)
    }

    @Test
    fun contentFilter_trendingPeople_filtersAdultAndLowVoteProfiles() {
        val mainstreamActor = TmdbSearchResultDto(
            id = 1,
            adult = false,
            mediaType = "person",
            name = "Clint Eastwood",
            knownFor = listOf(TmdbKnownForDto(adult = false, title = "Gran Torino", voteCount = 10500))
        )
        val flaggedAdultPerson = TmdbSearchResultDto(
            id = 2,
            adult = true,
            mediaType = "person",
            name = "Adult Performer",
            knownFor = listOf(TmdbKnownForDto(adult = false, title = "Some Film", voteCount = 200))
        )
        val adultKnownForPerson = TmdbSearchResultDto(
            id = 3,
            adult = false,
            mediaType = "person",
            name = "Performer With Adult Credit",
            knownFor = listOf(TmdbKnownForDto(adult = true, title = "Adult Film", voteCount = 120))
        )
        val obscureLowVotePerson = TmdbSearchResultDto(
            id = 4,
            adult = false,
            mediaType = "person",
            name = "Unflagged Low-Vote Trending Spike",
            knownFor = listOf(TmdbKnownForDto(adult = false, title = "Obscure Title", voteCount = 61))
        )

        // With includeAdult = false on Trending People: only mainstreamActor passes
        assertTrue(TmdbContentFilter.shouldIncludeSearchResult(mainstreamActor, MediaType.PERSON, includeAdult = false, isTrendingFeed = true))
        assertFalse(TmdbContentFilter.shouldIncludeSearchResult(flaggedAdultPerson, MediaType.PERSON, includeAdult = false, isTrendingFeed = true))
        assertFalse(TmdbContentFilter.shouldIncludeSearchResult(adultKnownForPerson, MediaType.PERSON, includeAdult = false, isTrendingFeed = true))
        assertFalse(TmdbContentFilter.shouldIncludeSearchResult(obscureLowVotePerson, MediaType.PERSON, includeAdult = false, isTrendingFeed = true))

        // On explicit Search (isTrendingFeed = false), non-adult indie/low-vote actors are still searchable
        assertTrue(TmdbContentFilter.shouldIncludeSearchResult(obscureLowVotePerson, MediaType.PERSON, includeAdult = false, isTrendingFeed = false))
        assertFalse(TmdbContentFilter.shouldIncludeSearchResult(flaggedAdultPerson, MediaType.PERSON, includeAdult = false, isTrendingFeed = false))

        // When user explicitly enables includeAdult = true, everything passes
        assertTrue(TmdbContentFilter.shouldIncludeSearchResult(flaggedAdultPerson, MediaType.PERSON, includeAdult = true, isTrendingFeed = true))
        assertTrue(TmdbContentFilter.shouldIncludeSearchResult(obscureLowVotePerson, MediaType.PERSON, includeAdult = true, isTrendingFeed = true))
    }

    @Test
    fun reviewDto_andAvatarUrl_handleGravatarAndStandardPaths() {
        val raw = """
            {
              "id": "rev123",
              "author": "Jane Reviewer",
              "author_details": {
                "name": "Jane Reviewer",
                "username": "janerev",
                "avatar_path": "/https://secure.gravatar.com/avatar/abc.jpg",
                "rating": 8.5
              },
              "content": "**Brilliant** film!<br/>Check [this](https://example.com) &amp; _enjoy_.",
              "created_at": "2025-07-14T10:15:00.000Z"
            }
        """.trimIndent()

        val dto = json.decodeFromString<TmdbReviewDto>(raw)
        assertEquals("rev123", dto.id)
        assertEquals(8.5, dto.authorDetails?.rating ?: 0.0, 0.001)
        assertEquals(
            "https://secure.gravatar.com/avatar/abc.jpg",
            TmdbConfig.avatarUrl(dto.authorDetails?.avatarPath)
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w185/local_avatar.png",
            TmdbConfig.avatarUrl("/local_avatar.png")
        )
        assertEquals(
            "Brilliant film!\nCheck this & enjoy.",
            TmdbReviewFormatter.cleanReviewText(dto.content)
        )
    }

    @Test
    fun ratedEpisodeDto_parsesShowSeasonEpisodeAndRating() {
        val raw = """
            {
              "id": 55501,
              "show_id": 1396,
              "season_number": 5,
              "episode_number": 14,
              "name": "Ozymandias",
              "air_date": "2013-09-15",
              "still_path": "/still.jpg",
              "vote_average": 9.8,
              "rating": 10.0
            }
        """.trimIndent()

        val dto = json.decodeFromString<TmdbRatedEpisodeDto>(raw)
        assertEquals(1396, dto.showId)
        assertEquals(5, dto.seasonNumber)
        assertEquals(14, dto.episodeNumber)
        assertEquals("Ozymandias", dto.name)
        assertEquals(10.0, dto.rating, 0.001)
    }

    @Test
    fun browseFeed_availableForEachSearchFilterMatchesTmdbEndpoints() {
        assertEquals(
            listOf(BrowseFeed.TRENDING, BrowseFeed.POPULAR, BrowseFeed.TOP_RATED),
            BrowseFeed.availableFor(SearchFilter.ALL)
        )
        assertEquals(
            listOf(BrowseFeed.TRENDING, BrowseFeed.POPULAR, BrowseFeed.TOP_RATED, BrowseFeed.NOW_PLAYING, BrowseFeed.UPCOMING),
            BrowseFeed.availableFor(SearchFilter.MOVIES)
        )
        assertEquals(
            listOf(BrowseFeed.TRENDING, BrowseFeed.POPULAR, BrowseFeed.TOP_RATED, BrowseFeed.AIRING_TODAY, BrowseFeed.ON_THE_AIR),
            BrowseFeed.availableFor(SearchFilter.TV_SHOWS)
        )
        assertEquals(
            listOf(BrowseFeed.TRENDING, BrowseFeed.POPULAR),
            BrowseFeed.availableFor(SearchFilter.PEOPLE)
        )
    }

    @Test
    fun movieDetail_parsesVideosCertificationsAndCollection() {
        val raw = """
            {
              "id": 693134,
              "title": "Dune: Part Two",
              "belongs_to_collection": {
                "id": 726871,
                "name": "Dune Collection",
                "poster_path": "/dune_col.jpg"
              },
              "videos": {
                "results": [
                  {
                    "id": "v1",
                    "key": "Way9Dexny3w",
                    "name": "Official Trailer",
                    "site": "YouTube",
                    "type": "Trailer",
                    "official": true
                  }
                ]
              },
              "release_dates": {
                "results": [
                  {
                    "iso_3166_1": "US",
                    "release_dates": [
                      { "certification": "PG-13", "type": 3 }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()

        val dto = json.decodeFromString<TmdbMovieDetailDto>(raw)
        assertEquals(726871, dto.belongsToCollection?.id)
        assertEquals("Dune Collection", dto.belongsToCollection?.name)
        assertEquals("Way9Dexny3w", dto.videos?.results?.firstOrNull()?.key)
        assertEquals(
            "PG-13",
            dto.releaseDates?.results?.firstOrNull { it.iso31661 == "US" }?.releaseDates?.firstOrNull()?.certification
        )

        val colDto = json.decodeFromString<TmdbCollectionDetailDto>(
            """{"id": 726871, "name": "Dune Collection", "overview": "Sci-fi epic", "parts": [{"id": 438631, "title": "Dune"}]}"""
        )
        assertEquals(1, colDto.parts.size)
        assertEquals("Dune", colDto.parts.first().title)
    }
}
