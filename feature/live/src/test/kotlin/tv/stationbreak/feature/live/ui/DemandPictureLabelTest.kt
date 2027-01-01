// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.itemOf
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.PictureLead
import tv.stationbreak.feature.live.demand.OnDemandState

/** The caption under the guide's tube while an On Demand item plays (#1920, SPEC Q22). */
class DemandPictureLabelTest {
    private val now = 10_000_000L
    private val playing = OnDemandState.Playing(itemOf(1), CH7, false, 600_000, now, 3_600_000, null)

    @Test
    fun theCaptionNamesTheItemAndWhenItEnds() {
        val about = DemandAbout("Odds", 1999, ChannelTag(7, "Seven", "key"))
        val label = DemandScreen(playing, about = about).pictureLabel(now)
        // Started at now - 10 min, runs an hour: ends 50 min from now.
        assertEquals(PictureLabel(7, "Seven", "key", PictureLead.OnDemand, "Odds", now + 3_000_000), label)
    }

    @Test
    fun anItemFromNoChannelHasNoNumber() {
        val label = DemandScreen(playing, about = DemandAbout("Odds", null, null)).pictureLabel(now)
        assertEquals(0, label?.number)
    }

    @Test
    fun noCaptionUnlessItPlays() {
        assertNull(DemandScreen(OnDemandState.Off).pictureLabel(now))
        assertNull(DemandScreen(OnDemandState.Starting(itemOf(1))).pictureLabel(now))
    }
}
