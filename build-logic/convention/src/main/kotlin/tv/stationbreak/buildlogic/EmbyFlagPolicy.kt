// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * Whether `BuildConfig.EMBY_ENABLED` (Emby support, #43) is baked on: when the `stationbreak.emby` property is true
 * (it is by default, so `-Pstationbreak.emby=false` is the off switch) and the build type is exactly `debug`,
 * `benchmark` or `release` (the two variants that ship, amazon and github, are `release`). Every other build type (matrix,
 * the Baseline Profile types, one not known yet) is off whatever the property says: only the three that have `:data:emby`
 * on their classpath can register it.
 */
object EmbyFlagPolicy {
    private val ENABLED_BUILD_TYPES = setOf("debug", "benchmark", "release")

    fun enabled(
        buildType: String?,
        property: Boolean,
    ): Boolean = property && buildType in ENABLED_BUILD_TYPES
}
