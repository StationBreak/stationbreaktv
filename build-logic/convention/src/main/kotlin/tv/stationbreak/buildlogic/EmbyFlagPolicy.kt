// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * Whether `BuildConfig.EMBY_ENABLED` (the Emby spike, #43) is baked on: only when the `stationbreak.emby` property is
 * true and the build type is exactly `debug` or `benchmark` (the two builds that are never published: sideloaded for
 * device tests). Every other build type (release, matrix, the Baseline Profile types, one not known yet) is off whatever the
 * property says, so no shipped artifact carries the unfinished adapter.
 */
object EmbyFlagPolicy {
    private val ENABLED_BUILD_TYPES = setOf("debug", "benchmark")

    fun enabled(
        buildType: String?,
        property: Boolean,
    ): Boolean = property && buildType in ENABLED_BUILD_TYPES
}
