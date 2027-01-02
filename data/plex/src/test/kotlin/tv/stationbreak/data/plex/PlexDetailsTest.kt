// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okio.Buffer
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.MediaSummary
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

// The shape of developer.plex.tv's Metadata for one item; every name here is a documented one and the values are
// invented. Nothing was recorded from a real server (#1505 recorded none for details).
private const val FULL =
    """{"MediaContainer":{"size":1,"Metadata":[{"ratingKey":"7","type":"movie","title":"T","summary":"<b>Plot</b> line",
"year":1999,"duration":6000000,"contentRating":"PG-13","rating":7.5,"audienceRating":8.2,
"Genre":[{"tag":"Drama"},{"tag":"Crime"}],
"Image":[{"alt":"x","type":"background","url":"/library/metadata/7/art/1"},
{"alt":"x","type":"clearLogo","url":"/library/metadata/7/clearLogo/1690000000"}],
"Media":[{"width":1920,"height":1080,"audioChannels":6,"Part":[{"Stream":[
{"streamType":1},{"streamType":2,"channels":6},{"streamType":3,"language":"en"}]}]}]}]}}"""

class PlexDetailsTest {
    private val plex = FakePlexTv { json(FULL) }
    private val raw = fake("server")
    private val token = AccessToken(raw)
    private val details = PlexDetails(plex.transport())
    private val item = NumericIds.fromWire("7")

    @AfterTest
    fun close() = plex.close()

    private fun <T> ok(result: ServerResult<T>): T = (result as ServerResult.Success).value

    private fun detailsOf(body: String): tv.stationbreak.core.model.ItemDetails {
        plex.reply = { json(body) }
        return ok(runBlocking { details.itemDetails(token, item) })
    }

    private fun metadata(fields: String) = """{"MediaContainer":{"Metadata":[{"ratingKey":"7"$fields}]}}"""

    @Test
    fun theDetailsAreMappedAndTheTokenGoesInTheHeaderOnly() =
        runBlocking {
            val d = ok(details.itemDetails(token, item))

            assertEquals("Plot line", d.overview)
            assertEquals(1999, d.year)
            assertEquals(listOf("Drama", "Crime"), d.genres)
            assertEquals(100.minutes, d.runtime)
            assertEquals("PG-13", d.officialRating)
            assertEquals(75, d.criticRating)
            assertEquals(8.2, d.communityRating)
            assertEquals(ItemLogo(item, "1690000000"), d.logo)
            assertEquals(MediaSummary(1920, 1080, 6, true), d.media)
            val sent = plex.log.single()
            assertEquals("/library/metadata/7", sent.url.encodedPath)
            assertEquals(raw, sent.headers["X-Plex-Token"])
            assertTrue(raw !in sent.url.toString())
        }

    @Test
    fun anOddValueDropsItsOwnDetailAndNotTheAnswer() {
        val d =
            detailsOf(
                metadata(
                    ""","year":"x","duration":-5,"rating":99,"audienceRating":"high","summary":5,"Genre":"no",
"Media":[{"width":-1,"audioChannels":"six"}]""",
                ),
            )

        assertNull(d.year)
        assertNull(d.runtime)
        assertNull(d.criticRating)
        assertNull(d.communityRating)
        assertNull(d.overview)
        assertEquals(emptyList(), d.genres)
        assertEquals(MediaSummary(null, null, null, false), d.media)
    }

    @Test
    fun aLogoUrlThatIsNotTheItemsOwnClearLogoPathIsNoLogo() {
        fun logoOf(url: String) = detailsOf(metadata(""","Image":[{"type":"clearLogo","url":"$url"}]""")).logo

        assertNull(logoOf("/library/metadata/8/clearLogo/1"))
        assertNull(logoOf("/library/metadata/7/clearLogo/1/../../x"))
        assertNull(logoOf("https://evil.example/library/metadata/7/clearLogo/1"))
        assertNull(logoOf("/library/metadata/7/clearLogo/abc"))
        assertNull(logoOf("/library/metadata/7/thumb/1"))
    }

    @Test
    fun noMetadataIsNotFoundAndANotContainerAnswerIsAServerError() =
        runBlocking {
            plex.reply = { json("""{"MediaContainer":{"size":0}}""") }
            assertEquals(ServerResult.Failure(MediaServerError.NotFound()), details.itemDetails(token, item))

            plex.reply = { json("[]") }
            assertEquals(ServerResult.Failure(MediaServerError.ServerError()), details.itemDetails(token, item))
        }

    @Test
    fun theLogoIsFetchedFromTheNamedPathAsAnImageWithTheTokenInTheHeader() =
        runBlocking {
            val png = byteArrayOf(1, 2, 3)
            plex.reply = {
                MockResponse
                    .Builder()
                    .code(200)
                    .addHeader("Content-Type", "image/png")
                    .body(Buffer().write(png))
                    .build()
            }

            val bytes = ok(details.logo(token, ItemLogo(item, "1690000000")))

            assertContentEquals(png, bytes)
            val sent = plex.log.single()
            assertEquals("/library/metadata/7/clearLogo/1690000000", sent.url.encodedPath)
            assertEquals(raw, sent.headers["X-Plex-Token"])
            assertEquals("image/*", sent.headers["Accept"])
        }

    @Test
    fun aPosterIsTheItemsThumbAndFallsBackToItsArt() =
        runBlocking {
            val png = byteArrayOf(1, 2, 3)
            var calls = 0
            plex.reply = {
                if (++calls == 2) {
                    MockResponse
                        .Builder()
                        .code(200)
                        .addHeader("Content-Type", "image/png")
                        .body(Buffer().write(png))
                        .build()
                } else {
                    MockResponse.Builder().code(404).build()
                }
            }

            val bytes = ok(details.poster(token, item))

            assertContentEquals(png, bytes)
            assertEquals(
                listOf("/library/metadata/7/thumb", "/library/metadata/7/art"),
                plex.log.map { it.url.encodedPath },
            )
            assertEquals(raw, plex.log.first().headers["X-Plex-Token"])
        }

    @Test
    fun aLogoThatIsNotAnImageOrIsOverTheCapIsAServerError() =
        runBlocking {
            plex.reply = { json("{}") }
            val notImage = details.logo(token, ItemLogo(item, "1"))
            assertTrue((notImage as ServerResult.Failure).error is MediaServerError.ServerError)

            plex.reply = {
                MockResponse
                    .Builder()
                    .code(200)
                    .addHeader("Content-Type", "image/png")
                    .body(Buffer().write(ByteArray(MediaServer.MAX_LOGO_BYTES + 1)))
                    .build()
            }
            val tooBig = details.logo(token, ItemLogo(item, "1"))
            assertTrue((tooBig as ServerResult.Failure).error is MediaServerError.ServerError)
        }

    @Test
    fun aTagThatIsNotDigitsSendsNothing() =
        runBlocking {
            val result = details.logo(token, ItemLogo(item, "../x"))

            assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), result)
            assertTrue(plex.log.isEmpty())
        }
}
