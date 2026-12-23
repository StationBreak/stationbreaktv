// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Doc-derived (developer.plex.tv /library/sections): one section per type; the keys are text.
private const val SECTIONS =
    """{"MediaContainer":{"size":4,"allowSync":false,"title1":"Plex Library","Directory":[
      {"key":"1","type":"movie","title":"Movies","agent":"tv.plex.agents.movie"},
      {"key":"2","type":"show","title":"TV Shows"},
      {"key":"3","type":"artist","title":"Music"},
      {"key":"4","type":"photo","title":"Photos"}]}}"""

class PlexLibraryClientTest {
    private val plex = FakePlexTv { json(SECTIONS) }
    private val client = PlexLibraryClient(plex.transport())
    private val raw = fake("server")
    private val token = AccessToken(raw)

    @AfterTest
    fun close() = plex.close()

    private fun id(value: String) = NumericIds.fromWire(value)

    private fun <T> ok(result: ServerResult<T>): T = (result as ServerResult.Success).value

    @Test
    fun onlyMovieAndShowSectionsAreLibraries() =
        runBlocking {
            val libraries = ok(client.libraries(token))

            val expected = Library(id("1"), "Movies", LibraryKind.Movies)
            assertEquals(listOf(expected, Library(id("2"), "TV Shows", LibraryKind.TvShows)), libraries)
        }

    @Test
    fun theTokenGoesToTheServerInTheHeaderAndTheCallIsTheSectionsList() =
        runBlocking {
            client.libraries(token)

            val request = plex.log.single()
            assertEquals(raw, request.headers["X-Plex-Token"])
            assertEquals("/library/sections", request.url.encodedPath)
            assertEquals("GET", request.method)
            assertFalse(raw in request.url.toString())
        }

    @Test
    fun aSectionOfAnyTypeCountsAsExistingAndAnUnknownIdDoesNot() =
        runBlocking {
            val found = ok(client.existingLibraryIds(token, setOf(id("1"), id("3"), id("4"), id("99"))))

            assertEquals(setOf(id("1"), id("3"), id("4")), found)
        }

    @Test
    fun noSectionsAtAllIsAnEmptyListNotAnError() =
        runBlocking {
            plex.reply = { json("""{"MediaContainer":{"size":0}}""") }

            assertEquals(emptyList(), ok(client.libraries(token)))
            assertEquals(emptySet(), ok(client.existingLibraryIds(token, setOf(id("1")))))
        }

    @Test
    fun anAnswerThatIsNotAPlexContainerIsAServerError() =
        runBlocking {
            val bodies = listOf("{}", "[]", "not json", "", """{"MediaContainer":[]}""")
            for (body in bodies) {
                plex.reply = { json(body) }

                val result = client.libraries(token)

                assertTrue((result as ServerResult.Failure).error is MediaServerError.ServerError, body)
            }
        }

    @Test
    fun aContainerWithNoSectionListIsNotAnEmptyServer() =
        runBlocking {
            val bodies =
                listOf(
                    """{"MediaContainer":{}}""",
                    """{"MediaContainer":{"size":3}}""",
                    """{"MediaContainer":{"Directory":{"key":"1","type":"movie"}}}""",
                    """{"MediaContainer":{"Directory":"x","size":0}}""",
                )
            for (body in bodies) {
                plex.reply = { json(body) }

                val gone = client.existingLibraryIds(token, setOf(id("1")))

                assertTrue((gone as ServerResult.Failure).error is MediaServerError.ServerError, body)
            }
        }

    @Test
    fun anExpiredTokenIsSessionExpired() =
        runBlocking {
            plex.reply = { status(401) }

            assertTrue((client.libraries(token) as ServerResult.Failure).error is MediaServerError.SessionExpired)
            val gone = client.existingLibraryIds(token, setOf(id("1")))
            assertTrue((gone as ServerResult.Failure).error is MediaServerError.SessionExpired)
        }

    @Test
    fun aBadSectionIsDroppedAndAHostileTitleFallsBack() =
        runBlocking {
            val body =
                """{"MediaContainer":{"Directory":[
                {"type":"movie","title":"no key"},
                {"key":"5","title":"no type"},
                {"key":{"x":1},"type":"movie","title":"object key"},
                7,
                {"key":"6","type":"movie","title":"a\u0007b"},
                {"key":"7","type":"show","title":"${"t".repeat(300)}"},
                {"key":"8","type":"show"},
                {"key":"9","type":"movie","title":"Films"}]}}"""
            plex.reply = { json(body) }

            val libraries = ok(client.libraries(token))

            assertEquals(
                listOf("Library 6", "Library 7", "Library 8", "Films"),
                libraries.map { it.name },
            )
        }

    @Test
    fun aSectionWithAKeyExistsEvenWithoutATypeOrPastTheLibraryCap() =
        runBlocking {
            val many = (1..400).joinToString(",") { """{"key":"$it","type":"movie","title":"m$it"}""" }
            val untyped = """{"key":"900","title":"no type"},{"key":"901","type":7}"""
            plex.reply = { json("""{"MediaContainer":{"Directory":[$many,$untyped]}}""") }

            assertEquals(256, ok(client.libraries(token)).size)
            val candidates = setOf(id("300"), id("400"), id("900"), id("901"), id("902"))
            val existing = ok(client.existingLibraryIds(token, candidates))
            assertEquals(setOf(id("300"), id("400"), id("900"), id("901")), existing)
        }

    @Test
    fun aRepeatedSectionKeyIsOneLibrary() =
        runBlocking {
            val twice = """{"key":"1","type":"movie","title":"A"},{"key":"1","type":"show","title":"B"}"""
            plex.reply = { json("""{"MediaContainer":{"Directory":[$twice]}}""") }

            assertEquals(listOf("A"), ok(client.libraries(token)).map { it.name })
        }
}
