// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

// Shapes from developer.plex.tv /library/sections/{id}/all, with the numbers the demo server recorded (#1505):
// `totalSize` beside the page, and size 0 answering the total with no entries. Titles and ids are invented.
private fun entry(
    key: String,
    type: String,
    title: String = "t$key",
) = """{"ratingKey":"$key","type":"$type","title":"$title"}"""

private fun list(
    total: Int?,
    vararg entries: String,
): String {
    val totalPart = total?.let { ""","totalSize":$it""" }.orEmpty()
    val metadata = if (entries.isEmpty()) "" else ""","Metadata":[${entries.joinToString(",")}]"""
    return """{"MediaContainer":{"size":${entries.size}$totalPart$metadata}}"""
}

class PlexItemsClientTest {
    private val plex = FakePlexTv { json(list(81)) }
    private val raw = fake("server")
    private val token = AccessToken(raw)
    private val transport = plex.transport()
    private val listing = PlexListing(transport)
    private val client = PlexItemsClient(transport, listing)
    private val seasons = PlexSeasonIds(PlexLibraryClient(transport), listing)
    private val movies = Library(NumericIds.fromWire("1"), "Movies", LibraryKind.Movies)
    private val shows = Library(NumericIds.fromWire("2"), "TV Shows", LibraryKind.TvShows)

    @AfterTest
    fun close() = plex.close()

    private fun answer(body: (RecordedRequest) -> MockResponse) {
        plex.reply = { body(plex.log.last()) }
    }

    private fun <T> ok(result: ServerResult<T>): T = (result as ServerResult.Success).value

    private fun id(value: String) = NumericIds.fromWire(value)

    private fun RecordedRequest.type() = url.queryParameter("type")

    @Test
    fun aMoviePageAsksForMoviesSortedByTitleWithThePagingHeadersAndTheTokenInTheHeaderOnly() =
        runBlocking {
            plex.reply = { json(list(81, entry("10", "movie"), entry("11", "movie"))) }

            val page = ok(client.libraryItems(token, movies, 0, 2, null))

            val request = plex.log.single()
            assertEquals("/library/sections/1/all", request.url.encodedPath)
            assertEquals("1", request.type())
            assertEquals("titleSort", request.url.queryParameter("sort"))
            assertEquals("0", request.headers["X-Plex-Container-Start"])
            assertEquals("2", request.headers["X-Plex-Container-Size"])
            assertEquals(raw, request.headers["X-Plex-Token"])
            assertFalse(raw in request.url.toString())
            assertNull(request.url.queryParameter("updatedAt>"))
            assertEquals(81, page.totalCount)
            assertEquals(listOf(id("10"), id("11")), page.items.map { it.id })
        }

    @Test
    fun theTotalIsOnTheFirstPageOnly() =
        runBlocking {
            plex.reply = { json(list(81, entry("12", "movie"))) }

            val page = ok(client.libraryItems(token, movies, 40, 1, null))

            assertNull(page.totalCount)
            assertEquals(40, page.startIndex)
            assertEquals("40", plex.log.single().headers["X-Plex-Container-Start"])
        }

    @Test
    fun aShowLibraryReadsEpisodesAndAChangedSinceFilterIsUpdatedAtFromTheEpochSecond() =
        runBlocking {
            plex.reply = { json(list(23, entry("20", "episode"))) }

            ok(client.libraryItems(token, shows, 0, 10, Instant.fromEpochSeconds(1_700_000_000)))

            val request = plex.log.single()
            assertEquals("4", request.type())
            assertEquals("1700000000", request.url.queryParameter("updatedAt>"))
            assertTrue("updatedAt%3E=1700000000" in request.url.encodedQuery.orEmpty(), request.url.encodedQuery)
        }

    @Test
    fun theWatchedListingIsTheIdListingFilteredByViewCount() =
        runBlocking {
            plex.reply = { json(list(2, entry("10", "movie"), entry("11", "movie"))) }

            val page = ok(client.playedItemIds(token, movies, 0, 5))

            val request = plex.log.single()
            assertEquals("/library/sections/1/all", request.url.encodedPath)
            assertEquals("1", request.type())
            assertEquals("1", request.url.queryParameter("viewCount>"))
            assertTrue("viewCount%3E=1" in request.url.encodedQuery.orEmpty(), request.url.encodedQuery)
            assertEquals(listOf(id("10"), id("11")), page.ids)
            assertEquals(2, page.totalCount)
        }

    @Test
    fun aRepeatedItemInOnePageIsReturnedOnce() =
        runBlocking {
            plex.reply = { json(list(3, entry("10", "movie", "A"), entry("10", "movie", "B"), entry("11", "movie"))) }

            assertEquals(listOf("A", "t11"), ok(client.libraryItems(token, movies, 0, 5, null)).items.map { it.name })
            assertEquals(listOf(id("10"), id("11")), ok(client.libraryItemIds(token, movies, 0, 5)).ids)
        }

    @Test
    fun anAnswerThatIgnoresTheWindowIsNotPagingAndIsAServerError() =
        runBlocking {
            plex.reply = { json(list(3, entry("1", "movie"), entry("2", "movie"), entry("3", "movie"))) }

            val result = client.libraryItems(token, movies, 0, 2, null)

            assertTrue((result as ServerResult.Failure).error is MediaServerError.ServerError)
        }

    @Test
    fun aFirstPageWithoutATotalIsAServerErrorAndALaterOneNeedsNone() =
        runBlocking {
            plex.reply = { json(list(null, entry("1", "movie"))) }

            val first = client.libraryItems(token, movies, 0, 5, null)
            val later = client.libraryItems(token, movies, 5, 5, null)

            assertTrue((first as ServerResult.Failure).error is MediaServerError.ServerError)
            assertNull(ok(later).totalCount)
        }

    @Test
    fun notAPlexAnswerAndAnExpiredTokenAreErrorsNotEmptyPages() =
        runBlocking {
            plex.reply = { json("""{"nope":1}""") }
            val notPlex = client.libraryItems(token, movies, 0, 5, null)
            assertTrue((notPlex as ServerResult.Failure).error is MediaServerError.ServerError)
            plex.reply = { status(401) }
            val expired = client.libraryItemIds(token, movies, 0, 5)
            assertTrue((expired as ServerResult.Failure).error is MediaServerError.SessionExpired)
        }

    @Test
    fun badPagingArgumentsAreACallersBug() {
        runBlocking {
            assertFailsWith<IllegalArgumentException> { client.libraryItems(token, movies, -1, 5, null) }
            assertFailsWith<IllegalArgumentException> { client.libraryItemIds(token, movies, 0, 0) }
            assertFailsWith<IllegalArgumentException> { client.librarySeries(token, shows, 0, 201, null) }
            assertFailsWith<IllegalArgumentException> { seasons.seasonIds(token, 0, 0) }
        }
        assertTrue(plex.log.isEmpty())
    }

    @Test
    fun everyIdTheLineupReadsIsCanonicalAndAsksTheServerWithItsOwnNumber() =
        runBlocking {
            plex.reply = { json(list(2, entry("10", "movie"), entry("11", "show"))) }

            val page = ok(client.libraryItems(token, movies, 0, 2, null))
            val itemIds = ok(client.libraryItemIds(token, movies, 0, 2)).ids
            val seriesIds = ok(client.librarySeriesIds(token, shows, 0, 2)).ids

            // The rule the lineup applies to every item (ScheduleInputs) and to the account (ownerOf).
            for (found in page.items.map { it.id } + itemIds + seriesIds + movies.id + shows.id) {
                assertNotNull(CanonicalId.parseCanonicalOrNull(found.value), "$found is canonical")
            }
            assertEquals(
                "/library/sections/1/all",
                plex.log
                    .first()
                    .url.encodedPath,
            )
            assertEquals(
                "/library/sections/2/all",
                plex.log
                    .last()
                    .url.encodedPath,
            )
        }

    @Test
    fun seriesComeFromTheShowTypeAndAMovieSectionHasNoneWithoutACall() =
        runBlocking {
            plex.reply = { json(list(1, entry("100", "show", "Harbor"))) }

            val page = ok(client.librarySeries(token, shows, 0, 10, null))
            val ids = ok(client.librarySeriesIds(token, shows, 0, 10))
            val none = ok(client.librarySeries(token, movies, 0, 10, null))

            assertEquals("2", plex.log.first().type())
            assertEquals(listOf("Harbor"), page.series.map { it.name })
            assertEquals(listOf(id("100")), ids.ids)
            assertEquals(2, plex.log.size)
            assertTrue(none.series.isEmpty())
            assertEquals(0, none.totalCount)
            assertNull(ok(client.librarySeries(token, movies, 10, 10, null)).totalCount)
        }

    private val showEntry =
        """{"MediaContainer":{"Metadata":[{"ratingKey":"100","type":"show","title":"Harbor","contentRating":"TV-G",
        "Guid":[{"id":"tvdb://169"}]}]}}"""

    @Test
    fun aSeriesIsReadByIdWithItsProviderIds() =
        runBlocking {
            plex.reply = { json(showEntry) }

            val series = ok(client.seriesById(token, id("100")))!!

            val request = plex.log.single()
            assertEquals("/library/metadata/100", request.url.encodedPath)
            assertEquals("1", request.url.queryParameter("includeGuids"))
            assertEquals("Harbor", series.name)
            assertEquals("TV-G", series.officialRating)
            assertEquals(mapOf("tvdb" to "169"), series.providerIds)
        }

    @Test
    fun noSuchSeriesIsNullButAFailureToReadIsAnError() =
        runBlocking {
            plex.reply = { status(404) }
            assertNull(ok(client.seriesById(token, id("9"))))
            plex.reply = { json(list(1, entry("101", "movie"))) }
            assertNull(ok(client.seriesById(token, id("101"))))
            plex.reply = { json("""{"MediaContainer":{"size":0}}""") }
            assertNull(ok(client.seriesById(token, id("102"))))
            plex.reply = { json("not json") }
            val unreadable = client.seriesById(token, id("103"))
            assertTrue((unreadable as ServerResult.Failure).error is MediaServerError.ServerError)
            plex.reply = { status(500) }
            assertTrue(client.seriesById(token, id("104")) is ServerResult.Failure)
        }

    // Two show sections (3 and 2 seasons) around a movie section: one list of five, in section order.
    private val sections =
        """{"MediaContainer":{"size":3,"Directory":[{"key":"2","type":"show","title":"A"},
        {"key":"1","type":"movie","title":"M"},{"key":"3","type":"show","title":"B"}]}}"""
    private val seasonsOf = mapOf("2" to listOf("21", "22", "23"), "3" to listOf("31", "32"))

    private fun seasonServer() =
        answer { request ->
            val path = request.url.encodedPath
            if (path == "/library/sections") {
                json(sections)
            } else {
                val all = seasonsOf.getValue(path.removePrefix("/library/sections/").substringBefore('/'))
                val start = request.headers["X-Plex-Container-Start"]!!.toInt()
                val size = request.headers["X-Plex-Container-Size"]!!.toInt()
                json(
                    list(
                        all.size,
                        *all
                            .drop(start)
                            .take(size)
                            .map { entry(it, "season") }
                            .toTypedArray(),
                    ),
                )
            }
        }

    @Test
    fun seasonsAreOneListAcrossTheShowSectionsWithTheTotalOnTheFirstPageOnly() =
        runBlocking {
            seasonServer()

            val first = ok(seasons.seasonIds(token, 0, 4))
            val second = ok(seasons.seasonIds(token, 4, 4))
            val middle = ok(seasons.seasonIds(token, 2, 2))

            assertEquals(listOf("21", "22", "23", "31"), first.ids.map { NumericIds.toWire(it) })
            assertEquals(5, first.totalCount)
            assertEquals(listOf("32"), second.ids.map { NumericIds.toWire(it) })
            assertNull(second.totalCount)
            assertEquals(listOf("23", "31"), middle.ids.map { NumericIds.toWire(it) })
            assertTrue(plex.log.none { it.url.encodedPath == "/library/sections/1/all" })
            assertTrue(plex.log.all { it.type() in setOf(null, "3") })
        }

    @Test
    fun aServerWithNoShowSectionHasNoSeasons() =
        runBlocking {
            plex.reply = { json("""{"MediaContainer":{"size":1,"Directory":[{"key":"1","type":"movie"}]}}""") }

            val page = ok(seasons.seasonIds(token, 0, 10))

            assertEquals(emptyList(), page.ids)
            assertEquals(0, page.totalCount)
        }

    @Test
    fun aSeasonCountThatCannotBeReadIsAServerErrorNotAnEmptyList() =
        runBlocking {
            answer { request ->
                if (request.url.encodedPath == "/library/sections") json(sections) else json(list(null))
            }

            assertTrue((seasons.seasonIds(token, 0, 10) as ServerResult.Failure).error is MediaServerError.ServerError)
        }

    @Test
    fun aStartPastTheEndOfTheSeasonsIsAnEmptyPage() =
        runBlocking {
            seasonServer()

            val page = ok(seasons.seasonIds(token, 5, 10))

            assertEquals(emptyList(), page.ids)
            assertNull(page.totalCount)
        }

    @Test
    fun aHostileTotalIsAnError() =
        runBlocking {
            for (total in listOf("-5", "\"many\"", "4294967297", "1.5")) {
                plex.reply = { json("""{"MediaContainer":{"size":0,"totalSize":$total}}""") }
                val result = client.libraryItems(token, movies, 0, 5, null)
                assertTrue((result as ServerResult.Failure).error is MediaServerError.ServerError, total)
            }
        }

    @Test
    fun aLibraryOfAnotherKindHasNoItemsAndNoCall() =
        runBlocking {
            val mixed = Library(NumericIds.fromWire("5"), "Mixed", LibraryKind.Mixed)

            assertEquals(emptyList(), ok(client.libraryItems(token, mixed, 0, 5, null)).items)
            assertEquals(emptyList(), ok(client.libraryItemIds(token, mixed, 0, 5)).ids)
            assertTrue(plex.log.isEmpty())
        }

    @Test
    fun seasonTotalsThatAddPastIntAreClampedNotNegative() =
        runBlocking {
            answer { request ->
                if (request.url.encodedPath == "/library/sections") json(sections) else json(list(Int.MAX_VALUE))
            }

            assertEquals(Int.MAX_VALUE, ok(seasons.seasonIds(token, 0, 1)).totalCount)
        }

    @Test
    fun aSeasonPageAtTheStartNeedsNoTotalBecauseTheCountCallHasIt() =
        runBlocking {
            answer { request ->
                when {
                    request.url.encodedPath == "/library/sections" -> json(sections)
                    request.headers["X-Plex-Container-Size"] == "0" -> json(list(3))
                    else -> json(list(null, entry("21", "season")))
                }
            }

            val page = ok(seasons.seasonIds(token, 0, 1))

            assertEquals(listOf(id("21")), page.ids)
        }

    @Test
    fun aFullLaterPageDoesNotCountTheSectionsAfterIt() =
        runBlocking {
            seasonServer()

            val page = ok(seasons.seasonIds(token, 1, 1))

            assertEquals(listOf("22"), page.ids.map { NumericIds.toWire(it) })
            assertTrue(plex.log.none { it.url.encodedPath == "/library/sections/3/all" })
        }

    @Test
    fun aFullFirstPageStillCountsEverySectionForTheTotal() =
        runBlocking {
            seasonServer()

            val page = ok(seasons.seasonIds(token, 0, 3))

            assertEquals(listOf("21", "22", "23"), page.ids.map { NumericIds.toWire(it) })
            assertEquals(5, page.totalCount)
            assertTrue(plex.log.any { it.url.encodedPath == "/library/sections/3/all" })
        }

    @Test
    fun aSectionBrowsePageHasNoTypeFilterAndTheTotalOnEveryPage() =
        runBlocking {
            plex.reply = { json(list(81, entry("10", "movie", "A"), entry("10", "movie", "B"), entry("11", "movie"))) }

            val first = ok(client.items(token, movies, 0, 5))
            val later = ok(client.items(token, movies, 40, 5))

            val request = plex.log.first()
            assertNull(request.url.queryParameter("type"))
            assertEquals("titleSort", request.url.queryParameter("sort"))
            assertEquals("0", request.headers["X-Plex-Container-Start"])
            assertEquals(81, first.totalCount)
            assertEquals(81, later.totalCount)
            assertEquals(40, later.startIndex)
            assertEquals(listOf("A", "t11"), first.items.map { it.name })
        }

    @Test
    fun aSectionBrowseOfShowsReturnsSeriesAndNeedsATotal() =
        runBlocking {
            plex.reply = { json(list(2, entry("100", "show"))) }
            assertEquals(ItemKind.Series, ok(client.items(token, shows, 0, 5)).items.single().kind)
            plex.reply = { json(list(null, entry("100", "show"))) }
            assertTrue((client.items(token, shows, 7, 5) as ServerResult.Failure).error is MediaServerError.ServerError)
            assertFailsWith<IllegalArgumentException> { client.items(token, shows, 0, 0) }
            assertEquals(2, plex.log.size)
        }

    @Test
    fun aSectionBrowseOfAnotherKindHasNoItemsAndNoCall() =
        runBlocking {
            val mixed = Library(NumericIds.fromWire("5"), "Mixed", LibraryKind.Mixed)

            val page = ok(client.items(token, mixed, 0, 5))

            assertEquals(emptyList(), page.items)
            assertEquals(0, page.totalCount)
            assertTrue(plex.log.isEmpty())
        }
}
