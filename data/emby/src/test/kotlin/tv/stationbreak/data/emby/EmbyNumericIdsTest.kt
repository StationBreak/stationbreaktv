// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okhttp3.HttpUrl.Companion.toHttpUrl
import okio.Buffer
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A real Emby numbers its libraries and items (`"Id":"147"`), and the lineup keeps only canonical IDs: an adapter that
 * handed the numbers on gave a library with zero channels. The shapes follow what embydemo answered; the values are
 * invented.
 */
class EmbyNumericIdsTest {
    private val emby = FakeEmby()

    @AfterTest
    fun tearDown() = emby.close()

    private val session by lazy { testSession(emby.address, token = fake("token")) }
    private val ticks = 54_000_000_000L

    @Test
    fun everyIdTheAdapterReturnsIsCanonicalAndAsksTheServerWithTheNumber() {
        emby.on("GET", "/emby/Users/user1/Views") {
            emby.json("""{"Items":[{"Id":"3","Name":"Films","CollectionType":"movies"}],"TotalRecordCount":1}""")
        }
        emby.on("GET", "/emby/Users/user1/Items") {
            emby.json(
                """
                {"Items":[
                  {"Id":"147","Name":"Lighthouse","Type":"Movie","RunTimeTicks":$ticks,"ParentId":"3",
                   "DateCreated":"2024-05-01T10:00:00.0000000Z"},
                  {"Id":"152","Name":"Pilot","Type":"Episode","RunTimeTicks":$ticks,"ParentId":"150",
                   "SeriesId":"148","SeasonId":"150","DateCreated":"2024-05-01T10:00:00.0000000Z"}
                ],"TotalRecordCount":2,"StartIndex":0}
                """.trimIndent(),
            )
        }
        val adapter = testAdapter()
        val library = runBlocking { adapter.libraries(session) }.getOrNull()!!.single()
        assertNotNull(CanonicalId.parseCanonicalOrNull(library.id.value))
        // An install from before #1559 saved the number: the listing names it, so the saved choice can follow (#1561).
        assertEquals(setOf(ItemId("3")), library.previousIds)

        val page = runBlocking { adapter.items(session, library, 0, 50) }.getOrNull()!!
        val ids = page.items.flatMap { listOfNotNull(it.id, it.parentId, it.seriesId, it.seasonId) } + library.id
        assertTrue(ids.isNotEmpty())
        for (id in ids) assertNotNull(CanonicalId.parseCanonicalOrNull(id.value), "$id is canonical")
        assertTrue(page.items.all { (it.runtime?.inWholeMinutes ?: 0) == 90L })
        // The server was asked with its own number for the library, not the canonical form.
        assertEquals(
            "3",
            emby
                .requests("/emby/Users/user1/Items")
                .single()
                .url
                .queryParameter("ParentId"),
        )
    }

    @Test
    fun aRequestForAnItemUsesTheServersNumber() {
        emby.on("POST", "/emby/Users/user1/PlayedItems/147") { emby.json("{\"Played\":true,\"PlayCount\":1}") }
        val done = runBlocking { testAdapter().markPlayed(session, NumericIds.fromWire("147")) }.getOrNull()
        assertEquals(Unit, done)
        assertEquals(1, emby.requests("/emby/Users/user1/PlayedItems/147").size)
    }

    @Test
    fun theLogoAndTheStreamUrlsUseTheServersNumber() {
        emby.on("GET", "/emby/Items/147/Images/Logo") { image(byteArrayOf(1)) }
        val logo = ItemLogo(NumericIds.fromWire("147"), "t")
        val bytes = runBlocking { testAdapter().logo(session, logo, 100) }.getOrNull()
        assertEquals(listOf<Byte>(1), bytes!!.toList())

        val urls = EmbyHlsUrls(ServerAddress(Scheme.Https, "emby.example", 8920), NumericIds.fromWire("147"), null)
        val source = MediaSourceId("mediasource_147")
        assertEquals(listOf("emby", "Videos", "147", "stream"), urls.original(source).toHttpUrl().pathSegments)
    }

    private fun image(bytes: ByteArray) =
        MockResponse
            .Builder()
            .addHeader("Content-Type", "image/png")
            .body(Buffer().write(bytes))
            .build()
}
