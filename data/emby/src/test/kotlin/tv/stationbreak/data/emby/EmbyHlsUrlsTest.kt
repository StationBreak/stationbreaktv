// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import okhttp3.HttpUrl.Companion.toHttpUrl
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** URLs made from ids under Emby's `emby` root, in the shapes embydemo (Emby 4.11) answered to a header token. */
class EmbyHlsUrlsTest {
    private val address = ServerAddress(Scheme.Https, "emby.example", 8920)
    private val urls = EmbyHlsUrls(address, ItemId("147"), PlaySessionId("P1"))
    private val caps = DeviceCapabilities(setOf("mp4"), emptyList(), setOf("aac"), emptySet(), 2)
    private val source =
        MediaSource(MediaSourceId("mediasource_147"), null, "mp4", null, true, true, defaultAudioIndex = 1)

    @Test
    fun theOriginalFileIsTheStaticStreamOfTheSource() {
        val url = urls.original(source.id).toHttpUrl()
        assertEquals(listOf("emby", "Videos", "147", "stream"), url.pathSegments)
        assertEquals("true", url.queryParameter("static"))
        assertEquals("mediasource_147", url.queryParameter("mediaSourceId"))
        assertEquals("P1", url.queryParameter("playSessionId"))
    }

    @Test
    fun theHlsMasterCarriesTheLimitsTheTrackAndNoCredential() {
        val url = urls.hls(source, audioIndex = null, burnIn = 3, limits = caps, forceTranscode = true).toHttpUrl()
        assertEquals(listOf("emby", "Videos", "147", "master.m3u8"), url.pathSegments)
        assertEquals("mediasource_147", url.queryParameter("MediaSourceId"))
        assertEquals("1", url.queryParameter("AudioStreamIndex"))
        assertEquals("3", url.queryParameter("SubtitleStreamIndex"))
        assertEquals("Encode", url.queryParameter("SubtitleMethod"))
        assertEquals("false", url.queryParameter("AllowVideoStreamCopy"))
        assertNull(url.queryParameter("api_key"))
        assertTrue(url.username.isEmpty() && url.password.isEmpty())
    }

    @Test
    fun aSeparateTextSubtitleIsAWebVttUrlAndAnythingElseIsNone() {
        fun sub(
            codec: String,
            delivery: SubtitleDelivery,
        ) = MediaStreamInfo(4, StreamKind.SUBTITLE, codec, "en", null, null, null, true, false, false, delivery)
        val url = urls.subtitle(source.id, sub("subrip", SubtitleDelivery.SEPARATE))!!.toHttpUrl()
        assertEquals(
            listOf("emby", "Videos", "147", "mediasource_147", "Subtitles", "4", "0", "Stream.vtt"),
            url.pathSegments,
        )
        assertNull(urls.subtitle(source.id, sub("subrip", SubtitleDelivery.BURNED_IN)))
        assertNull(urls.subtitle(MediaSourceId(".."), sub("subrip", SubtitleDelivery.SEPARATE)))
    }
}
