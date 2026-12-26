// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.lineup.builder.DraftFilters
import tv.stationbreak.core.domain.lineup.builder.OnlyKind

/** What the "Only include" row says for each kind of choice (#560). */
@RunWith(AndroidJUnit4::class)
class NarrowSummaryTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theRowSaysEveryChoiceThatIsSet_andOnlyItsNameWhenNoneIs() {
        val all =
            DraftFilters(
                genres = listOf("Action", "Drama"),
                yearFrom = 1990,
                yearTo = 1999,
                minMinutes = 30,
                maxMinutes = 60,
                only = OnlyKind.Films,
                maxRating = "PG-13",
            )
        var none = ""
        var full = ""
        var shows = ""
        compose.setContent {
            none = narrowDownText(DraftFilters())
            full = narrowDownText(all)
            shows = narrowDownText(DraftFilters(only = OnlyKind.Shows))
        }
        compose.waitForIdle()
        assertEquals("Only include", none)
        assertEquals("Only include: Films only, Action, Drama, 1990 to 1999, 30 to 60 min, rating up to PG-13", full)
        assertEquals("Only include: Shows only", shows)
    }
}
