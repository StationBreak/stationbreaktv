// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * Whether `BuildConfig.PLEX_ENABLED` (the Plex adapter, #1492) is baked on: only when the `stationbreak.plex` property is
 * true and the build type is exactly `debug`. Every other build type (release, benchmark, the Baseline Profile types, one
 * not known yet) is off whatever the property says, so no shipped artifact carries the unfinished adapter (#1504).
 */
object PlexFlagPolicy {
    fun enabled(
        buildType: String?,
        property: Boolean,
    ): Boolean = property && buildType == "debug"
}
