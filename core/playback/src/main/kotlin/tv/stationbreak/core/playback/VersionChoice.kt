// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.StreamKind

/**
 * Chooses one of an item's versions (issues #496, #578); each of [candidates] is resolved on its own, so the choice
 * sees the route the client would really take. In order: a version this device can direct-play whose picture fits its
 * decoder, ranked by [preference] on the size of the picture, else a direct-play version that does not fit, else
 * Jellyfin's order (the first). The preference only ranks what is playable, so it never picks a version the device
 * cannot play over one it can. A tie, and a version with no known size, go to the first in Jellyfin's order: for
 * [VersionPreference.PreferLowest] a size of unknown is not the lowest, it just does not rank. The URL and the report
 * both carry the chosen version's id, because they are built from the one [ResolvedPlayback.media].
 */
internal fun chooseVersion(
    candidates: List<ResolvedPlayback>,
    limits: DeviceCapabilities,
    preference: VersionPreference,
): ResolvedPlayback? {
    val direct = candidates.filter { it.route == Route.DIRECT_PLAY }
    val fitting = direct.filter { it.media.fits(limits) }
    // maxByOrNull and minByOrNull keep the first of equal pictures, so a tie is Jellyfin's order.
    val ranked =
        when (preference) {
            VersionPreference.PreferHighest -> {
                fitting.maxByOrNull { it.media.pixels() }
            }

            VersionPreference.PreferLowest -> {
                fitting.filter { it.media.pixels() > 0 }.minByOrNull { it.media.pixels() } ?: fitting.firstOrNull()
            }
        }
    return ranked ?: direct.firstOrNull() ?: candidates.firstOrNull()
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
