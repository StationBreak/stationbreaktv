// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.stationbreak.core.domain.lineup.BandNeeded
import tv.stationbreak.core.domain.lineup.ChannelNumbers
import tv.stationbreak.core.domain.lineup.FamilyTier
import tv.stationbreak.core.domain.lineup.builder.ChannelDraft
import tv.stationbreak.core.domain.lineup.builder.DraftProblem
import tv.stationbreak.feature.channels.R
import tv.stationbreak.feature.channels.builder.BuilderConfirm
import tv.stationbreak.feature.channels.builder.BuilderMessage
import tv.stationbreak.feature.channels.builder.BuilderMode
import tv.stationbreak.feature.channels.ui.customLimitText
import tv.stationbreak.feature.channels.ui.needsText

// The words of what did not happen, and of the questions the builder asks.

@Composable
internal fun messageText(
    message: BuilderMessage,
    holder: String?,
    number: Int?,
): String =
    when {
        message == BuilderMessage.KidsBand -> {
            stringResource(R.string.builder_kids_band, ChannelNumbers.kids.first, ChannelNumbers.kids.last)
        }

        message == BuilderMessage.KidsTierBand -> {
            val band = FamilyTier.Kids.numbers
            stringResource(R.string.builder_kids_tier_band, band.first, band.last)
        }

        message == BuilderMessage.TeensTierBand -> {
            val band = FamilyTier.Teens.numbers
            stringResource(R.string.builder_teens_tier_band, band.first, band.last)
        }

        message == BuilderMessage.NeedsFamily -> {
            needsText(BandNeeded.Family)
        }

        message == BuilderMessage.NeedsTeen -> {
            needsText(BandNeeded.Teen)
        }

        message == BuilderMessage.NeedsGeneral -> {
            needsText(BandNeeded.General)
        }

        message == BuilderMessage.CustomLimit -> {
            customLimitText()
        }

        message == BuilderMessage.NumberTaken && holder != null && number != null -> {
            stringResource(R.string.builder_number_held, number, holder)
        }

        else -> {
            stringResource(plainMessage(message))
        }
    }

private const val CUSTOM_LIMIT = "The custom-limit line is worded by customLimitText, which takes the free allowance"

private const val NEEDS_BAND = "The needs-a-band lines are worded by needsText, which takes the band"

@Suppress("CyclomaticComplexMethod") // One line per message, exhaustive so a new one cannot go unworded.
private fun plainMessage(message: BuilderMessage): Int =
    when (message) {
        BuilderMessage.KidsBandFull -> R.string.builder_kids_band_full

        BuilderMessage.KidsTierBandFull -> R.string.builder_kids_tier_band_full

        BuilderMessage.TeensTierBandFull -> R.string.builder_teens_tier_band_full

        BuilderMessage.NoFreeNumber -> R.string.builder_no_free_number

        BuilderMessage.OutOfRange -> R.string.builder_out_of_range

        BuilderMessage.LastOn -> R.string.builder_last_on

        BuilderMessage.SaveFailed -> R.string.builder_save_failed

        BuilderMessage.Failed -> R.string.builder_failed

        BuilderMessage.NotEditable -> R.string.builder_not_editable

        BuilderMessage.NotCustomisable -> R.string.builder_not_customisable

        BuilderMessage.NotChangeable -> R.string.builder_not_changeable

        BuilderMessage.NotShuffle -> R.string.builder_not_shuffle

        BuilderMessage.NotFound -> R.string.builder_not_found

        BuilderMessage.OpenFailed -> R.string.builder_open_failed

        BuilderMessage.Reshuffled -> R.string.builder_saved

        BuilderMessage.CustomLimit -> error(CUSTOM_LIMIT)

        BuilderMessage.NeedsPro -> R.string.builder_pro_needs

        BuilderMessage.NeedsFamily -> error(NEEDS_BAND)

        BuilderMessage.NeedsTeen -> error(NEEDS_BAND)

        BuilderMessage.NeedsGeneral -> error(NEEDS_BAND)

        BuilderMessage.KidsBand,
        BuilderMessage.KidsTierBand,
        BuilderMessage.TeensTierBand,
        BuilderMessage.NumberTaken,
        -> R.string.builder_number_taken_pick
    }

@Composable
@Suppress("CyclomaticComplexMethod") // One line per problem, exhaustive so a new problem cannot go unworded.
internal fun problemText(
    problem: DraftProblem,
    draft: ChannelDraft,
): String {
    val kids = ChannelNumbers.kids
    return when (problem) {
        DraftProblem.NameEmpty -> {
            stringResource(R.string.builder_problem_name_empty)
        }

        DraftProblem.NameTooLong -> {
            stringResource(R.string.builder_problem_name_too_long)
        }

        DraftProblem.NoSources -> {
            stringResource(R.string.builder_problem_no_sources)
        }

        DraftProblem.CapOutOfRange -> {
            stringResource(
                R.string.builder_problem_cap_out_of_range,
                ChannelDraft.CAP_RANGE.first,
                ChannelDraft.CAP_RANGE.last,
            )
        }

        DraftProblem.FillerInvalid -> {
            stringResource(R.string.builder_problem_filler)
        }

        DraftProblem.YearsIncomplete -> {
            stringResource(R.string.builder_problem_years_incomplete)
        }

        DraftProblem.YearsOutOfRange -> {
            stringResource(R.string.builder_problem_years_out_of_range)
        }

        DraftProblem.YearsReversed -> {
            stringResource(R.string.builder_problem_years_reversed)
        }

        DraftProblem.MinutesOutOfRange -> {
            stringResource(R.string.builder_problem_minutes_out_of_range)
        }

        DraftProblem.MinutesReversed -> {
            stringResource(R.string.builder_problem_minutes_reversed)
        }

        DraftProblem.CapsIncomplete -> {
            stringResource(R.string.builder_problem_caps_incomplete)
        }

        DraftProblem.TooManySources -> {
            stringResource(R.string.builder_problem_too_many_sources)
        }

        DraftProblem.TooManyLeftOut -> {
            stringResource(R.string.builder_problem_too_many_left_out)
        }

        DraftProblem.TooManyGenres -> {
            stringResource(R.string.builder_problem_too_many_genres)
        }

        DraftProblem.KidsNumberOutsideBand -> {
            stringResource(R.string.builder_problem_kids_number, kids.first, kids.last)
        }

        DraftProblem.GrownUpNumberInKidsBand -> {
            stringResource(R.string.builder_problem_grown_up_number, kids.first, kids.last)
        }

        DraftProblem.TierNumberOutsideBand, DraftProblem.GrownUpNumberInYoungBand -> {
            youngBandProblemText(problem, draft)
        }
    }
}

// The two problems that name a band by the draft: the cap's own, or the band a grown-up channel's number is in.
@Composable
private fun youngBandProblemText(
    problem: DraftProblem,
    draft: ChannelDraft,
): String =
    if (problem == DraftProblem.TierNumberOutsideBand) {
        val tier = checkNotNull(draft.tier)
        stringResource(R.string.builder_problem_tier_number, capName(tier), tier.numbers.first, tier.numbers.last)
    } else {
        val tier = checkNotNull(FamilyTier.of(draft.number))
        stringResource(
            R.string.builder_problem_grown_up_young_number,
            tier.numbers.first,
            tier.numbers.last,
            capName(tier),
        )
    }

/** The question a confirm asks. */
@Composable
internal fun confirmText(confirm: BuilderConfirm): String =
    when (confirm) {
        BuilderConfirm.Leave -> stringResource(R.string.builder_leave_confirm)

        BuilderConfirm.KidsOff -> stringResource(R.string.builder_kids_off_confirm)

        is BuilderConfirm.Delete -> stringResource(R.string.builder_delete_confirm, confirm.name)

        // The Pro lines name no number or holder.
        is BuilderConfirm.Pro -> messageText(confirm.message, null, null)
    }

/** The two choices of a confirm: the action, then the keep. */
@Composable
internal fun confirmChoices(
    confirm: BuilderConfirm,
    mode: BuilderMode,
): Pair<String, String> =
    when (confirm) {
        BuilderConfirm.Leave -> {
            val editing = mode is BuilderMode.Edit
            val keep = if (editing) R.string.builder_leave_keep_editing else R.string.builder_leave_keep_building
            stringResource(R.string.builder_leave_leave) to stringResource(keep)
        }

        BuilderConfirm.KidsOff -> {
            stringResource(R.string.builder_kids_off_turn_off) to stringResource(R.string.builder_kids_off_keep)
        }

        is BuilderConfirm.Delete -> {
            stringResource(R.string.builder_delete_action) to stringResource(R.string.builder_delete_cancel)
        }

        is BuilderConfirm.Pro -> {
            stringResource(R.string.channels_action_see_pro) to stringResource(R.string.channels_action_ok)
        }
    }
