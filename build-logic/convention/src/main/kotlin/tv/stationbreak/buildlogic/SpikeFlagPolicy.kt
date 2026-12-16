// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * Whether a spike adapter's `BuildConfig` flag (`EMBY_ENABLED`, #43; `PLEX_ENABLED`, #1492) is baked on: only when its
 * `stationbreak.<adapter>` property is true and the build type is exactly `debug`. Every other build type (release,
 * benchmark, the Baseline Profile types, one not known yet) is off whatever the property says, so no shipped artifact carries the unfinished adapter.
 */
object SpikeFlagPolicy {
    fun enabled(
        buildType: String?,
        property: Boolean,
    ): Boolean = property && buildType == "debug"
}
