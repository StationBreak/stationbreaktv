// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber", "LongParameterList") // Sample files: every number is one stream fact.

package tv.stationbreak.app.bench

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery
import kotlin.time.Duration.Companion.minutes

class ItemPickerTest {
    private fun stream(
        index: Int,
        kind: StreamKind,
        codec: String,
        channels: Int? = null,
        height: Int? = null,
    ) = MediaStreamInfo(
        index = index,
        kind = kind,
        codec = codec,
        language = "eng",
        channels = channels,
        width = null,
        height = height,
        isExternal = false,
        isDefault = false,
        isForced = false,
        delivery = if (kind == StreamKind.SUBTITLE) SubtitleDelivery.IN_STREAM else null,
    )

    private fun candidate(
        id: String,
        container: String = "mkv",
        video: String = "h264",
        height: Int = 1080,
        audio: List<Pair<String, Int>> = listOf("aac" to 2),
        subtitles: List<String> = emptyList(),
        minutes: Int = 100,
    ): PickCandidate {
        val streams =
            buildList {
                add(stream(0, StreamKind.VIDEO, video, height = height))
                audio.forEachIndexed { i, (codec, ch) -> add(stream(1 + i, StreamKind.AUDIO, codec, channels = ch)) }
                subtitles.forEachIndexed { i, codec -> add(stream(10 + i, StreamKind.SUBTITLE, codec)) }
            }
        val source =
            MediaSource(
                id = MediaSourceId("s$id"),
                name = null,
                container = container,
                runtime = minutes.minutes,
                supportsDirectPlay = true,
                supportsDirectStream = true,
                streams = streams,
                defaultAudioIndex = 1,
            )
        return PickCandidate(id, minutes.minutes.inWholeMilliseconds, source)
    }

    private val library =
        listOf(
            candidate("truehd", video = "hevc", audio = listOf("ac3" to 6, "truehd" to 8)),
            candidate("aac"),
            candidate("ac3", audio = listOf("ac3" to 6)),
            candidate("dts", audio = listOf("dts" to 6)),
            candidate("hevc1080", video = "hevc"),
            candidate("hevc4k", video = "hevc", height = 2160),
            candidate("text", subtitles = listOf("pgssub", "subrip")),
            candidate("image", subtitles = listOf("pgssub")),
            candidate("avi", container = "avi", video = "mpeg4", audio = listOf("mp3" to 2)),
            candidate("long", minutes = 150, audio = listOf("opus" to 2)),
        )

    @Test
    fun fillsEverySlotOnceAndChoosesTheTrueHdTrackNotTheDefault() {
        val (picked, missing) = ItemPicker.pick(library, seed = 1)
        assertTrue(missing.isEmpty())
        assertEquals(ItemPicker.slotNames.size, picked.size)
        assertEquals(picked.size, picked.map { it.id }.toSet().size)
        val truehd = picked.first { it.id == "truehd" }
        assertEquals(2, truehd.audio)
        assertEquals(-1, truehd.subtitle)
    }

    @Test
    fun aSubtitleSlotNamesTheRightTrack() {
        val (picked, _) = ItemPicker.pick(library, seed = 1)
        // "text" has a picture track (10) and a text track (11): the text slot takes the text one.
        assertEquals(11, picked.first { it.id == "text" }.subtitle)
        assertEquals(10, picked.first { it.id == "image" }.subtitle)
        assertNull(picked.first { it.id == "aac" }.audio)
    }

    @Test
    fun aSlotNothingFitsIsReportedAndSkipped() {
        val (picked, missing) = ItemPicker.pick(library.filter { it.id != "truehd" && it.id != "dts" }, seed = 1)
        assertEquals(listOf("hevc-truehd", "dts"), missing)
        assertTrue(picked.none { it.id == "truehd" || it.id == "dts" })
    }

    @Test
    fun theSameSeedRepeatsWhateverOrderTheServerListedThemIn() {
        val many = library + (1..30).map { candidate("x$it", video = "hevc", audio = listOf("truehd" to 8)) }
        val a = ItemPicker.pick(many, seed = 7)
        val b = ItemPicker.pick(many.reversed(), seed = 7)
        assertEquals(a, b)
        assertTrue(ItemPicker.pick(many, seed = 8) != a || many.size < 2)
    }

    @Test
    fun noCandidatesPicksNothing() {
        val (picked, missing) = ItemPicker.pick(emptyList(), seed = 1)
        assertTrue(picked.isEmpty())
        assertEquals(ItemPicker.slotNames, missing)
    }
}
