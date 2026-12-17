// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals

class EmbyFlagPolicyTest {
    @Test
    fun aDebugOrBenchmarkBuildFollowsTheProperty() {
        for (type in listOf("debug", "benchmark")) {
            assertEquals(true, EmbyFlagPolicy.enabled(type, true), type)
            assertEquals(false, EmbyFlagPolicy.enabled(type, false), type)
        }
    }

    @Test
    fun noOtherBuildTypeIsEverOn() {
        val others =
            listOf(
                "release",
                "matrix",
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
