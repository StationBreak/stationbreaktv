// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.StreamKind

/**
 * Chooses one of an item's versions (issues #496, #578, #1824); each of [candidates] is resolved on its own, so the
 * choice sees the route the client would really take.
 *
 * First the [VersionPreference.cap]: versions over it are dropped, one of unknown size staying; where every version is
 * over it, the smallest ones stay. Among those, only a picture the device's decoder can hold is ranked:
 * - [VersionMode.FASTEST]: the biggest that direct-plays (else a direct-play one that does not fit). With no direct
 *   play, a direct stream before a transcode, then the biggest.
 * - [VersionMode.HIGHEST]: the biggest by any route; of equal pictures the cheapest route. A transcode the server says
 *   it cannot make is left out.
 * - [VersionMode.LOWEST]: the smallest that direct-plays, else the smallest by any route. A size of unknown is not the
 *   lowest, it just does not rank.
 *
 * Where no picture fits the decoder, every mode takes a direct-play version before a conversion. A tie goes to the
 * first in the server's order, as does a list with nothing to rank. The URL and the report both
 * carry the chosen version's id, because they are built from the one [ResolvedPlayback.media].
 */
internal fun chooseVersion(
    candidates: List<ResolvedPlayback>,
    limits: DeviceCapabilities,
    preference: VersionPreference,
): ResolvedPlayback? {
    val pool = candidates.within(preference.cap)
    val direct = pool.filter { it.route == Route.DIRECT_PLAY }
    val fittingDirect = direct.filter { it.media.fits(limits) }
    val fitting = pool.filter { it.media.fits(limits) && it.canPlay() }
    // maxWithOrNull, maxByOrNull and minByOrNull keep the first of equals, so a tie is the server's order.
    val ranked =
        when (preference.mode) {
            VersionMode.FASTEST -> {
                fittingDirect.maxByOrNull { it.media.pixels() }
                    ?: direct.firstOrNull()
                    ?: fitting.maxWithOrNull(CHEAPEST_THEN_BIGGEST)
            }

            VersionMode.HIGHEST -> {
                fitting.maxWithOrNull(BIGGEST_THEN_CHEAPEST)
            }

            VersionMode.LOWEST -> {
                // As Fastest: a direct-play version that does not fit still beats a conversion.
                fittingDirect.smallest()
                    ?: fittingDirect.firstOrNull()
                    ?: direct.firstOrNull()
                    ?: fitting.smallest()
            }
        }
    return ranked ?: direct.firstOrNull() ?: pool.firstOrNull()
}

// Route's order is cheapest first.
private val CHEAPEST_THEN_BIGGEST = compareBy<ResolvedPlayback> { -it.route.ordinal }.thenBy { it.media.pixels() }
private val BIGGEST_THEN_CHEAPEST = compareBy<ResolvedPlayback> { it.media.pixels() }.thenBy { -it.route.ordinal }

private fun List<ResolvedPlayback>.within(cap: ResolutionCap): List<ResolvedPlayback> =
    filter { it.media.isWithin(cap) }.ifEmpty {
        val smallest = minOfOrNull { it.media.pixels() }
        filter { it.media.pixels() == smallest }
    }

private fun List<ResolvedPlayback>.smallest(): ResolvedPlayback? {
    val known = filter { it.media.pixels() > 0 }
    return known.minByOrNull { it.media.pixels() }
}

private fun ResolvedPlayback.canPlay(): Boolean = route != Route.TRANSCODE || media.supportsTranscoding

private fun MediaSource.isWithin(cap: ResolutionCap): Boolean {
    val video = video()
    return (video?.width ?: 0) <= cap.maxWidth && (video?.height ?: 0) <= cap.maxHeight
}

private fun MediaSource.video(): MediaStreamInfo? = streams.firstOrNull { it.kind == StreamKind.VIDEO }

private fun MediaSource.pixels(): Long {
    val video = video() ?: return 0L
    return (video.width ?: 0).toLong() * (video.height ?: 0)
}

/** True unless the video is bigger than its codec's decoder allows; an unreported size is let be. */
private fun MediaSource.fits(limits: DeviceCapabilities): Boolean {
    val video = video()
    val support = limits.videoCodecs.firstOrNull { it.codec == Codecs.normalize(video?.codec) }
    return video == null || support == null ||
        ((video.width ?: 0) <= support.maxWidth && (video.height ?: 0) <= support.maxHeight)
}
