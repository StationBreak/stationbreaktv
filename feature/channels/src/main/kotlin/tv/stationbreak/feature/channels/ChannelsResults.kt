// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import tv.stationbreak.core.domain.lineup.ChangeRefusal
import tv.stationbreak.core.domain.lineup.ChangeResult
import tv.stationbreak.core.domain.lineup.ChannelChange
import tv.stationbreak.core.domain.lineup.ResetResult
import tv.stationbreak.core.model.ChannelId

/** What a finished change or reset does to the model of the visit. */
internal fun applyResult(
    m: ChannelsModel,
    change: ChannelChange,
    result: ChangeResult,
): ChannelsModel {
    val own = change.channelId != null && m.panel?.id == change.channelId
    val closed =
        if (own) m.copy(panel = null, holder = null, pending = false) else m.copy(pending = false)
    val settled = if (change is ChannelChange.UseMyCollections) settledWant(closed, change, result) else closed
    return when (result) {
        ChangeResult.Done -> settled.copy(message = null)
        is ChangeResult.Refused -> refused(m, settled, change, result.reason)
        ChangeResult.NotEditable -> settled.copy(message = ChannelsMessage.NotEditable)
        ChangeResult.SaveFailed -> settled.copy(message = ChannelsMessage.SaveFailed)
        ChangeResult.Failed -> settled.copy(message = ChannelsMessage.Failed)
    }
}

// The asked-for value stands only while a later press differs from what was just sent and the send worked.
private fun settledWant(
    closed: ChannelsModel,
    change: ChannelChange.UseMyCollections,
    result: ChangeResult,
): ChannelsModel {
    val want = closed.householdWant
    val again = result == ChangeResult.Done && want != null && want != change.on
    return if (again) closed else closed.copy(householdWant = null)
}

private fun refused(
    m: ChannelsModel,
    closed: ChannelsModel,
    change: ChannelChange,
    reason: ChangeRefusal,
): ChannelsModel =
    when (reason) {
        is ChangeRefusal.NumberTaken -> {
            swapPanel(m, closed, change, reason.holder)
        }

        ChangeRefusal.KidsBandOnly -> {
            closed.copy(message = ChannelsMessage.KidsBand)
        }

        is ChangeRefusal.BelowBand -> {
            closed.copy(message = belowBandMessage(reason.needs))
        }

        ChangeRefusal.LastOn -> {
            closed.copy(message = ChannelsMessage.LastOn)
        }

        ChangeRefusal.NoFreeNumber -> {
            closed.copy(message = ChannelsMessage.NoNumber)
        }

        // Pro lapsed between the choice and the change: the same note as at the list.
        ChangeRefusal.NeedsPro -> {
            closed.copy(panel = ChannelsPanel.NeedsPro(ProNeed.Reshape, change.channelId), holder = null)
        }

        else -> {
            closed.copy(message = ChannelsMessage.Failed)
        }
    }

private fun swapPanel(
    m: ChannelsModel,
    closed: ChannelsModel,
    change: ChannelChange,
    holder: ChannelId,
): ChannelsModel {
    val panel = swapPanelFor(change, m.channels, holder)
    return if (panel == null) {
        closed.copy(message = ChannelsMessage.Failed)
    } else if (!swapOffered(m.isPro, m.rows, holder)) {
        // Free: a custom channel takes a number that is free or another custom channel's, never a built-in
        // channel's, so there is no swap to offer (#804).
        val taken =
            if (change is ChannelChange.ClearNumber) {
                ChannelsMessage.DefaultNumberTaken
            } else {
                ChannelsMessage.NumberTaken
            }
        closed.copy(message = taken)
    } else {
        closed.copy(panel = panel, holder = holder, message = null)
    }
}

internal fun resetDone(
    m: ChannelsModel,
    result: ResetResult,
): ChannelsModel {
    val done = m.copy(choosing = false)
    return when (result) {
        ResetResult.Chosen -> done.copy(reset = result, awaitingList = m.listsDuringReset == 0)

        // The same lineup sends no list, so the list held is the new one: nothing to wait for.
        ResetResult.ChosenUnchanged -> done.copy(reset = ResetResult.Chosen)

        ResetResult.NotChosenYet -> done.copy(reset = result, message = ChannelsMessage.NotChosenYet)

        ResetResult.NotEditable -> done.copy(message = ChannelsMessage.NotEditable)

        ResetResult.SaveFailed -> done.copy(message = ChannelsMessage.SaveFailed)

        // Reset is asked only with Pro (askReset gates it), so this is Pro lost while it ran: the same note as
        // at the list.
        ResetResult.NeedsPro -> done.copy(panel = ChannelsPanel.NeedsPro(ProNeed.Reset))

        ResetResult.Failed -> done.copy(message = ChannelsMessage.Failed)

        ResetResult.LibrariesUnavailable -> done.copy(message = ChannelsMessage.LibrariesUnavailable)
    }
}

/**
 * What a finished forget does to the model: the landing of a reset that chose nothing yet
 * ([ResetResult.NotChosenYet]: the next library update plans the channels, nothing is tuned meanwhile), with its own
 * notice; a forget that could not remove everything says so and does not claim success.
 */
internal fun forgetDone(
    m: ChannelsModel,
    forgotten: Boolean,
): ChannelsModel =
    if (forgotten) {
        m.copy(pending = false, reset = ResetResult.NotChosenYet, message = ChannelsMessage.Forgotten)
    } else {
        m.copy(pending = false, message = ChannelsMessage.ForgetFailed)
    }
