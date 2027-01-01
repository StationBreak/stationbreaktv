// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverFitTest {
    @Test
    fun theGuideTubesOpeningIsCoveredByTheLargerRatio() {
        // 319 x 185.5 dp opening, 960 x 540 dp card: 319/960 = 0.3323 and 185.5/540 = 0.3435, so 0.3435 covers both.
        assertEquals(0.3435f, coverScale(319f, 185.5f, 960f, 540f), 0.0001f)
    }

    @Test
    fun aBoxOfTheCardsOwnShapeIsScaledByExactlyItsRatio() {
        assertEquals(0.5f, coverScale(480f, 270f, 960f, 540f), 0f)
    }

    @Test
    fun aCardLargerThanItsBoxIsScaledDownAndOneSmallerIsScaledUp() {
        assertEquals(2f, coverScale(1920f, 1080f, 960f, 540f), 0f)
        assertEquals(0.25f, coverScale(240f, 100f, 960f, 540f), 0.0001f)
    }
}
