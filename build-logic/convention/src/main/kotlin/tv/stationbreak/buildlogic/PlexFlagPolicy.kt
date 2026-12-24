// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * Whether `BuildConfig.PLEX_ENABLED` (Plex support, #1492) is baked on: when the `stationbreak.plex` property is true
 * (it is by default, so `-Pstationbreak.plex=false` is the off switch) and the build type is exactly `debug`,
 * `benchmark` or `release` (the variants that ship, amazon, github and play, are `release`). Every other build type
 * (matrix, the Baseline Profile types, one not known yet) is off whatever the property says.
 */
object PlexFlagPolicy {
    private val ENABLED_BUILD_TYPES = setOf("debug", "benchmark", "release")

    fun enabled(
        buildType: String?,
        property: Boolean,
    ): Boolean = property && buildType in ENABLED_BUILD_TYPES
}
