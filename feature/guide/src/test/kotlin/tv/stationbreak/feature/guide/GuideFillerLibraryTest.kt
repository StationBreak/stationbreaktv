// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.CanonicalId

/** The Settings row Filler videos from (#1854): shows what is stored and a step at once, and undoes a refusal. */
class GuideFillerLibraryTest : GuideRig() {
    private val movies = CanonicalId.parse("a".repeat(32))
    private val shows = CanonicalId.parse("b".repeat(32))
    private val stored = MutableStateFlow<CanonicalId?>(movies)
    private val saved = mutableListOf<CanonicalId?>()
    private var accepts = true
    private var listed = listOf(PickerEntry(movies.value, "Movies"), PickerEntry(shows.value, "Shows"))

    private fun theLibraryIsStored() {
        filler =
            GuideFiller(
                stored = MutableStateFlow<FillerChoice>(FillerChoice.Off),
                library = stored,
                setLibrary = {
                    saved += it
                    accepts
                },
                libraries = { listed },
                set = { false },
            )
    }

    @Test
    fun showsTheStoredLibrary_aStepAtOnce_andStoresIt() {
        theLibraryIsStored()
        guideTest { vm ->
            runCurrent()
            assertEquals(movies, vm.fillerLibraryState.value)
            vm.chooseFillerLibrary(shows)
            assertEquals(shows, vm.fillerLibraryState.value)
            runCurrent()
            assertEquals(listOf<CanonicalId?>(shows), saved)
        }
    }

    @Test
    fun aStepThatCannotBeStoredPutsTheRowBack() {
        accepts = false
        theLibraryIsStored()
        guideTest { vm ->
            runCurrent()
            vm.chooseFillerLibrary(null)
            runCurrent()
            assertEquals(movies, vm.fillerLibraryState.value)
        }
    }

    @Test
    fun theLibrariesAreReadWhenAsked_andAnEmptyReadKeepsTheLastOne() {
        theLibraryIsStored()
        guideTest { vm ->
            assertEquals(emptyList<PickerEntry>(), vm.fillerLibraries.value)
            vm.loadFillerLibraries()
            assertEquals(2, vm.fillerLibraries.value.size)
            listed = emptyList()
            vm.loadFillerLibraries()
            assertEquals(2, vm.fillerLibraries.value.size)
        }
    }
}
