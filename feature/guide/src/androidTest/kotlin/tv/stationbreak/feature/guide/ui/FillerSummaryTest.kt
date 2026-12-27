// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.CanonicalId

/** The Playback row's summary resolves its string resources for every mode, with and without a library (#1895). */
@RunWith(AndroidJUnit4::class)
class FillerSummaryTest {
    @get:Rule val rule = createComposeRule()

    private val library = CanonicalId.parse("1".padStart(32, '0'))

    private fun summary(
        content: FillerContent,
        libraries: FillerLibraries,
    ): String {
        var text = ""
        val values = SettingsValues(filler = FillerChoice.AfterEvery(1, content), fillerLibrary = libraries)
        rule.setContent { text = fillerSummary(values) }
        rule.waitForIdle()
        return text
    }

    private val named = FillerLibraries(library, listOf(PickerEntry(library.value, "Commercials")))

    @Test
    fun videosNamesTheLibraryOrAsksForOne() {
        assertEquals("Videos · Commercials", summary(FillerContent.Videos, named))
    }

    @Test
    fun videosWithNoLibraryAsksForOne() {
        assertEquals("Videos · pick a library", summary(FillerContent.Videos, FillerLibraries()))
    }

    @Test
    fun bothNamesTheLibrary() {
        assertEquals("IDs + videos · Commercials", summary(FillerContent.Both, named))
    }

    @Test
    fun bothWithNoLibraryAsksForOne() {
        assertEquals("IDs + videos · pick a library", summary(FillerContent.Both, FillerLibraries()))
    }
}
