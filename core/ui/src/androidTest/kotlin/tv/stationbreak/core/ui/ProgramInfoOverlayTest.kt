// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgramInfoOverlayTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** What a test varies on the panel; everything else stays at the fallback. */
    private data class Details(
        val overview: String? = null,
        val year: Int? = null,
        val genres: List<String> = emptyList(),
        val runtimeMinutes: Int? = null,
        val loading: Boolean = false,
        val episodeLine: String? = "S1 E2 · Episode One",
    )

    private val scroll = ScrollState(0)

    private fun show(details: Details = Details()) =
        compose.setContent {
            StationBreakTheme {
                ProgramInfoOverlay(
                    channel = "07 Test Channel",
                    title = "Test Show",
                    episodeLine = details.episodeLine,
                    slot = "8:00 – 8:30 PM",
                    overview = details.overview,
                    year = details.year,
                    genres = details.genres,
                    runtimeMinutes = details.runtimeMinutes,
                    loading = details.loading,
                    overviewScroll = scroll,
                )
            }
        }

    // The panel is one merged unit for a screen reader, so its parts are found in the unmerged tree.
    private fun tag(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)

    private fun text(text: String) = compose.onNodeWithText(text, useUnmergedTree = true)

    @Test
    fun showsFallbackWithoutDetails() {
        show()
        tag(ProgramInfoTags.TITLE).assertIsDisplayed()
        text("S1 E2 · Episode One").assertIsDisplayed()
        text("8:00 – 8:30 PM").assertIsDisplayed()
        tag(ProgramInfoTags.OVERVIEW).assertDoesNotExist()
        tag(ProgramInfoTags.DETAILS).assertDoesNotExist()
        tag(ProgramInfoTags.LOADING).assertDoesNotExist()
    }

    @Test
    fun noEpisodeLineForAMovie() {
        show(Details(episodeLine = null))
        tag(ProgramInfoTags.TITLE).assertIsDisplayed()
        tag(ProgramInfoTags.EPISODE).assertDoesNotExist()
        tag(ProgramInfoTags.SLOT).assertIsDisplayed()
    }

    @Test
    fun showsLoading() {
        show(Details(loading = true))
        tag(ProgramInfoTags.LOADING).assertIsDisplayed()
        tag(ProgramInfoTags.TITLE).assertIsDisplayed()
        tag(ProgramInfoTags.OVERVIEW).assertDoesNotExist()
    }

    @Test
    fun showsAllDetails() {
        show(
            Details(
                overview = "A test overview.",
                year = 1999,
                genres = listOf("Drama", "Comedy"),
                runtimeMinutes = 45,
            ),
        )
        tag(ProgramInfoTags.OVERVIEW).assertIsDisplayed()
        text("A test overview.").assertIsDisplayed()
        tag(ProgramInfoTags.DETAILS).assertIsDisplayed()
        text("1999 · 45 min · Drama, Comedy").assertIsDisplayed()
        tag(ProgramInfoTags.LOADING).assertDoesNotExist()
    }

    @Test
    fun saysHowToCloseIt() {
        show()
        tag(ProgramInfoTags.CLOSE_HINT).assertIsDisplayed()
        text("Back").assertIsDisplayed()
        text("Close").assertIsDisplayed()
    }

    @Test
    fun aLongOverviewStillLeavesRoomForTheCloseHint() {
        show(
            Details(
                overview = "A test overview. ".repeat(40),
                year = 1999,
                genres = listOf("Drama"),
                runtimeMinutes = 45,
            ),
        )
        tag(ProgramInfoTags.CLOSE_HINT).assertIsDisplayed()
    }

    @Test
    fun theWholePanelIsOneNodeForAScreenReader() {
        show(Details(overview = "A test overview."))
        // In the merged tree (the default) the title and the slot are read from the same node.
        val title = compose.onNodeWithText("Test Show").fetchSemanticsNode()
        val slot = compose.onNodeWithText("8:00 – 8:30 PM").fetchSemanticsNode()
        assertEquals(title.id, slot.id)
        val texts = title.config[SemanticsProperties.Text].map { it.text }
        assertTrue(texts.toString(), "Test Show" in texts && "8:00 – 8:30 PM" in texts)
        compose.onAllNodesWithText("A test overview.").assertCountEquals(1)
    }

    @Test
    fun aScreenReaderAnnouncesThePanelAsItOpens() {
        show()
        val panel = compose.onNodeWithText("Test Show").fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, panel.config[SemanticsProperties.LiveRegion])
    }

    private val longOverview = (1..60).joinToString(" ") { "Sentence $it." }

    @Test
    fun aLongOverviewScrollsDownAndBackUp() {
        show(Details(overview = longOverview))
        compose.waitForIdle()
        assertTrue(scroll.maxValue > 0)
        val density = Density(compose.activity.resources.displayMetrics.density)
        compose.runOnIdle { runBlocking { scroll.stepOverview(forward = true, density) } }
        val moved = scroll.value
        assertTrue(moved > 0)
        compose.runOnIdle { runBlocking { scroll.stepOverview(forward = false, density) } }
        assertTrue(scroll.value < moved)
        tag(ProgramInfoTags.CLOSE_HINT).assertIsDisplayed()
    }

    @Test
    fun aLongOverviewIsWholeInTheSemantics() {
        show(Details(overview = longOverview))
        val texts = compose.onNodeWithText("Test Show").fetchSemanticsNode().config[SemanticsProperties.Text]
        assertTrue(texts.any { it.text == longOverview })
    }

    @Test
    fun aShortOverviewDoesNotScroll() {
        show(Details(overview = "A test overview."))
        compose.waitForIdle()
        assertEquals(0, scroll.maxValue)
    }
}
