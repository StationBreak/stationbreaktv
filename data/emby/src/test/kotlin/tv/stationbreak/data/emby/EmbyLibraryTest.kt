// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Library reads against the shapes in the Emby REST docs (views, items, BaseItemDto). The values are invented.
 * Nothing here is a live server.
 */
class EmbyLibraryTest {
    private val emby = FakeEmby()

    @AfterTest
    fun tearDown() = emby.close()

    private val token = fake("token")
    private val session by lazy { testSession(emby.address, token = token) }
    private val films = Library(ItemId("libMovies"), "Films", LibraryKind.Movies)

    @Test
    fun viewsKeepTheDocumentedVideoLibrariesAndDropTheRest() {
        emby.on("GET", "/emby/Users/user1/Views") {
            emby.json(
                """
                {"Items":[
                  {"Id":"libMovies","Name":"Films","CollectionType":"movies"},
                  {"Id":"libShows","Name":"Shows","CollectionType":"tvshows"},
                  {"Id":"libMix","Name":"Everything"},
                  {"Id":"libHome","Name":"Clips","CollectionType":"homevideos"},
                  {"Id":"libMusicVid","Name":"Concerts","CollectionType":"musicvideos"},
                  {"Id":"libMusic","Name":"Songs","CollectionType":"music"},
                  {"Id":"libLive","Name":"Live","CollectionType":"livetv"},
                  {"Id":"libBooks","Name":"Books","CollectionType":"books"}
                ],"TotalRecordCount":8}
                """.trimIndent(),
            )
        }
        val libraries = runBlocking { testAdapter().libraries(session) }.getOrNull()
        assertEquals(
            listOf(
                Library(ItemId("libMovies"), "Films", LibraryKind.Movies),
                Library(ItemId("libShows"), "Shows", LibraryKind.TvShows),
                Library(ItemId("libMix"), "Everything", LibraryKind.Mixed),
                Library(ItemId("libHome"), "Clips", LibraryKind.HomeVideos),
                Library(ItemId("libMusicVid"), "Concerts", LibraryKind.MusicVideos),
            ),
            libraries,
        )
    }

    @Test
    fun theViewsRequestUsesTheDocumentedRouteAndPutsNoTokenInTheUrl() {
        emby.on("GET", "/emby/Users/user1/Views") { emby.json("""{"Items":[],"TotalRecordCount":0}""") }
        runBlocking { testAdapter().libraries(session) }
        val sent = emby.requests("/emby/Users/user1/Views").single()
        assertEquals("false", sent.url.queryParameter("IncludeExternalContent"))
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
        assertNull(sent.url.queryParameter("includeHidden"))
    }

    @Test
    fun anItemPageMapsMovieSeriesSeasonAndEpisode() {
        // 90 minutes in the documented 100 ns ticks.
        val ticks = 90.minutes.inWholeMilliseconds * 10_000
        emby.on("GET", "/emby/Users/user1/Items") {
            emby.json(
                """
                {"Items":[
                  {"Id":"movie1","Name":"Lighthouse","Type":"Movie","RunTimeTicks":$ticks,
                   "ProductionYear":2002,"OfficialRating":"PG","Genres":["Contract Adventure"],
                   "PremiereDate":"2001-03-04T23:30:00-05:00",
                   "Studios":[{"Name":"Quiet Sea","Id":1}],
                   "ProviderIds":{"Imdb":"tt0000001","Bad":"has space"}},
                  {"Id":"series1","Name":"Test Show","Type":"Series","OfficialRating":" "},
                  {"Id":"season1","Name":"Season 1","Type":"Season","IndexNumber":1,"SeriesId":"series1"},
                  {"Id":"episode1","Name":"Pilot","Type":"Episode","IndexNumber":3,"ParentIndexNumber":1,
                   "SeriesId":"series1","SeasonId":"season1","SeriesName":"Test Show","RunTimeTicks":$ticks},
                  {"Id":"trailer1","Name":"Teaser","Type":"Trailer"}
                ],"TotalRecordCount":5,"StartIndex":0}
                """.trimIndent(),
            )
        }
        val page = runBlocking { testAdapter().items(session, films, 0, 50) }.getOrNull()!!
        assertEquals(5, page.totalCount)
        val movie = page.items[0]
        assertEquals(ItemKind.Movie, movie.kind)
        assertEquals(90.minutes, movie.runtime)
        assertEquals(2002, movie.productionYear)
        assertEquals("PG", movie.officialRating)
        assertEquals(listOf("Contract Adventure"), movie.genres)
        assertEquals("2001-03-05", movie.premiereDate)
        assertEquals(listOf("Quiet Sea"), movie.studios)
        assertEquals(mapOf("imdb" to "tt0000001"), movie.providerIds)
        assertEquals(ItemKind.Series, page.items[1].kind)
        assertEquals(" ", page.items[1].officialRating)
        assertEquals(ItemKind.Season, page.items[2].kind)
        assertEquals(1, page.items[2].seasonNumber)
        assertNull(page.items[2].episodeNumber)
        val episode = page.items[3]
        assertEquals(ItemKind.Episode, episode.kind)
        assertEquals(3, episode.episodeNumber)
        assertEquals(1, episode.seasonNumber)
        assertEquals(ItemId("series1"), episode.seriesId)
        assertEquals(ItemId("season1"), episode.seasonId)
        assertEquals("Test Show", episode.seriesName)
        assertEquals(90.minutes, episode.runtime)
        assertEquals(ItemKind.Other, page.items[4].kind)
    }

    @Test
    fun existingLibraryIdsAsksForTheLibraryTypeSoARealEmbyAnswersAndKeepsOnlyTheIdsAsked() {
        emby.on("GET", "/emby/Users/user1/Items") {
            emby.json("""{"Items":[{"Id":"3","Name":"Movies"},{"Id":"9","Name":"Other"}],"TotalRecordCount":2}""")
        }
        // The caller's IDs are the canonical ones the adapter handed out; the server is asked with its own numbers.
        val three = NumericIds.fromWire("3")
        val found = runBlocking { testAdapter().existingLibraryIds(session, setOf(three, NumericIds.fromWire("5"))) }
        assertEquals(setOf(three), found.getOrNull())
        val sent = emby.requests("/emby/Users/user1/Items").single()
        assertEquals("3,5", sent.url.queryParameter("Ids"))
        assertEquals("CollectionFolder", sent.url.queryParameter("IncludeItemTypes"))
    }

    @Test
    fun theWatchedListingIsTheIdListingFilteredToWhatTheUserPlayed() {
        emby.on("GET", "/emby/Users/user1/Items") {
            emby.json("""{"Items":[{"Id":"3"},{"Id":"4"}],"TotalRecordCount":2}""")
        }
        val page = runBlocking { testAdapter().playedItemIds(session, films, 0, 50) }.getOrNull()
        val sent = emby.requests("/emby/Users/user1/Items").single()
        assertEquals("IsPlayed", sent.url.queryParameter("Filters"))
        assertEquals("libMovies", sent.url.queryParameter("ParentId"))
        assertEquals("true", sent.url.queryParameter("Recursive"))
        assertEquals(listOf(NumericIds.fromWire("3"), NumericIds.fromWire("4")), page?.ids)
        assertEquals(2, page?.totalCount)
    }

    @Test
    fun theItemQueryUsesDocumentedNamesAndDoesNotAskForUndocumentedFields() {
        emby.on("GET", "/emby/Users/user1/Items") { emby.json("""{"Items":[],"TotalRecordCount":0,"StartIndex":0}""") }
        runBlocking { testAdapter().items(session, films, 0, 50) }
        val sent = emby.requests("/emby/Users/user1/Items").single()
        assertEquals("libMovies", sent.url.queryParameter("ParentId"))
        assertEquals("SortName", sent.url.queryParameter("SortBy"))
        assertEquals("Ascending", sent.url.queryParameter("SortOrder"))
        assertEquals("0", sent.url.queryParameter("StartIndex"))
        assertEquals("50", sent.url.queryParameter("Limit"))
        assertEquals("false", sent.url.queryParameter("GroupItemsIntoCollections"))
        assertNull(sent.url.queryParameter("Recursive"))
        assertNull(sent.url.queryParameter("Fields"))
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun aLibraryPageAsksForTheDocumentedVideoTypesAndOnlyPublishedFields() {
        emby.on("GET", "/emby/Users/user1/Items") {
            emby.json("""{"Items":[],"TotalRecordCount":0,"StartIndex":0}""")
        }
        val since = Instant.fromEpochMilliseconds(1_700_000_000_000)
        runBlocking { testAdapter().libraryItems(session, films, 0, 20, since) }
        val sent = emby.requests("/emby/Users/user1/Items").single()
        assertEquals("true", sent.url.queryParameter("Recursive"))
        assertEquals("Movie,Episode,Video,MusicVideo", sent.url.queryParameter("IncludeItemTypes"))
        assertEquals("true", sent.url.queryParameter("EnableTotalRecordCount"))
        assertEquals(since.toString(), sent.url.queryParameter("MinDateLastSaved"))
        val fields =
            sent.url
                .queryParameter("Fields")
                .orEmpty()
                .split(",")
        assertEquals(
            listOf("DateCreated", "Genres", "ParentId", "ProviderIds", "Studios", "Taglines"),
            fields,
        )
        assertTrue("OfficialRating" !in fields)
        assertTrue("RunTimeTicks" !in fields)
        assertTrue("PremiereDate" !in fields)
        assertTrue("Tags" !in fields)
    }

    @Test
    fun aLaterPageDoesNotAskForTheTotalAndDoesNotNeedOne() {
        emby.on("GET", "/emby/Users/user1/Items") {
            emby.json("""{"Items":[{"Id":"movie9","Name":"Nine","Type":"Movie"}]}""")
        }
        val page = runBlocking { testAdapter().libraryItems(session, films, 20, 20, null) }.getOrNull()!!
        assertNull(page.totalCount)
        assertEquals(ItemId("movie9"), page.items.single().id)
        val sent = emby.requests("/emby/Users/user1/Items").single()
        assertEquals("false", sent.url.queryParameter("EnableTotalRecordCount"))
        assertEquals("20", sent.url.queryParameter("StartIndex"))
    }

    @Test
    fun aFirstLibraryPageWithoutATotalIsAServerError() {
        emby.on("GET", "/emby/Users/user1/Items") { emby.json("""{"Items":[]}""") }
        val error = runBlocking { testAdapter().libraryItems(session, films, 0, 20, null) }.errorOrNull()
        assertIs<MediaServerError.ServerError>(error)
    }

    @Test
    fun seriesByIdReadsASeriesAndTreatsAnythingElseAsMissing() {
        emby.on("GET", "/emby/Users/user1/Items/series1") {
            emby.json(
                """
                {"Id":"series1","Name":"Test Show","Type":"Series","OfficialRating":"TV-14",
                 "Genres":["Contract Drama"],"Tags":["contract slow burn"]}
                """.trimIndent(),
            )
        }
        val series = runBlocking { testAdapter().seriesById(session, ItemId("series1")) }.getOrNull()!!
        assertEquals("Test Show", series.name)
        assertEquals("TV-14", series.officialRating)
        assertEquals(listOf("Contract Drama"), series.genres)
        assertEquals(listOf("contract slow burn"), series.tags)
        emby.on("GET", "/emby/Users/user1/Items/movie1") {
            emby.json("""{"Id":"movie1","Name":"Lighthouse","Type":"Movie"}""")
        }
        assertNull(runBlocking { testAdapter().seriesById(session, ItemId("movie1")) }.getOrNull())
        emby.on("GET", "/emby/Users/user1/Items/gone") { emby.status(404) }
        assertNull(runBlocking { testAdapter().seriesById(session, ItemId("gone")) }.getOrNull())
    }

    @Test
    fun aBadPageSizeThrowsBeforeAnyRequest() {
        assertFailsWith<IllegalArgumentException> {
            runBlocking { testAdapter().items(session, films, 0, 0) }
        }
        assertEquals(0, emby.log.size)
    }

    @Test
    fun anIdTheDomainRefusesFailsThePage() {
        emby.on("GET", "/emby/Users/user1/Items") {
            emby.json("""{"Items":[{"Id":"not an id","Name":"Nope","Type":"Movie"}],"TotalRecordCount":1}""")
        }
        val error = runBlocking { testAdapter().items(session, films, 0, 10) }.errorOrNull()
        assertIs<MediaServerError.NotAMediaServer>(error)
    }

    @Test
    fun aUserIdThatIsNotOneSegmentSendsNothing() {
        val odd = session.copy(userId = UserId("a/b"))
        val error = runBlocking { testAdapter().libraries(odd) }.errorOrNull()
        assertIs<MediaServerError.NotAMediaServer>(error)
        assertEquals(0, emby.log.size)
    }

    @Test
    fun htmlAndARejectedTokenAreNotALibrary() {
        emby.on("GET", "/emby/Users/user1/Views") { emby.json("<html>no</html>") }
        assertIs<MediaServerError.NotAMediaServer>(runBlocking { testAdapter().libraries(session) }.errorOrNull())
        emby.on("GET", "/emby/Users/user1/Views") { emby.status(401) }
        assertIs<MediaServerError.SessionExpired>(runBlocking { testAdapter().libraries(session) }.errorOrNull())
    }
}
