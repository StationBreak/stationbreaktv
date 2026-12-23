// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CollectionMemberKind
import tv.stationbreak.core.model.CollectionMemberKind.Episode
import tv.stationbreak.core.model.CollectionMemberKind.Movie
import tv.stationbreak.core.model.CollectionMemberKind.Series
import tv.stationbreak.core.model.CollectionPage
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

// DOC-DERIVED fixtures (developer.plex.tv): the sections list, a section's `collections` and a collection's
// `children`, with invented titles and ids. Nothing here was recorded from a real server (to verify, #1499)
// except the empty-section answer (#1505).
private const val SECTIONS =
    """{"MediaContainer":{"Directory":[
{"key":"1","type":"movie","title":"Movies"},{"key":"2","type":"show","title":"Shows"},{"key":"3","type":"artist","title":"Music"}]}}"""

private fun container(vararg entries: String): String {
    val list = entries.joinToString(",")
    return """{"MediaContainer":{"size":${entries.size},"Metadata":[$list]}}"""
}

private fun collection(
    key: String,
    title: String,
    updatedAt: Long? = null,
) = """{"ratingKey":"$key","title":"$title","type":"collection"${updatedAt?.let { ""","updatedAt":$it""" }.orEmpty()}}"""

class PlexCollectionsTest {
    private val plex = FakePlexTv { json(SECTIONS) }
    private val raw = fake("server")
    private val token = AccessToken(raw)
    private val sender = plex.transport()
    private val collections = PlexCollections(PlexListing(sender), PlexLibraryClient(sender))
    private val movieCollections = mutableListOf(collection("20", "Zeta", 1_000), collection("21", "alpha", 3_000))
    private val showCollections = mutableListOf(collection("30", "Mid", 2_000), collection("31", "NoDate"))

    init {
        plex.reply = {
            when (
                plex.log
                    .last()
                    .url.encodedPath
            ) {
                "/library/sections" -> json(SECTIONS)
                "/library/sections/1/collections" -> json(container(*windowOf(movieCollections)))
                "/library/sections/2/collections" -> json(container(*windowOf(showCollections)))
                else -> status(404)
            }
        }
    }

    // What a server does with the paging headers: answers only the window asked for.
    private fun windowOf(all: List<String>): Array<String> {
        val request = plex.log.last()
        val start = request.headers["X-Plex-Container-Start"]?.toInt() ?: 0
        val size = request.headers["X-Plex-Container-Size"]?.toInt() ?: all.size
        return all.drop(start).take(size).toTypedArray()
    }

    @AfterTest
    fun close() = plex.close()

    private fun <T> ok(result: ServerResult<T>): T = (result as ServerResult.Success).value

    private fun names(page: CollectionPage) = page.collections.map { it.name }

    @Test
    fun collectionsOfMovieAndShowSectionsAreOneListSortedByNameWithTheTotalOnPageOneOnly() =
        runBlocking {
            val first = ok(collections.collections(token, 0, 3, null))
            val second = ok(collections.collections(token, 3, 3, null))

            assertEquals(listOf("alpha", "Mid", "NoDate"), names(first))
            assertEquals(4, first.totalCount)
            assertEquals(listOf("Zeta"), names(second))
            assertNull(second.totalCount)
            // The music section has no collections to ask for.
            assertFalse(plex.log.any { it.url.encodedPath == "/library/sections/3/collections" })
            assertTrue(plex.log.all { it.headers["X-Plex-Token"] == raw })
            assertFalse(plex.log.any { raw in it.url.toString() })
        }

    @Test
    fun aSectionWithNoCollectionsAsRecordedOnARealServerIsAnEmptyList() =
        runBlocking {
            // Recorded read-only on a real server (#1505): `size` 0, no `totalSize`, no `Metadata`.
            plex.reply = {
                val path =
                    plex.log
                        .last()
                        .url.encodedPath
                if (path == "/library/sections") json(SECTIONS) else json("""{"MediaContainer":{"size":0}}""")
            }

            val page = ok(collections.collections(token, 0, 10, null))

            assertEquals(emptyList<String>(), names(page))
            assertEquals(0, page.totalCount)
        }

    @Test
    fun theRealAnswersOfACollectionListAndItsChildrenReadAsRecorded() =
        runBlocking {
            // Shapes recorded read-only on a real server (#1505): the recorded fields, with invented values.
            val entry =
                """{"ratingKey":"138","key":"/library/collections/138/children","guid":"x","type":"collection",
"subtype":"movie","title":"Demo child","summary":"","index":1,"ratingCount":1,"thumb":"/t","addedAt":1,
"updatedAt":1797790608,"childCount":5,"minYear":1990,"maxYear":2020}"""
            val children =
                """{"MediaContainer":{"size":2,"totalSize":5,"Metadata":[
{"ratingKey":"9","type":"movie","title":"Zed","updatedAt":3,"Media":[{"id":1}]},
{"ratingKey":"4","type":"movie","title":"Alpha","updatedAt":2,"Media":[{"id":2}]}]}}"""
            plex.reply = {
                when (
                    plex.log
                        .last()
                        .url.encodedPath
                ) {
                    "/library/sections" -> json(SECTIONS)
                    "/library/sections/1/collections" -> json("""{"MediaContainer":{"size":1,"Metadata":[$entry]}}""")
                    "/library/sections/2/collections" -> json("""{"MediaContainer":{"size":0}}""")
                    else -> json(children)
                }
            }

            val listed = ok(collections.collections(token, 0, 10, Instant.fromEpochSeconds(1)))
            val page = ok(collections.members(token, NumericIds.fromWire("138"), 0, 2))

            assertEquals(listOf("Demo child"), names(listed))
            assertEquals(1, listed.totalCount)
            // The server's own order is kept (not by title) and the total comes from the paging header's `totalSize`.
            assertEquals(listOf("9", "4"), page.members.map { NumericIds.toWire(it.id) })
            assertEquals(5, page.totalCount)
        }

    @Test
    fun changedSinceKeepsTheNewerAndTheOnesWithNoDate() =
        runBlocking {
            val page = ok(collections.collections(token, 0, 10, Instant.fromEpochSeconds(2_000)))

            assertEquals(listOf("alpha", "Mid", "NoDate"), names(page))
            assertEquals(3, page.totalCount)
        }

    @Test
    fun aSectionWithMoreThanOneWindowIsReadInWindowsOfTheMaximum() =
        runBlocking {
            movieCollections.clear()
            repeat(MediaServer.MAX_PAGE_SIZE + 5) { movieCollections += collection("${100 + it}", "c${1000 + it}") }
            showCollections.clear()

            val page = ok(collections.collections(token, 0, 5, null))

            assertEquals(MediaServer.MAX_PAGE_SIZE + 5, page.totalCount)
            val reads = plex.log.filter { it.url.encodedPath == "/library/sections/1/collections" }
            val starts = reads.map { it.headers["X-Plex-Container-Start"] }
            assertEquals(listOf("0", "${MediaServer.MAX_PAGE_SIZE}"), starts)
        }

    @Test
    fun moreCollectionsThanTheCapIsAServerErrorAndNeverAShortList() =
        runBlocking {
            movieCollections.clear()
            repeat(5_001) { movieCollections += collection("${100 + it}", "c$it") }
            showCollections.clear()

            val result = collections.collections(token, 0, 5, null)

            assertEquals(ServerResult.Failure(MediaServerError.ServerError()), result)
        }

    @Test
    fun collectionIdsAreTheSameListAsIdsWithTheTotalOnPageOne() =
        runBlocking {
            val first = ok(collections.collectionIds(token, 0, 2))
            val second = ok(collections.collectionIds(token, 2, 2))

            assertEquals(listOf("21", "30"), first.ids.map { NumericIds.toWire(it) })
            assertEquals(4, first.totalCount)
            assertEquals(listOf("31", "20"), second.ids.map { NumericIds.toWire(it) })
            assertNull(second.totalCount)
        }

    @Test
    fun aFailedSectionReadIsTheFailureAndAnOddEntryIsDropped() =
        runBlocking {
            showCollections += """{"title":"no key"}"""
            assertEquals(4, ok(collections.collectionIds(token, 0, 10)).totalCount)

            plex.reply = { status(500) }
            assertTrue(collections.collections(token, 0, 5, null) is ServerResult.Failure)
        }

    @Test
    fun aBadPageIsTheCallersBug() {
        assertFailsWith<IllegalArgumentException> { runBlocking { collections.collections(token, -1, 5, null) } }
        assertFailsWith<IllegalArgumentException> { runBlocking { collections.collectionIds(token, 0, 0) } }
        val tooMany = NumericIds.fromWire("9")
        assertFailsWith<IllegalArgumentException> { runBlocking { collections.members(token, tooMany, 0, 201) } }
    }

    @Test
    fun membersAreTheDirectChildrenWithTheirKindsAndTheTotalOnPageOneOnly() =
        runBlocking {
            plex.reply = {
                MockResponse
                    .Builder()
                    .code(200)
                    .body(
                        """{"MediaContainer":{"size":5,"totalSize":9,"Metadata":[
{"ratingKey":"1","type":"movie"},{"ratingKey":"2","type":"show"},{"ratingKey":"3","type":"episode"},
{"ratingKey":"4","type":"track"},{"title":"no key","type":"movie"}]}}""",
                    ).build()
            }

            val page = ok(collections.members(token, NumericIds.fromWire("20"), 0, 5))

            assertEquals(9, page.totalCount)
            val kinds = listOf(Movie, Series, Episode, CollectionMemberKind.Other)
            assertEquals(kinds, page.members.map { it.kind })
            val sent = plex.log.single()
            assertEquals("/library/collections/20/children", sent.url.encodedPath)
            assertEquals("0", sent.headers["X-Plex-Container-Start"])
            assertEquals("5", sent.headers["X-Plex-Container-Size"])
            assertEquals(raw, sent.headers["X-Plex-Token"])
        }

    @Test
    fun aLaterMemberPageHasNoTotalAndAServerThatOverfillsAPageIsAServerError() =
        runBlocking {
            val movie = """{"ratingKey":"1","type":"movie"}"""
            plex.reply = { json(container(movie, """{"ratingKey":"2","type":"movie"}""")) }
            assertNull(ok(collections.members(token, NumericIds.fromWire("20"), 5, 5)).totalCount)

            val overfull = collections.members(token, NumericIds.fromWire("20"), 5, 1)
            assertEquals(ServerResult.Failure(MediaServerError.ServerError()), overfull)
        }
}
