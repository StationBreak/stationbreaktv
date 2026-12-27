// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.CanonicalId

/** The Filler between shows screens (#1884): a radio list of modes, then of libraries, each moved by the D-pad. */
class FillerMenuTest {
    private val movies = CanonicalId.parse("a".repeat(32))
    private val shows = CanonicalId.parse("b".repeat(32))
    private val listed = listOf(PickerEntry(movies.value, "Movies"), PickerEntry(shows.value, "Shows"))
    private val ids = FillerChoice.AfterEvery(1, FillerContent.StationIds)
    private val videos = FillerChoice.AfterEvery(1, FillerContent.Videos)
    private val pro = SettingsValues(pro = true)
    private val videosOn = pro.copy(filler = videos, fillerLibrary = FillerLibraries(null, listed))

    private fun SettingsPanel.press(
        key: Key,
        values: SettingsValues,
    ): SettingsStep = checkNotNull(settingsStep(this, values, key, KeyEventType.KeyDown, 0)) { "$key was not kept" }

    private fun panelOn(screen: FillerScreen) = SettingsPanel(SettingsRow.Filler, filler = screen)

    @Test
    fun okOnTheRowOpensTheModesOnTheModeNowChosen() {
        val row = SettingsPanel(SettingsRow.Filler)

        assertEquals(FillerScreen.Modes(0), row.press(Key.DirectionCenter, pro).panel?.filler)
        assertEquals(FillerScreen.Modes(1), row.press(Key.DirectionCenter, pro.copy(filler = ids)).panel?.filler)
        assertEquals(FillerScreen.Modes(2), row.press(Key.DirectionCenter, videosOn).panel?.filler)
    }

    @Test
    fun upAndDownMoveThroughTheModesAndStopAtTheEnds() {
        val top = panelOn(FillerScreen.Modes(0))
        assertEquals(FillerScreen.Modes(0), top.press(Key.DirectionUp, pro).panel?.filler)
        assertEquals(FillerScreen.Modes(1), top.press(Key.DirectionDown, pro).panel?.filler)

        // With no videos on the air there are four rows; with videos, the library row makes five.
        val last = panelOn(FillerScreen.Modes(3))
        assertEquals(FillerScreen.Modes(3), last.press(Key.DirectionDown, pro).panel?.filler)
        assertEquals(FillerScreen.Modes(4), last.press(Key.DirectionDown, videosOn).panel?.filler)
        val library = panelOn(FillerScreen.Modes(4))
        assertEquals(FillerScreen.Modes(4), library.press(Key.DirectionDown, videosOn).panel?.filler)
    }

    @Test
    fun okChoosesTheModeAndStaysOnTheScreen_markingTheVisitForARefresh() {
        val step = panelOn(FillerScreen.Modes(1)).press(Key.DirectionCenter, pro)

        assertEquals(ids, step.filler)
        assertEquals(FillerScreen.Modes(1), step.panel?.filler)
        assertTrue(step.panel?.scheduleDirty == true)
    }

    @Test
    fun okOnTheModeAlreadyChosenChangesNothing() {
        val step = panelOn(FillerScreen.Modes(1)).press(Key.DirectionCenter, pro.copy(filler = ids))

        assertNull(step.filler)
        assertFalse(step.panel?.scheduleDirty == true)
    }

    @Test
    fun aChoiceMadeBeforeTheContentCouldBePickedKeepsItsCount() {
        val three = FillerChoice.AfterEvery(3, FillerContent.Videos)
        val step = panelOn(FillerScreen.Modes(1)).press(Key.DirectionCenter, pro.copy(filler = three))

        assertEquals(FillerChoice.AfterEvery(3, FillerContent.StationIds), step.filler)
    }

    @Test
    fun leftAndRightDoNothingOnTheModes() {
        val on = panelOn(FillerScreen.Modes(2))

        assertEquals(SettingsStep(on), on.press(Key.DirectionLeft, videosOn))
        assertEquals(SettingsStep(on), on.press(Key.DirectionRight, videosOn))
    }

    @Test
    fun backLeavesTheModesForThePlaybackRow() {
        val step = panelOn(FillerScreen.Modes(2)).run { settingsStep(this, videosOn, Key.Back, KeyEventType.KeyUp, 0) }

        assertEquals(SettingsPanel(SettingsRow.Filler), step?.panel)
    }

    @Test
    fun okOnTheLibraryRowOpensTheListOnTheLibraryChosen() {
        val entry = panelOn(FillerScreen.Modes(4))

        assertEquals(FillerScreen.Libraries(0), entry.press(Key.DirectionCenter, videosOn).panel?.filler)
        val chosen = videosOn.copy(fillerLibrary = FillerLibraries(shows, listed))
        assertEquals(FillerScreen.Libraries(2), entry.press(Key.DirectionCenter, chosen).panel?.filler)
    }

    @Test
    fun okOnALibraryChoosesItAndGoesBackToTheLibraryRow() {
        val step = panelOn(FillerScreen.Libraries(2)).press(Key.DirectionCenter, videosOn)

        assertEquals(LibraryPick(shows), step.fillerLibrary)
        assertEquals(FillerScreen.Modes(4), step.panel?.filler)
        assertTrue(step.panel?.scheduleDirty == true)
    }

    @Test
    fun noLibraryIsTheFirstRowAndChoosableToo() {
        val chosen = videosOn.copy(fillerLibrary = FillerLibraries(movies, listed))
        val step = panelOn(FillerScreen.Libraries(0)).press(Key.DirectionCenter, chosen)

        assertEquals(LibraryPick(null), step.fillerLibrary)
    }

    @Test
    fun okOnTheLibraryAlreadyChosenOnlyGoesBack() {
        val chosen = videosOn.copy(fillerLibrary = FillerLibraries(movies, listed))
        val step = panelOn(FillerScreen.Libraries(1)).press(Key.DirectionCenter, chosen)

        assertNull(step.fillerLibrary)
        assertEquals(FillerScreen.Modes(4), step.panel?.filler)
        assertFalse(step.panel?.scheduleDirty == true)
    }

    @Test
    fun backFromTheLibrariesChangesNothingAndLandsOnTheLibraryRow() {
        val open = panelOn(FillerScreen.Libraries(2))
        val step = settingsStep(open, videosOn, Key.Back, KeyEventType.KeyUp, 0)

        assertEquals(FillerScreen.Modes(4), step?.panel?.filler)
        assertNull(step?.fillerLibrary)
    }

    @Test
    fun upAndDownMoveThroughTheLibrariesAndStopAtTheEnds() {
        val top = panelOn(FillerScreen.Libraries(0))
        assertEquals(FillerScreen.Libraries(0), top.press(Key.DirectionUp, videosOn).panel?.filler)
        assertEquals(FillerScreen.Libraries(1), top.press(Key.DirectionDown, videosOn).panel?.filler)
        val last = panelOn(FillerScreen.Libraries(2))
        assertEquals(FillerScreen.Libraries(2), last.press(Key.DirectionDown, videosOn).panel?.filler)
    }

    @Test
    fun aListThatShrankUnderTheDpadCannotBeChosenFromPastItsEnd() {
        val step = panelOn(FillerScreen.Libraries(5)).press(Key.DirectionCenter, videosOn)

        assertNull(step.fillerLibrary)
        assertEquals(FillerScreen.Modes(4), step.panel?.filler)
    }

    @Test
    fun theFillerScreensOwnTheKeys() {
        assertTrue(panelOn(FillerScreen.Modes(0)).ownsKeys)
        assertFalse(SettingsPanel(SettingsRow.Filler).ownsKeys)
        assertNull(settingsStep(panelOn(FillerScreen.Modes(0)), pro, Key.MediaPlay, KeyEventType.KeyDown, 0))
    }
}
