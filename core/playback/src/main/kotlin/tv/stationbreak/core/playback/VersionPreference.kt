// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

/**
 * Which version of an item that has several (issue #578) plays by default, among those this device can direct-play and
 * decode ([chooseVersion]). It ranks only; it never makes a version playable that is not, and a version the viewer
 * names ([TrackChoice.source]) is not ranked at all.
 */
enum class VersionPreference {
    /** The biggest picture that fits: what the app did before there was a choice (#496). */
    PreferHighest,

    /** The smallest picture of a known size, for a slow network or a small device (#578). */
    PreferLowest,
}
