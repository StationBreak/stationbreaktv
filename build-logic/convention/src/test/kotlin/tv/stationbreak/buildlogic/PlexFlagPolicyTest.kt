// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals

class PlexFlagPolicyTest {
    @Test
    fun aDebugOrBenchmarkBuildFollowsTheProperty() {
        for (type in listOf("debug", "benchmark")) {
            assertEquals(true, PlexFlagPolicy.enabled(type, true), type)
            assertEquals(false, PlexFlagPolicy.enabled(type, false), type)
        }
    }

    @Test
    fun noOtherBuildTypeIsEverOn() {
        val others =
            listOf(
                "release",
                "nonMinifiedRelease",
                "benchmarkRelease",
                "nonMinifiedBenchmark",
                "benchmarkBenchmark",
                "matrix",
                "somethingNew",
            )
        for (type in others + listOf(null, "")) {
            assertEquals(false, PlexFlagPolicy.enabled(type, true), "$type")
            assertEquals(false, PlexFlagPolicy.enabled(type, false), "$type")
        }
    }
}
