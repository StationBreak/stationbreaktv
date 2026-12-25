// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filler
import tv.stationbreak.core.rules.FillerMode
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A viewer's filler choices (#1821): what applies first, from when, and how they are kept as text. */
class FillerChoicesTest {
    private val a = ChannelId("starter:a")
    private val b = ChannelId("starter:b")
    private val plain = rules("Plain", Source.Genre("Comedy"))
    private val own = Filler(FillerMode.BetweenEveryN, 3, Source.Tag("clips"))
    private val withOwn = plain.copy(filler = own, formatVersion = 8)
    private val every2 = FillerChoice.AfterEvery(2)

    private fun filled(
        choices: FillerChoices,
        id: ChannelId = a,
        rules: ChannelRules = plain,
        dayStartMs: Long = DAY,
    ) = choices.filledFor(id, rules, dayStartMs)

    @Test
    fun noChoicesAirNothingExceptWhatTheRulesHold() {
        assertNull(filled(FillerChoices.NONE))
        assertEquals(own, filled(FillerChoices.NONE, rules = withOwn))
    }

    @Test
    fun theDefaultAppliesToAChannelWithNoFillerOfItsOwn() {
        val choices = FillerChoices.NONE.withDefault(every2, FROM)

        assertEquals(Filler(FillerMode.BetweenEveryN, 2, null), filled(choices))
        assertEquals(own, filled(choices, rules = withOwn), "a channel's own rules beat the default")
    }

    @Test
    fun aChannelsOwnChoiceBeatsTheRestAndOffTurnsItOff() {
        val choices = FillerChoices.NONE.withDefault(every2, FROM).with(a, FillerChoice.Off, FROM)

        assertNull(filled(choices, a))
        assertNull(filled(choices, a, withOwn), "Off beats the rules' own filler too")
        assertEquals(Filler(FillerMode.BetweenEveryN, 2, null), filled(choices, b))
    }

    @Test
    fun aChannelsChoiceKeepsTheSourceOfItsOwnFiller() {
        val choices = FillerChoices.NONE.with(a, FillerChoice.AfterEvery(1), FROM)

        assertEquals(Filler(FillerMode.BetweenEveryN, 1, own.source), filled(choices, a, withOwn))
    }

    @Test
    fun theChoicesApplyOnlyFromTheDayTheyWereMadeFor() {
        val choices = FillerChoices.NONE.withDefault(every2, FROM).with(a, FillerChoice.Off, FROM)

        assertNull(filled(choices, b, dayStartMs = FROM - 1))
        assertEquals(own, filled(choices, a, withOwn, FROM - 1), "before it, a channel airs what its rules hold")
        assertEquals(Filler(FillerMode.BetweenEveryN, 2, null), filled(choices, b, dayStartMs = FROM))
    }

    @Test
    fun aChannelWithoutItsOwnChoiceFollowsAgain() {
        val choices =
            FillerChoices.NONE
                .withDefault(every2, FROM)
                .with(a, FillerChoice.Off, FROM)
                .with(a, null, FROM)

        assertEquals(Filler(FillerMode.BetweenEveryN, 2, null), filled(choices, a))
    }

    @Test
    fun theTextReadsBackAndNoneIsEmpty() {
        val choices =
            FillerChoices.NONE
                .withDefault(every2, FROM)
                .with(a, FillerChoice.Off, FROM)
                .with(b, FillerChoice.AfterEvery(3), FROM)

        assertEquals(choices, FillerChoices.parse(choices.text()))
        assertEquals("", FillerChoices.NONE.text())
        assertTrue(FillerChoices.parse("").isEmpty)
    }

    @Test
    fun textThatDoesNotReadIsSkippedAndAnEveryTooBigIsTheMost() {
        val read = FillerChoices.parse("$FROM\n*=every9\nstarter:a=sideways\nstarter:b=off\nnoise")

        assertEquals(FillerChoice.AfterEvery(FillerChoice.MAX_EVERY), read.default)
        assertEquals(mapOf(b to FillerChoice.Off), read.channels)
        assertEquals(FillerChoices.NONE, FillerChoices.parse("not a number\n*=off"))
    }

    @Test
    fun anEveryOutsideTheListIsRefused() {
        assertFailsWith<IllegalArgumentException> { FillerChoice.AfterEvery(0) }
        assertFailsWith<IllegalArgumentException> { FillerChoice.AfterEvery(FillerChoice.MAX_EVERY + 1) }
    }

    private companion object {
        const val FROM = 1_000_000L
        const val DAY = FROM + 86_400_000L
    }
}
