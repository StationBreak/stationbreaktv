// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals

class SpikeFlagPolicyTest {
    @Test
    fun aDebugBuildFollowsTheProperty() {
        assertEquals(true, SpikeFlagPolicy.enabled("debug", true))
        assertEquals(false, SpikeFlagPolicy.enabled("debug", false))
    }

    @Test
    fun noOtherBuildTypeIsEverOn() {
        val others =
            listOf(
                "release",
                "benchmark",
                "nonMinifiedRelease",
                "benchmarkRelease",
                "nonMinifiedBenchmark",
                "benchmarkBenchmark",
                "somethingNew",
            )
        for (type in others + listOf(null, "")) {
            assertEquals(false, SpikeFlagPolicy.enabled(type, true), "$type")
            assertEquals(false, SpikeFlagPolicy.enabled(type, false), "$type")
        }
    }
}
