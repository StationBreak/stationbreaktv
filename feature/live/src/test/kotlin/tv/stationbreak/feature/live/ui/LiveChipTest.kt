// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.LiveInfo

/** The chip over the info overlay (#991): what opens it, and what it is told of the program. */
class LiveChipTest {
    private val episodeId = CanonicalId.parse("1".padStart(32, '0'))
    private val seriesId = CanonicalId.parse("2".padStart(32, '0'))

    private fun banner(info: ProgramInfo?) = Banner(7, "Seven", BannerLabel.Now, "Title", info, 0L, 1L, null)

    private val episode =
        ProgramInfo(episodeId, ScheduleItemKind.Episode, "Episode One", "Series B", 1, 2, seriesId = seriesId)

    private val infoUp = OverlayUp(info = true)

    private fun select(
        up: OverlayUp,
        type: KeyEventType = KeyEventType.KeyDown,
        repeat: Int = 0,
        locked: Boolean = false,
    ) = opensChip(Key.DirectionCenter, type, repeat, up, locked)

    @Test
    fun selectOverTheInfoAloneOpensIt() {
        assertTrue(select(infoUp))
        assertTrue(opensChip(Key.Enter, KeyEventType.KeyDown, 0, infoUp, locked = false))
    }

    @Test
    fun noOtherKeyOrPartOfThePressOpensIt() {
        assertFalse(select(infoUp, repeat = 1))
        assertFalse(select(infoUp, type = KeyEventType.KeyUp))
        assertFalse(opensChip(Key.DirectionDown, KeyEventType.KeyDown, 0, infoUp, locked = false))
        assertFalse(opensChip(Key.Back, KeyEventType.KeyUp, 0, infoUp, locked = false))
    }

    @Test
    fun familyModeShutsItLikeTheGuidesTitleEntry() {
        assertFalse(select(infoUp, locked = true))
        assertFalse(opensChip(Key.Enter, KeyEventType.KeyDown, 0, infoUp, locked = true))
    }

    @Test
    fun theSheetKeepsItsProgramWhenTheOverlayIsGone() {
        val host = ChipHost()
        host.open(LiveInfo(banner(episode), null, loading = true))
        assertTrue(host.shown)
        // The overlay going away (a new program, a flip) is not an input of the host: nothing here can close it.
        host.open(null)
        assertFalse(host.shown)
    }

    @Test
    fun onlyAnExplicitShutClosesTheSheet() {
        val host = ChipHost()
        host.open(LiveInfo(banner(episode), null, loading = true))
        assertTrue(host.shown)
        host.shut()
        assertFalse(host.shown)
    }

    @Test
    fun selectBelongsToTheOtherOverlaysWhenOneIsUp() {
        assertFalse(select(OverlayUp.None))
        assertFalse(select(infoUp.copy(actions = true)))
        assertFalse(select(infoUp.copy(picker = true)))
        assertFalse(select(infoUp.copy(guide = true)))
    }

    @Test
    fun theSubjectIsTheProgramWithItsSeriesAndNames() {
        val subject = LiveInfo(banner(episode), null, loading = true).chipSubject()
        assertEquals(episodeId.value, subject?.itemId)
        assertEquals(seriesId.value, subject?.seriesId)
        assertEquals("Episode One", subject?.title)
        assertEquals("Series B", subject?.seriesName)
        assertFalse(subject?.factsKnown == true)
    }

    @Test
    fun theFactsComeWithTheDetailsOnceTheyHaveArrived() {
        val details =
            ItemDetails(ItemId("x"), null, 2001, listOf("Drama"), null, officialRating = "TV-MA")
        val subject = LiveInfo(banner(episode), details, loading = false).chipSubject()
        assertEquals("TV-MA", subject?.rating)
        assertEquals(listOf("Drama"), subject?.genres)
        assertTrue(subject?.factsKnown == true)
    }

    @Test
    fun aSlateWithNoProgramHasNoSubject() {
        assertNull(LiveInfo(banner(null), null, loading = false).chipSubject())
    }
}
