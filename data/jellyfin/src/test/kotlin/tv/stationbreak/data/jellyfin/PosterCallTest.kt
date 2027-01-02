// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okio.Buffer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.ItemId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** `poster`: the first of an item's Primary, Thumb and Backdrop images the server has. */
class PosterCallTest {
    private val jellyfin = FakeJellyfin()
    private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3)

    @AfterTest
    fun tearDown() = jellyfin.close()

    private fun image() =
        MockResponse
            .Builder()
            .code(200)
            .addHeader("Content-Type", "image/png")
            .body(Buffer().write(png))
            .build()

    private fun fetch() = runBlocking { testAdapter().poster(testSession(jellyfin.address), ItemId("movie1"), 270) }

    @Test
    fun thePrimaryImageIsAskedForAtTheHeightGiven() {
        jellyfin.on("GET", "/Items/movie1/Images/Primary") { image() }

        assertContentEquals(png, fetch().getOrNull())
        val request = jellyfin.requests("/Items/movie1/Images/Primary").single()
        assertEquals("270", request.url.queryParameter("maxHeight"))
    }

    @Test
    fun anItemWithNoPrimaryImageFallsBackToItsThumbThenItsBackdrop() {
        jellyfin.on("GET", "/Items/movie1/Images/Backdrop") { image() }

        assertContentEquals(png, fetch().getOrNull())
        assertEquals(1, jellyfin.requests("/Items/movie1/Images/Primary").size)
        assertEquals(1, jellyfin.requests("/Items/movie1/Images/Thumb").size)
    }

    @Test
    fun anItemWithNoImageAtAllIsNotFound() {
        assertIs<MediaServerError.NotFound>(fetch().errorOrNull())
    }
}
