// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.feature.channels.PanelMove.Down
import tv.stationbreak.feature.channels.PanelMove.Left
import tv.stationbreak.feature.channels.PanelMove.Right
import tv.stationbreak.feature.channels.PanelMove.Up

class BuilderNarrowFirstTest {
    @Test
    fun upFromTheFirstEntryGoesToNarrow() =
        builderTest { rig ->
            rig.picker.libraries = libraries(3)
            rig.openNew()
            rig.press(Right)
            assertEquals(BuilderFocus.Entry("lib1"), rig.ui.focus)
            rig.press(Up)
            assertEquals(BuilderFocus.Narrow, rig.ui.focus)
        }

    @Test
    fun downFromNarrowReachesTheFirstEntry() =
        builderTest { rig ->
            rig.picker.libraries = libraries(3)
            rig.openNew()
            rig.press(Right, Up, Down)
            assertEquals(BuilderFocus.Entry("lib1"), rig.ui.focus)
        }

    @Test
    fun downPastTheLastEntryGoesToNextAndUpFromNextGoesToTheLastEntry() =
        builderTest { rig ->
            rig.picker.libraries = libraries(2)
            rig.openNew()
            rig.press(Right, Down)
            assertEquals(BuilderFocus.Entry("lib2"), rig.ui.focus)
            rig.press(Down)
            assertEquals(BuilderFocus.Next, rig.ui.focus)
            rig.press(Up)
            assertEquals(BuilderFocus.Entry("lib2"), rig.ui.focus)
        }

    @Test
    fun theRowsOfAnOpenNarrowSitUnderNarrowAboveTheEntries() =
        builderTest { rig ->
            rig.picker.libraries = libraries(2)
            rig.openNew()
            rig.press(Right, Up)
            rig.select()
            assertTrue(rig.ui.narrow != null)
            rig.press(Down)
            assertEquals(BuilderFocus.NarrowRow(NarrowRowKind.Genres), rig.ui.focus)
            rig.press(Down, Down, Down, Down, Down)
            assertEquals(BuilderFocus.NarrowRow(NarrowRowKind.LeaveOut), rig.ui.focus)
            rig.press(Down)
            assertEquals(BuilderFocus.Entry("lib1"), rig.ui.focus)
            rig.press(Up)
            assertEquals(BuilderFocus.NarrowRow(NarrowRowKind.LeaveOut), rig.ui.focus)
        }

    @Test
    fun upFromNarrowWithEntriesReturnsToTheTabs() =
        builderTest { rig ->
            rig.picker.libraries = libraries(2)
            rig.openNew()
            rig.press(Right, Up, Up)
            assertEquals(BuilderFocus.Tab(SourceKindTab.Libraries), rig.ui.focus)
        }

    @Test
    fun upFromNarrowWithNoEntriesReturnsToTheTabs() =
        builderTest { rig ->
            rig.picker.libraries = libraries(0)
            rig.openNew()
            rig.press(Right)
            assertEquals(BuilderFocus.Narrow, rig.ui.focus)
            rig.press(Up)
            assertEquals(BuilderFocus.Tab(SourceKindTab.Libraries), rig.ui.focus)
        }

    @Test
    fun upFromNarrowOnThePickTabReturnsToTheTabs() =
        builderTest { rig ->
            rig.picker.libraries = libraries(2)
            rig.openNew()
            rig.press(Down, Down, Down, Down, Right)
            assertEquals(BuilderFocus.Search, rig.ui.focus)
            rig.press(Up)
            assertEquals(BuilderFocus.Narrow, rig.ui.focus)
            rig.press(Up)
            assertEquals(BuilderFocus.Tab(SourceKindTab.Pick), rig.ui.focus)
        }

    @Test
    fun backClosesTheNarrowRowsAndLeavesTheFocusOnNarrow() =
        builderTest { rig ->
            rig.picker.libraries = libraries(2)
            rig.openNew()
            rig.press(Right, Up)
            rig.select()
            rig.press(Down, Down)
            rig.back()
            assertNull(rig.ui.narrow)
            assertEquals(BuilderFocus.Narrow, rig.ui.focus)
        }

    @Test
    fun rightFromATabWhileNarrowIsOpenGoesToTheFirstEntry() =
        builderTest { rig ->
            rig.picker.libraries = libraries(2)
            rig.openNew()
            rig.press(Right, Up)
            rig.select()
            rig.press(Left)
            assertEquals(BuilderFocus.Tab(SourceKindTab.Libraries), rig.ui.focus)
            rig.press(Right)
            assertTrue(rig.ui.narrow != null)
            assertEquals(BuilderFocus.Entry("lib1"), rig.ui.focus)
        }

    @Test
    fun onThePickTabTheOpenNarrowRowsSitAboveTheSearchLine() =
        builderTest { rig ->
            rig.picker.libraries = libraries(2)
            rig.openNew()
            rig.press(Down, Down, Down, Down, Right, Up)
            rig.select()
            rig.press(Down, Down, Down, Down, Down, Down)
            assertEquals(BuilderFocus.NarrowRow(NarrowRowKind.LeaveOut), rig.ui.focus)
            rig.press(Down)
            assertEquals(BuilderFocus.Search, rig.ui.focus)
            rig.press(Up)
            assertEquals(BuilderFocus.NarrowRow(NarrowRowKind.LeaveOut), rig.ui.focus)
        }

    @Test
    fun downFromNarrowWithNoEntriesGoesToNext() =
        builderTest { rig ->
            rig.picker.libraries = libraries(0)
            rig.openNew()
            rig.press(Right, Down)
            assertEquals(BuilderFocus.Next, rig.ui.focus)
        }

    @Test
    fun theFilterLinesComeFirstThenTheSearchThenTheEntries() {
        val expected =
            listOf(BuilderFocus.Narrow) +
                NarrowRowKind.entries.map { BuilderFocus.NarrowRow(it) } +
                listOf(BuilderFocus.Search, BuilderFocus.Entry("a"), BuilderFocus.Entry("b"))
        assertEquals(expected, sourceFocusOrder(SourceKindTab.Pick, narrowOpen = true, listOf("a", "b")))
    }
}
