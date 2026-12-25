// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.builder.ChannelDraft
import tv.stationbreak.core.domain.lineup.builder.DraftFiller
import tv.stationbreak.core.domain.lineup.builder.DraftFillerMode
import tv.stationbreak.core.domain.lineup.builder.DraftFilters
import tv.stationbreak.core.domain.lineup.builder.DraftSource
import tv.stationbreak.core.model.Seed

/** The Filler row of the builder (#91): Select goes round off, after every show, ..., half hour, quarter hour. */
class BuilderFillerChoicesTest {
    private val blank = ChannelDraft("Mine", emptyList(), emptyList(), DraftFilters(), tier = null, seed = Seed(1uL))

    @Test
    fun aNewDraftHasNoFillerAndSelectGoesRoundTheChoices() {
        assertNull(blank.filler)
        var draft = blank
        val seen = mutableListOf<DraftFiller?>()
        repeat(FILLER_CHOICES.size + 1) {
            draft = draft.withFiller(1, wrap = true)
            seen += draft.filler
        }

        assertEquals(FILLER_CHOICES, seen.take(FILLER_CHOICES.size))
        // Past the last it goes round to off, written as the viewer's choice.
        assertEquals(DraftFiller(), seen.last())
    }

    @Test
    fun leftStopsAtOffAndRightStopsAtTheLastChoice() {
        // Off to the left is still no choice made.
        assertEquals(blank, blank.withFiller(-1, wrap = false))
        val last = blank.copy(filler = FILLER_CHOICES.last())
        assertEquals(last, last.withFiller(1, wrap = false))
        assertEquals(FILLER_CHOICES[FILLER_CHOICES.lastIndex - 1], last.withFiller(-1, wrap = false).filler)
    }

    @Test
    fun theChosenSourceGoesWithEveryTurn() {
        val clips = DraftSource.Tag("clips", "clips")
        val draft = blank.copy(filler = DraftFiller(DraftFillerMode.BetweenShows, source = clips))

        assertEquals(clips, draft.withFiller(1, wrap = true).filler?.source)
        assertTrue(draft.withFiller(1, wrap = true).filler?.every == 2)
    }

    @Test
    fun everyChoiceIsASettingTheDomainAccepts() {
        FILLER_CHOICES.forEach { choice ->
            val problems = blank.copy(filler = choice).problems()
            assertTrue(problems.none { it.name == "FillerInvalid" })
        }
    }
}
