// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

/**
 * Which version of an item that has several (#578, #1824) plays by default: a [mode] to rank by, under a [cap] on the
 * picture's size ([chooseVersion]). A version the viewer names ([TrackChoice.source]) is not ranked at all.
 */
data class VersionPreference(
    val mode: VersionMode = VersionMode.FASTEST,
    val cap: ResolutionCap = ResolutionCap.NONE,
)

enum class VersionMode {
    /** The biggest picture that plays without the server converting it, so a channel change is quick. */
    FASTEST,

    /** The biggest picture, converted by the server where this device needs it to be. */
    HIGHEST,

    /** The smallest picture of a known size, for a slow network or a small device (#578). */
    LOWEST,
}

private const val WIDTH_1080P = 2048
private const val HEIGHT_1080P = 1088
private const val WIDTH_720P = 1280
private const val HEIGHT_720P = 720

/** The biggest version to pick. It chooses among versions; it does not scale what the server converts. */
enum class ResolutionCap(
    internal val maxWidth: Int,
    internal val maxHeight: Int,
) {
    NONE(Int.MAX_VALUE, Int.MAX_VALUE),

    /** The width and height leave room for a 2K (2048 wide) or 1088-line encode of a 1080p picture. */
    UP_TO_1080P(WIDTH_1080P, HEIGHT_1080P),
    UP_TO_720P(WIDTH_720P, HEIGHT_720P),
}
