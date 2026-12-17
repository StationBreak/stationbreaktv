// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.bench

import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.StreamKind
import kotlin.random.Random
import kotlin.time.Duration.Companion.hours

/** One sampled item: its [id], runtime in milliseconds and the first media [source] the server described. */
class PickCandidate(
    val id: String,
    val runtimeMs: Long,
    val source: MediaSource,
) {
    // The ID names the user's library: it is printed only as a PICK line, never in a message.
    override fun toString(): String = "PickCandidate(***)"
}

/** What goes into the matrix's real list: [audio] is null for the server's default track, [subtitle] is -1 for none. */
data class PickedItem(
    val id: String,
    val runtimeMs: Long,
    val audio: Int?,
    val subtitle: Int,
) {
    override fun toString(): String = "PickedItem(***)"
}

/** The matrix's real-item spread (#1455): one slot per kind of file worth a row, and the file each is filled with. */
object ItemPicker {
    private const val LONG_FILM_HOURS = 2
    private const val HEIGHT_1080_MIN = 1000
    private const val HEIGHT_4K_MIN = 2000
    private val OLD_VIDEO = setOf("mpeg4", "msmpeg4v3", "mpeg2video", "vc1", "wmv3")
    private val HEVC_1080 = HEIGHT_1080_MIN until HEIGHT_4K_MIN
    private val OLD_CONTAINERS = setOf("avi", "asf", "mpeg", "mpegts")

    private class Slot(
        val name: String,
        val audio: (MediaSource) -> Int? = { null },
        val subtitle: (MediaSource) -> Int = { PlaybackRequest.SUBTITLES_OFF },
        val matches: (PickCandidate) -> Boolean,
    )

    private fun MediaSource.video(): String? = streams.firstOrNull { it.kind == StreamKind.VIDEO }?.codec.norm()

    private fun MediaSource.height(): Int = streams.firstOrNull { it.kind == StreamKind.VIDEO }?.height ?: 0

    private fun MediaSource.audios(): List<MediaStreamInfo> = streams.filter { it.kind == StreamKind.AUDIO }

    // The audio the server plays by default, else the first track.
    private fun MediaSource.defaultAudio(): MediaStreamInfo? =
        audios().let { all -> all.firstOrNull { it.index == defaultAudioIndex } ?: all.firstOrNull() }

    private fun MediaSource.firstAudio(want: (String?) -> Boolean) = audios().firstOrNull { want(it.codec.norm()) }

    private fun MediaSource.subtitleTracks(): List<MediaStreamInfo> = streams.filter { it.kind == StreamKind.SUBTITLE }

    private fun String?.norm(): String? = Codecs.normalize(this)

    private val SLOTS: List<Slot> =
        listOf(
            // HEVC with TrueHD: the audio-override row (#355). The TrueHD track is chosen, not the default.
            Slot(
                "hevc-truehd",
                audio = { it.firstAudio { c -> c == "truehd" }?.index },
                matches = { it.source.video() == "hevc" && it.source.firstAudio { c -> c == "truehd" } != null },
            ),
            Slot("h264-aac-stereo") {
                it.source.video() == "h264" &&
                    it.source.defaultAudio()?.let { a -> a.codec.norm() == "aac" && (a.channels ?: 0) <= 2 } == true
            },
            Slot("h264-ac3") {
                it.source.video() == "h264" && it.source
                    .defaultAudio()
                    ?.codec
                    .norm() in setOf("ac3", "eac3")
            },
            Slot("dts", matches = { c ->
                c.source
                    .defaultAudio()
                    ?.codec
                    .norm()
                    ?.startsWith("dts") == true
            }),
            Slot("hevc-1080p") { it.source.video() == "hevc" && it.source.height() in HEVC_1080 },
            Slot("hevc-4k") { it.source.video() == "hevc" && it.source.height() >= HEIGHT_4K_MIN },
            Slot(
                "text-subtitle",
                subtitle = { s -> s.subtitleTracks().first { Codecs.isTextSubtitle(it.codec) }.index },
                matches = { c -> c.source.subtitleTracks().any { Codecs.isTextSubtitle(it.codec) } },
            ),
            Slot(
                "image-subtitle",
                subtitle = { s -> s.subtitleTracks().first { !Codecs.isTextSubtitle(it.codec) }.index },
                matches = { c -> c.source.subtitleTracks().any { !Codecs.isTextSubtitle(it.codec) } },
            ),
            Slot("old-container") {
                it.source.container.norm() in OLD_CONTAINERS || it.source.video() in OLD_VIDEO
            },
            Slot("long-film") { it.runtimeMs >= LONG_FILM_HOURS.hours.inWholeMilliseconds },
        )

    /** The slot names, in the order they are filled. */
    val slotNames: List<String> get() = SLOTS.map { it.name }

    /**
     * Fills each slot in turn with a [seed]-random candidate that fits it and has not been used, and says which slots
     * no candidate fitted. The same seed over the same candidates gives the same picks.
     */
    fun pick(
        candidates: List<PickCandidate>,
        seed: Long,
    ): Pair<List<PickedItem>, List<String>> {
        val random = Random(seed)
        val used = HashSet<String>()
        val picked = mutableListOf<PickedItem>()
        val missing = mutableListOf<String>()
        // A fixed order first, so the same seed repeats whatever order the server listed them in.
        val ordered = candidates.sortedBy { it.id }
        for (slot in SLOTS) {
            val fits = ordered.filter { it.id !in used && slot.matches(it) }
            val chosen = fits.randomOrNull(random)
            if (chosen == null) {
                missing += slot.name
                continue
            }
            used += chosen.id
            picked += PickedItem(chosen.id, chosen.runtimeMs, slot.audio(chosen.source), slot.subtitle(chosen.source))
        }
        return picked to missing
    }
}
