// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.ui.ScreenFit
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.feature.guide.GUIDE_VIEWPORT_SPAN
import tv.stationbreak.feature.guide.GUIDE_VISIBLE_ROWS
import tv.stationbreak.feature.guide.SLOT_MS

/** The guide lays its panel and grid out around the hole live TV gives it; it does not work out where that is. */
class GuideGeometryTest {
    private val screen = DpSize(960.dp, 540.dp)

    @Test
    fun thePanelFillsTheBandBesideTheCornerPicture() {
        val geometry = GuideGeometry(screen, ScreenLayout.pictureRect(screen))
        // Safe area 48 dp in; the tube 343 x 208 dp at the corner (920 dp right); 22 dp between panel and tube.
        assertEquals(920f - 343f - 48f - 22f, geometry.panelWidth.value, EPS)
        assertEquals(208f, geometry.topHeight.value, EPS)
    }

    @Test
    fun thePanelEndsExactly22DpBeforeTheTube() {
        // The panel's content runs to its right edge, so this is the clear space between the text and the tube. The
        // tube is where ScreenLayout puts it, not moved to make room: only the panel is narrower.
        listOf(
            DpSize(960.dp, 540.dp) to ScreenFit.Safe,
            DpSize(960.dp, 540.dp) to ScreenFit.Edge,
            DpSize(1280.dp, 720.dp) to ScreenFit.Safe,
            DpSize(600.dp, 360.dp) to ScreenFit.Safe,
        ).forEach { (size, fit) ->
            val hole = ScreenLayout.pictureRect(size)
            val geometry = GuideGeometry(size, hole, fit)
            val panelRight = geometry.safe.left + geometry.panelWidth
            assertEquals("$size $fit", 22f, (geometry.tube.left - panelRight).value, EPS)
        }
    }

    @Test
    fun theViewportIsTheSafeWidthMinusTheWiderColumn() {
        val geometry = GuideGeometry(screen, ScreenLayout.pictureRect(screen))
        // Safe area 48 dp in from each side: 864 dp wide; the channel column (dial 58, gap 12, bay 88, gap 10)
        // takes 168 dp of it.
        assertEquals(864f - 168f, geometry.viewportWidth.value, EPS)
        assertEquals(168f, ChannelColumnWidth.value, EPS)
        assertEquals(GUIDE_VIEWPORT_SPAN.inWholeMilliseconds, geometry.spanMs)
    }

    @Test
    fun aBreakIsAFocusStopFromTheTimeThatDraws48DpWide() {
        val geometry = GuideGeometry(screen, ScreenLayout.pictureRect(screen))
        // 48 dp of 696 dp over 120 minutes is 496,551.7 ms, rounded up: the first length drawn 48 dp or wider.
        assertEquals(496_552L, geometry.narrowBreakBelowMs)
        assertTrue(geometry.widthOf(geometry.narrowBreakBelowMs) >= CompactBelow)
        assertTrue(geometry.widthOf(geometry.narrowBreakBelowMs - 1) < CompactBelow)
    }

    @Test
    fun theGridShowsTwoHoursAt5Point8DpAMinute() {
        val geometry = GuideGeometry(screen, ScreenLayout.pictureRect(screen))
        assertEquals(120L * 60_000L, geometry.spanMs)
        // 696 dp over 120 minutes; each half-hour tick (four of them) is 174 dp from the last.
        assertEquals(5.8f, geometry.widthOf(60_000L).value, EPS)
        assertEquals(174f, geometry.widthOf(SLOT_MS).value, EPS)
        assertEquals(geometry.viewportWidth.value, geometry.widthOf(geometry.spanMs).value, EPS)
    }

    @Test
    fun aTimeFarOutIsBoundedNotLaidOutAtItsFullWidth() {
        // The backstop (#429): widths stay inside what Compose can lay out, on a tiny screen and a TV alike.
        listOf(DpSize(320.dp, 640.dp), screen).forEach { size ->
            val geometry = GuideGeometry(size, ScreenLayout.pictureRect(size))
            listOf(1_700_000_000_000L, Long.MAX_VALUE, -1_700_000_000_000L, Long.MIN_VALUE).forEach { ms ->
                assertTrue("$size $ms", geometry.widthOf(ms).value in -60_000f..60_000f)
            }
        }
    }

    @Test
    fun aRealTvIsNotChangedByTheBounds() {
        val geometry = GuideGeometry(screen, ScreenLayout.pictureRect(screen))
        assertEquals(696f, geometry.viewportWidth.value, EPS)
        assertEquals(8_352f, geometry.widthOf(24L * 3_600_000L).value, EPS)
        assertEquals(-8_352f, geometry.widthOf(-24L * 3_600_000L).value, EPS)
        // Two days is unchanged; only past about seven days does the bound bite.
        assertEquals(16_704f, geometry.widthOf(48L * 3_600_000L).value, EPS)
        assertEquals(60_000f, geometry.widthOf(8L * 24 * 3_600_000L).value, EPS)
    }

    @Test
    fun aPictureNotInTheTopRightCornerIsMovedThereAndKeepsItsSize() {
        // Not refused (#442): the guide slot could gain padding. The tube keeps its size and is taken at the corner, so
        // the panel and the grid stay clear of a tube of that size.
        val corner = ScreenLayout.pictureRect(screen)
        val reference = GuideGeometry(screen, corner)
        val low = DpRect(corner.left - 34.dp, corner.top + 73.dp, corner.right - 34.dp, corner.bottom + 73.dp)
        val left = DpRect(60.dp, corner.top, 60.dp + (corner.right - corner.left), corner.bottom)
        listOf(low, left).forEach { hole ->
            val geometry = GuideGeometry(screen, hole)
            assertEquals(reference.panelWidth.value, geometry.panelWidth.value, EPS)
            assertEquals(reference.topHeight.value, geometry.topHeight.value, EPS)
        }
    }

    @Test
    fun aScreenTooNarrowForAPanelLeavesAPanelOfNoWidth() {
        val narrow = DpSize(380.dp, 216.dp)
        val geometry = GuideGeometry(narrow, ScreenLayout.pictureRect(narrow))
        assertEquals(0f, geometry.panelWidth.value, EPS)
    }

    @Test
    fun rowsShareTheirBandExactly() {
        assertEquals(RowsBandHeight, RowHeight * GUIDE_VISIBLE_ROWS)
    }

    @Test
    fun fiveRowsAtTheSpecs84PxPitchMakeTheBand() {
        assertEquals(5, GUIDE_VISIBLE_ROWS)
        assertEquals(5 * 42f, RowsBandHeight.value, EPS)
        // A cell is its row's part less the 4.5 dp inset above and below: 33 dp (66 px), the gap 9 dp (18 px).
        assertEquals(33f, RowHeight.value - 2 * CellInsetY.value, EPS)
    }

    @Test
    fun theDeckIsAFixed275DpFromJustBelowTheTubeToTheBottomOfTheFooter() {
        // SPEC 4.1 (1760 x 550 px deck): 242 dp (23 + 208 + an 11 dp gap) to 517 dp, the same in every fit.
        for (fit in ScreenFit.entries) {
            val geometry = geometryFor(fit)
            val deck = ClockHeight + RowsBandHeight + HintGap + HintHeight
            assertEquals("$fit", 275f, deck.value, EPS)
            assertEquals("$fit", 242f, (geometry.corner.bottom + TopGap).value, EPS)
            assertEquals("$fit", 517f, (geometry.corner.bottom + TopGap + deck).value, EPS)
        }
    }

    @Test
    fun theBleedIsHowFarTheScreenEdgeIsPastTheSafeArea() {
        // 5% of 960 dp at Safe, 1.5% at Edge: the surfaces run on by that much at each side.
        assertEquals(48f, geometryFor(ScreenFit.Safe).bleed.value, EPS)
        assertEquals(14.4f, geometryFor(ScreenFit.Edge).bleed.value, EPS)
    }

    @Test
    fun theTimeScaleDoesNotChangeWithTheBleed() {
        // The time columns are the safe width less the channel column: the bleed adds surface, not minutes.
        val geometry = geometryFor(ScreenFit.Edge)
        assertEquals(931.2f - 168f, geometry.viewportWidth.value, EPS)
        assertEquals(geometry.viewportWidth.value, geometry.widthOf(geometry.spanMs).value, EPS)
    }

    @Test
    fun theTubeStaysAtTheBleedCornerOfTheScreenInEveryFit() {
        // Live puts the picture at pictureRect of the screen, whatever the fit; the text's safe area is the fit's.
        for (fit in ScreenFit.entries) {
            val geometry = geometryFor(fit)
            assertEquals(ScreenLayout.safeArea(screen, fit), geometry.safe)
            assertEquals(23f, geometry.corner.top.value, EPS)
            assertEquals(920f, geometry.corner.right.value, EPS)
        }
    }

    private fun geometryFor(fit: ScreenFit): GuideGeometry {
        val hole = ScreenLayout.pictureRect(screen)
        return GuideGeometry(screen, hole, fit)
    }

    private companion object {
        const val EPS = 0.01f
    }
}
