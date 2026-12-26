// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.DefaultVersion
import tv.stationbreak.core.ui.ScreenFit
import tv.stationbreak.core.ui.VersionCap

/** The Settings sheet's keys: Up and Down move, Left, Right and OK change a choice in place, Back closes. */
class GuideSettingsKeysTest {
    private val defaults = SettingsValues()

    private fun SettingsPanel.press(
        key: Key,
        values: SettingsValues = defaults,
        repeat: Int = 0,
    ): SettingsStep {
        val step = settingsStep(this, values, key, KeyEventType.KeyDown, repeat)
        return checkNotNull(step) { "$key was not kept" }
    }

    private fun SettingsPanel.release(key: Key): SettingsStep =
        checkNotNull(settingsStep(this, defaults, key, KeyEventType.KeyUp, 0)) { "$key was not kept" }

    private fun on(row: SettingsRow) = SettingsPanel(row)

    @Test
    fun theFourByThreeRowIsProAndStepsOffAndOn() {
        val row = on(SettingsRow.FourByThree)
        val pro = defaults.copy(pro = true)
        assertEquals(false, SettingsRow.FourByThree.isShown(defaults))
        assertEquals(true, SettingsRow.FourByThree.isShown(pro))
        assertEquals(true, row.press(Key.DirectionRight, pro).fourByThree)
        assertEquals(false, row.press(Key.DirectionLeft, pro.copy(fourByThree = true)).fourByThree)
        assertEquals(true, row.press(Key.DirectionCenter, pro).fourByThree)
    }

    @Test
    fun theCrtRowIsProAndStepsOffAndOn() {
        val row = on(SettingsRow.Crt)
        val pro = defaults.copy(pro = true)
        assertEquals(false, SettingsRow.Crt.isShown(defaults))
        assertEquals(true, SettingsRow.Crt.isShown(pro))
        assertEquals(true, row.press(Key.DirectionRight, pro).crt)
        assertEquals(false, row.press(Key.DirectionLeft, pro.copy(crt = true)).crt)
        assertEquals(true, row.press(Key.DirectionCenter, pro).crt)
        // Down from Screen fit lands on it with Pro (past 4:3), and goes nowhere without.
        assertEquals(SettingsStep(row), on(SettingsRow.FourByThree).press(Key.DirectionDown, pro))
        assertEquals(SettingsStep(on(SettingsRow.ScreenFit)), on(SettingsRow.ScreenFit).press(Key.DirectionDown))
    }

    @Test
    fun theFillerRowIsProAndStepsOffThenStationIdsVideosAndBoth() {
        val row = on(SettingsRow.Filler)
        val pro = defaults.copy(pro = true)
        assertEquals(false, SettingsRow.Filler.isShown(defaults))
        assertEquals(true, SettingsRow.Filler.isShown(pro))

        fun press(
            key: Key,
            from: FillerChoice,
        ) = row.press(key, pro.copy(filler = from)).filler

        val ids = FillerChoice.AfterEvery(1, FillerContent.StationIds)
        val videos = FillerChoice.AfterEvery(1, FillerContent.Videos)
        val both = FillerChoice.AfterEvery(1, FillerContent.Both)
        assertEquals(ids, press(Key.DirectionRight, FillerChoice.Off))
        assertEquals(videos, press(Key.DirectionRight, ids))
        assertEquals(both, press(Key.DirectionRight, videos))
        assertEquals(null, press(Key.DirectionRight, both))
        assertEquals(FillerChoice.Off, press(Key.DirectionLeft, ids))
        assertEquals(ids, press(Key.DirectionCenter, FillerChoice.Off))
        assertEquals(FillerChoice.Off, press(Key.DirectionCenter, both))
        // A choice made before the content could be picked keeps its count.
        assertEquals(
            FillerChoice.AfterEvery(3, FillerContent.StationIds),
            press(Key.DirectionLeft, FillerChoice.AfterEvery(3, FillerContent.Videos)),
        )
    }

    @Test
    fun theFillerLibraryRowIsProAndOnlyWhileFillerAirsVideos_andStepsThroughTheServersLibraries() {
        val row = on(SettingsRow.FillerLibrary)
        val movies = CanonicalId.parse("a".repeat(32))
        val shows = CanonicalId.parse("b".repeat(32))
        val libraries = listOf(PickerEntry(movies.value, "Movies"), PickerEntry(shows.value, "Shows"))
        val pro = defaults.copy(pro = true)
        val videos = pro.copy(filler = FillerChoice.AfterEvery(1, FillerContent.Videos))
        assertEquals(false, SettingsRow.FillerLibrary.isShown(defaults.copy(filler = videos.filler)))
        assertEquals(false, SettingsRow.FillerLibrary.isShown(pro))
        val ids = pro.copy(filler = FillerChoice.AfterEvery(1, FillerContent.StationIds))
        assertEquals(false, SettingsRow.FillerLibrary.isShown(ids))
        assertEquals(true, SettingsRow.FillerLibrary.isShown(videos))

        fun at(chosen: CanonicalId?) = videos.copy(fillerLibrary = FillerLibraries(chosen, libraries))
        assertEquals(LibraryPick(movies), row.press(Key.DirectionRight, at(null)).fillerLibrary)
        assertEquals(LibraryPick(shows), row.press(Key.DirectionRight, at(movies)).fillerLibrary)
        assertEquals(null, row.press(Key.DirectionRight, at(shows)).fillerLibrary)
        assertEquals(LibraryPick(null), row.press(Key.DirectionLeft, at(movies)).fillerLibrary)
        assertEquals(LibraryPick(null), row.press(Key.DirectionCenter, at(shows)).fillerLibrary)
        assertEquals(true, row.press(Key.DirectionRight, at(null)).panel?.scheduleDirty)
        assertEquals(null, row.press(Key.DirectionRight, videos).fillerLibrary)
    }

    @Test
    fun aChosenLibraryTheServerDoesNotListIsStillAValue_soAKeyNeverClearsItByAccident() {
        val row = on(SettingsRow.FillerLibrary)
        val gone = CanonicalId.parse("d".repeat(32))
        val movies = CanonicalId.parse("a".repeat(32))
        val videos = defaults.copy(pro = true, filler = FillerChoice.AfterEvery(1, FillerContent.Videos))
        val unreached = videos.copy(fillerLibrary = FillerLibraries(gone, emptyList()))
        val listed = videos.copy(fillerLibrary = FillerLibraries(gone, listOf(PickerEntry(movies.value, "Movies"))))

        assertEquals(null, row.press(Key.DirectionRight, unreached).fillerLibrary)
        assertEquals(LibraryPick(null), row.press(Key.DirectionLeft, unreached).fillerLibrary)
        assertEquals(LibraryPick(movies), row.press(Key.DirectionRight, listed).fillerLibrary)
    }

    @Test
    fun upAndDownWalkACategorysRows_andStopAtItsEnds() {
        // No endpoint in this build (the default): the crash reports row is not on the sheet, so no walk lands on it.
        for (group in SettingsGroup.HUB) {
            val shown = group.rows.filter { it.isShown(defaults) }
            var panel = on(shown.first())
            assertEquals(SettingsStep(panel), panel.press(Key.DirectionUp))
            val walked = mutableListOf(panel.row)
            repeat(shown.size) {
                panel = checkNotNull(panel.press(Key.DirectionDown).panel)
                walked += panel.row
            }
            assertEquals(shown + shown.last(), walked)
        }
        // Held: every repeat moves (and stops at the end).
        val last = on(SettingsRow.TuneTimings)
        assertEquals(SettingsStep(last), last.press(Key.DirectionDown, repeat = 3))
        // A release moves nothing.
        assertEquals(SettingsStep(on(SettingsRow.SyncNow)), on(SettingsRow.SyncNow).release(Key.DirectionUp))
    }

    @Test
    fun theHubWalksTheCategories_opensOne_andBackReturnsToIt() {
        var panel = SettingsPanel(hub = SettingsGroup.Picture)
        assertEquals(SettingsStep(panel), panel.press(Key.DirectionUp))
        for (group in SettingsGroup.HUB.drop(1)) {
            panel = checkNotNull(panel.press(Key.DirectionDown).panel)
            assertEquals(group, panel.hub)
        }
        assertEquals(SettingsStep(panel), panel.press(Key.DirectionDown))
        // Left and Right do nothing on the hub.
        assertEquals(SettingsStep(panel), panel.press(Key.DirectionRight))
        val library = SettingsPanel(hub = SettingsGroup.Library)
        val inside = checkNotNull(library.press(Key.DirectionCenter).panel)
        assertEquals(SettingsPanel(SettingsRow.Libraries), inside)
        // Back inside a category returns to the hub on it; Back on the hub closes the sheet.
        assertEquals(SettingsStep(library.copy(row = SettingsRow.Libraries)), inside.release(Key.Back))
        assertEquals(SettingsStep(null), library.release(Key.Back))
    }

    @Test
    fun okOnLineupChangesShowsItsScreen_theSheetHoldsEveryKeyUnderIt_andDoneReturnsToTheRow() {
        val row = on(SettingsRow.Changes)
        val shown = row.press(Key.DirectionCenter)
        assertEquals(SettingsStep(SettingsPanel(SettingsRow.Changes, changesShown = true)), shown)
        val open = checkNotNull(shown.panel)
        assertTrue(open.covered)
        for (key in listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionCenter, Key.Back)) {
            assertEquals(SettingsStep(open), open.press(key))
        }
        assertEquals(row, open.changesDone())
    }

    @Test
    fun lineupChangesIsShownWithOrWithoutPro_andFamilyModeShutsItForViewingToo() {
        assertTrue(SettingsRow.Changes.isShown(SettingsValues()))
        assertTrue(SettingsRow.Changes.isShown(SettingsValues(pro = true)))
        val locked = defaults.copy(kidsOn = true)
        assertTrue(SettingsRow.Changes.isInert(locked))
        assertEquals(SettingsStep(on(SettingsRow.Changes)), on(SettingsRow.Changes).press(Key.DirectionCenter, locked))
    }

    @Test
    fun okOnTheProRowShowsTheProScreen_andBackFromItReturnsToTheSheetOnTheRow() {
        val pro = on(SettingsRow.Pro)
        val shown = pro.press(Key.DirectionCenter, defaults.copy(storeAvailable = true))
        assertEquals(SettingsStep(SettingsPanel(SettingsRow.Pro, proShown = true)), shown)
        assertTrue(checkNotNull(shown.panel).covered)
        // While it shows, the sheet keeps every key and does nothing: the screen has them.
        val kept = checkNotNull(shown.panel)
        assertEquals(SettingsStep(kept), kept.press(Key.DirectionDown))
        assertEquals(SettingsStep(kept), kept.press(Key.Back))
        assertEquals(SettingsPanel(SettingsRow.Pro), kept.proDone())
    }

    @Test
    fun okOnTheProRowDoesNothingWhileKidsModeIsOn() {
        val locked = defaults.copy(kidsOn = true, kidsPinSet = true, storeAvailable = true)
        assertEquals(SettingsStep(on(SettingsRow.Pro)), on(SettingsRow.Pro).press(Key.DirectionCenter, locked))
    }

    @Test
    fun crashReportsRowIsWalkedToOnlyInABuildWithAnEndpoint() {
        val guide = on(SettingsRow.UserGuide)
        assertEquals(SettingsStep(guide), guide.press(Key.DirectionUp))
        val offered = defaults.copy(crashReportsAvailable = true)
        assertEquals(SettingsStep(on(SettingsRow.CrashReports)), guide.press(Key.DirectionUp, offered))
        assertEquals(SettingsStep(guide), on(SettingsRow.CrashReports).press(Key.DirectionDown, offered))
    }

    @Test
    fun okOnTheUserGuideRowShowsItsScreen_andBackAndOkBothReturnToTheRow() {
        val row = on(SettingsRow.UserGuide)
        val shown = row.press(Key.DirectionCenter)
        assertEquals(SettingsStep(SettingsPanel(SettingsRow.UserGuide, guideShown = true)), shown)
        val screen = checkNotNull(shown.panel)
        // It has no slot of its own and no focus: the sheet's own keys are its keys.
        assertEquals(false, screen.covered)
        assertEquals(SettingsStep(row), screen.release(Key.Back))
        assertEquals(SettingsStep(row), screen.press(Key.DirectionCenter))
        // Every other D-pad key is kept and changes nothing; Back acts on its release; media keys are not its.
        for (key in listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)) {
            assertEquals(SettingsStep(screen), screen.press(key))
        }
        assertEquals(SettingsStep(screen), screen.press(Key.Back))
        assertNull(settingsStep(screen, defaults, Key.MediaPlayPause, KeyEventType.KeyDown, 0))
        // Back from the row then returns to the hub.
        assertEquals(SettingsStep(row.copy(hub = SettingsGroup.Help)), row.release(Key.Back))
    }

    @Test
    fun okOnChannelChangeTimesShowsItsScreen_theSheetHoldsEveryKeyUnderIt_andDoneReturnsToTheRow() {
        val row = on(SettingsRow.TuneTimings)
        val shown = row.press(Key.DirectionCenter)
        assertEquals(SettingsStep(SettingsPanel(SettingsRow.TuneTimings, tuneTimingsShown = true)), shown)
        val open = checkNotNull(shown.panel)
        assertTrue(open.covered)
        for (key in listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionCenter, Key.Back)) {
            assertEquals(SettingsStep(open), open.press(key))
        }
        assertEquals(row, open.tuneTimingsDone())
    }

    @Test
    fun okOnChannelChangeTimesStillOpensItWhileFamilyModeIsOn() {
        val locked = defaults.copy(kidsOn = true, kidsPinSet = true)
        val shown = on(SettingsRow.TuneTimings).press(Key.DirectionCenter, locked)
        assertEquals(SettingsStep(SettingsPanel(SettingsRow.TuneTimings, tuneTimingsShown = true)), shown)
    }

    @Test
    fun okOnTheUserGuideRowDoesNothingWhileFamilyModeIsOn() {
        val locked = defaults.copy(kidsOn = true, kidsPinSet = true)
        val row = on(SettingsRow.UserGuide)
        assertEquals(SettingsStep(row), row.press(Key.DirectionCenter, locked))
    }

    @Test
    fun crashReportsAreOffUntilTheViewerTurnsThemOn_andOnlyThenChosen() {
        val row = on(SettingsRow.CrashReports)
        val offered = defaults.copy(crashReportsAvailable = true)
        assertEquals(false, offered.crashReports)
        assertEquals(
            SettingsStep(row, crashReports = true, crashReportsFrom = "settingsRight"),
            row.press(Key.DirectionRight, offered),
        )
        // Already off: Left chooses nothing again.
        assertEquals(SettingsStep(row), row.press(Key.DirectionLeft, offered))
        val on = offered.copy(crashReports = true)
        assertEquals(
            SettingsStep(row, crashReports = false, crashReportsFrom = "settingsOk"),
            row.press(Key.DirectionCenter, on),
        )
    }

    @Test
    fun leftAndRightStepAChoice_inPlace_andStopAtTheEnds() {
        val appearance = on(SettingsRow.Appearance)
        assertEquals(SettingsStep(appearance, theme = GuideTheme.Light), appearance.press(Key.DirectionRight))
        // Already Dark: Left leaves it, and chooses nothing again.
        assertEquals(SettingsStep(appearance), appearance.press(Key.DirectionLeft))
        val light = defaults.copy(theme = GuideTheme.Light)
        assertEquals(SettingsStep(appearance, theme = GuideTheme.Dark), appearance.press(Key.DirectionLeft, light))
        assertEquals(SettingsStep(appearance), appearance.press(Key.DirectionRight, light))

        val fit = on(SettingsRow.ScreenFit)
        assertEquals(SettingsStep(fit, fit = ScreenFit.Edge), fit.press(Key.DirectionRight))
        assertEquals(
            SettingsStep(fit, fit = ScreenFit.Safe),
            fit.press(Key.DirectionLeft, defaults.copy(fit = ScreenFit.Edge)),
        )

        val change = on(SettingsRow.ChannelChange)
        assertEquals(
            SettingsStep(change, channelChange = ChannelChangeStyle.Snow, channelChangeFrom = "settingsRight"),
            change.press(Key.DirectionRight),
        )
        assertEquals(
            SettingsStep(change, channelChange = ChannelChangeStyle.Stan, channelChangeFrom = "settingsLeft"),
            change.press(Key.DirectionLeft, defaults.copy(channelChange = ChannelChangeStyle.Snow)),
        )

        // Even out volume starts On: Left turns it off, Right leaves it.
        val levelling = on(SettingsRow.VolumeLevelling)
        assertEquals(
            SettingsStep(levelling, levelling = false, levellingFrom = "settingsLeft"),
            levelling.press(Key.DirectionLeft),
        )
        assertEquals(SettingsStep(levelling), levelling.press(Key.DirectionRight))

        // The submenu's priority starts at Fastest: Right steps on, and the ends stay put.
        val version = on(SettingsRow.VersionMode)
        assertEquals(
            SettingsStep(version, defaultVersion = DefaultVersion.Highest, defaultVersionFrom = "settingsRight"),
            version.press(Key.DirectionRight),
        )
        assertEquals(SettingsStep(version), version.press(Key.DirectionLeft))
        val lowest = defaults.copy(defaultVersion = DefaultVersion.Lowest)
        assertEquals(SettingsStep(version), version.press(Key.DirectionRight, lowest))
        val limit = on(SettingsRow.VersionLimit)
        assertEquals(
            SettingsStep(limit, versionCap = VersionCap.UpTo1080p, versionCapFrom = "settingsRight"),
            limit.press(Key.DirectionRight),
        )
    }

    @Test
    fun theDefaultVersionRowOpensItsSubmenu_andBackLeavesItBeforeTheSheet() {
        val row = on(SettingsRow.DefaultVersion)
        val inside = row.press(Key.DirectionCenter)
        assertEquals(SettingsStep(on(SettingsRow.VersionMode)), inside)
        // Up and Down stay among the submenu's two rows.
        val mode = on(SettingsRow.VersionMode)
        val limit = on(SettingsRow.VersionLimit)
        assertEquals(SettingsStep(mode), mode.press(Key.DirectionUp))
        assertEquals(SettingsStep(limit), mode.press(Key.DirectionDown))
        assertEquals(SettingsStep(limit), limit.press(Key.DirectionDown))
        assertEquals(SettingsStep(row), limit.release(Key.Back))
        // And Playback's rows never walk into it.
        assertEquals(SettingsStep(row), row.press(Key.DirectionDown))
    }

    @Test
    fun okOnAChoiceMovesItOnAndRoundAgain_neverClosingTheSheet() {
        val appearance = on(SettingsRow.Appearance)
        assertEquals(SettingsStep(appearance, theme = GuideTheme.Light), appearance.press(Key.DirectionCenter))
        assertEquals(
            SettingsStep(appearance, theme = GuideTheme.Dark),
            appearance.press(Key.Enter, defaults.copy(theme = GuideTheme.Light)),
        )
        val fit = on(SettingsRow.ScreenFit)
        assertEquals(SettingsStep(fit, fit = ScreenFit.Edge), fit.press(Key.DirectionCenter))
        val change = on(SettingsRow.ChannelChange)
        assertEquals(
            SettingsStep(change, channelChange = ChannelChangeStyle.Snow, channelChangeFrom = "settingsOk"),
            change.press(Key.DirectionCenter),
        )
        val levelling = on(SettingsRow.VolumeLevelling)
        assertEquals(
            SettingsStep(levelling, levelling = false, levellingFrom = "settingsOk"),
            levelling.press(Key.NumPadEnter),
        )
        val version = on(SettingsRow.VersionMode)
        assertEquals(
            SettingsStep(version, defaultVersion = DefaultVersion.Highest, defaultVersionFrom = "settingsOk"),
            version.press(Key.DirectionCenter),
        )
        assertEquals(
            SettingsStep(version, defaultVersion = DefaultVersion.Fastest, defaultVersionFrom = "settingsOk"),
            version.press(Key.DirectionCenter, defaults.copy(defaultVersion = DefaultVersion.Lowest)),
        )
        for (row in SettingsRow.entries.filter { it.kind == RowKind.Choice }) {
            assertNotNull("OK on $row closed the sheet", on(row).press(Key.DirectionCenter).panel)
        }
        // Once per press: the auto-repeat and the release change nothing.
        assertEquals(SettingsStep(appearance), appearance.press(Key.DirectionCenter, repeat = 1))
        assertEquals(SettingsStep(appearance), appearance.release(Key.DirectionCenter))
    }

    @Test
    fun leftAndRightOnALinkOrAnActionDoNothing() {
        for (row in listOf(SettingsRow.Libraries, SettingsRow.SyncNow, SettingsRow.SignOut)) {
            assertEquals(SettingsStep(on(row)), on(row).press(Key.DirectionLeft))
            assertEquals(SettingsStep(on(row)), on(row).press(Key.DirectionRight))
        }
    }

    @Test
    fun okOnLibrariesShowsItsScreen_andTheSheetHoldsEveryKeyUnderIt() {
        val libraries = on(SettingsRow.Libraries)
        val showing = libraries.press(Key.DirectionCenter).panel
        assertEquals(SettingsPanel(SettingsRow.Libraries, librariesShown = true), showing)
        for (key in listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionCenter, Key.Back)) {
            assertEquals(SettingsStep(showing), showing!!.press(key))
            assertEquals(SettingsStep(showing), showing.release(key))
        }
        val back = showing!!.librariesDone()
        assertEquals(libraries, back)
        assertEquals(SettingsStep(libraries.copy(hub = SettingsGroup.Library)), back.release(Key.Back))
    }

    @Test
    fun okOnSignOutAsksFirst_andTheSheetHoldsEveryKeyUnderTheQuestion() {
        val signOut = on(SettingsRow.SignOut)
        val asking = signOut.press(Key.DirectionCenter).panel
        assertEquals(SettingsPanel(SettingsRow.SignOut, signOutShown = true), asking)
        for (key in listOf(Key.DirectionUp, Key.DirectionLeft, Key.DirectionCenter, Key.Back)) {
            assertEquals(SettingsStep(asking), asking!!.press(key))
            assertEquals(SettingsStep(asking), asking.release(key))
        }
        assertEquals(signOut, asking!!.signOutDone())
        // The auto-repeat of the OK that opened the sheet's row asks nothing.
        assertEquals(SettingsStep(signOut), signOut.press(Key.DirectionCenter, repeat = 2))
    }

    @Test
    fun backLeavesACategoryAtItsRelease_fromAnyRow() {
        for (row in SettingsRow.entries.filter { !it.inVersions }) {
            assertEquals(SettingsStep(on(row)), on(row).press(Key.Back))
            val category = SettingsGroup.HUB.first { row in it.rows }
            assertEquals(SettingsStep(SettingsPanel(row, hub = category)), on(row).release(Key.Back))
        }
    }

    @Test
    fun theMediaKeysAreNotTheSheets() {
        assertNull(settingsStep(SettingsPanel(), defaults, Key.MediaPlayPause, KeyEventType.KeyDown, 0))
        assertNull(settingsStep(SettingsPanel(), defaults, Key.Menu, KeyEventType.KeyDown, 0))
    }
}
