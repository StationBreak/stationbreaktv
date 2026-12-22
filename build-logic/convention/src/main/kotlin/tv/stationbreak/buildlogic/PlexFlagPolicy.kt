// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * Whether `BuildConfig.PLEX_ENABLED` (the Plex adapter, #1492) is baked on: only when the `stationbreak.plex` property is
 * true and the build type is exactly `debug` or `benchmark` (the CI benchmark APK, for testing on a device). Every other
 * build type (release, the Baseline Profile types, matrix, one not known yet) is off whatever the property says, so no
 * artifact that ships carries the unfinished adapter (#1504).
 */
object PlexFlagPolicy {
    fun enabled(
        buildType: String?,
        property: Boolean,
    ): Boolean = property && (buildType == "debug" || buildType == "benchmark")
}
