// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.engine.lineup.Band
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FamilyTierBandTest {
    @Test
    fun theThreeYoungBandsAreTheThreeTiers() {
        assertEquals(FamilyTier.Tots, FamilyTier.ofBand(Band.Kids))
        assertEquals(FamilyTier.Kids, FamilyTier.ofBand(Band.Family))
        assertEquals(FamilyTier.Teens, FamilyTier.ofBand(Band.Teen))
    }

    @Test
    fun everyOtherBandIsNoTierAndDoesNotThrow() {
        val young = setOf(Band.Kids, Band.Family, Band.Teen)
        for (band in Band.entries - young) assertNull(FamilyTier.ofBand(band), "$band")
    }
}
