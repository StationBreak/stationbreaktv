// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals

class EmbyFlagPolicyTest {
    @Test
    fun aDebugBuildFollowsTheProperty() {
        assertEquals(true, EmbyFlagPolicy.enabled("debug", true))
        assertEquals(false, EmbyFlagPolicy.enabled("debug", false))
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
            assertEquals(false, EmbyFlagPolicy.enabled(type, true), "$type")
            assertEquals(false, EmbyFlagPolicy.enabled(type, false), "$type")
        }
    }
}
