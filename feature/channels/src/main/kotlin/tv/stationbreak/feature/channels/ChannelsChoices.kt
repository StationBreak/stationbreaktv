// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.ChannelKind
import tv.stationbreak.core.domain.lineup.ChannelNumbers
import tv.stationbreak.core.domain.lineup.LineupAccess
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.model.ChannelId

/** One thing the viewer can pick in a panel. [Confirm] is the panel's own yes: Switch on, Swap, Reset or Forget. */
internal enum class Choice {
    Watch,
    SwitchOn,
    SwitchOff,
    CopyToCustomise,
    Edit,

    /** Shows this channel in a 4:3 window on the live screen (#92); a Pro look, held to a note for a free viewer. */
    FourByThreeOn,

    /** Takes the channel out of the 4:3 window again. */
    FourByThreeOff,

    /**
     * The channel's own filler (#1821, #1884): a row that opens the list of what it can be on, which says what it is on
     * now. A Pro look, held to a note for a free viewer.
     */
    Filler,

    /** In the filler list: the channel takes the filler set for all channels. */
    FillerFollows,
    FillerOff,
    FillerStationIds,
    FillerVideos,
    FillerBoth,

    /**
     * What the channel does with titles the viewer has already played (#95), one entry for each setting: the row says
     * which it is on now, and Select goes on to the next. Free: it is not a look and reshapes no lineup.
     */
    WatchedInclude,
    WatchedSkip,
    WatchedPrefer,
    ChangeNumber,
    DefaultNumber,

    /** Opens the properties sheet: what the channel is and what feeds it. Never shown on the sheet itself. */
    About,
    Confirm,

    /** Opens the purchase screen (#99); only on the note a free viewer gets for a choice that is part of Pro. */
    SeePro,
    Cancel,
}

/**
 * What the actions panel of [row] offers: Watch for a channel that is on, Switch on for one that is not (and can be
 * read), Switch off for one that is on, and the changes (switching, the builder, numbers) only when the lineup can
 * be written, and About for every channel, last. [reasonsRead]
 * is whether the first read of why channels have nothing to air has landed. No choice is hidden for want of Pro
 * (#1071): the ones that are part of Pro give a free viewer the note that says so ([proNeedOf]).
 */
internal fun actionsOf(
    row: ChannelRow,
    access: LineupAccess,
    reasonsRead: Boolean,
): List<Choice> =
    buildList {
        val on = row.group == ChannelGroup.On
        // Until the reasons have been read an On row may be one with nothing to air, so Watch is not offered yet.
        val watchable = reasonsRead && row.reason == null && !row.gettingReady
        if (on && watchable) add(Choice.Watch)
        addChanges(row, on, access)
        // A look on this TV only, not an edit of the lineup, so it is offered whatever the lineup's access is.
        if (on && watchable) add(if (row.fourByThree) Choice.FourByThreeOff else Choice.FourByThreeOn)
        if (on) add(Choice.Filler)
        if (on) add(watchedChoiceOf(row.watched))
        add(Choice.About)
    }

/** The filler entry that says [filler] is what a channel is on now (null: it follows the default). */
internal fun fillerChoiceOf(filler: FillerChoice?): Choice =
    when (filler) {
        null -> {
            Choice.FillerFollows
        }

        FillerChoice.Off -> {
            Choice.FillerOff
        }

        is FillerChoice.AfterEvery -> {
            when (filler.content) {
                FillerContent.StationIds -> Choice.FillerStationIds
                FillerContent.Videos -> Choice.FillerVideos
                FillerContent.Both -> Choice.FillerBoth
            }
        }
    }

/** The filler list's radio rows (#1884), in the order they are listed. */
internal val FILLER_OPTIONS =
    listOf(Choice.FillerFollows, Choice.FillerOff, Choice.FillerStationIds, Choice.FillerVideos, Choice.FillerBoth)

internal val FILLER_CHOICES = setOf(Choice.Filler) + FILLER_OPTIONS

/** Where the focus starts in the filler list: on the entry [row] is on now. */
internal fun fillerStart(row: ChannelRow?): Int = FILLER_OPTIONS.indexOf(fillerChoiceOf(row?.filler)).coerceAtLeast(0)

/**
 * Where the focus is when [next] has a new panel (or the reset question, or the sheet) after [old]: the filler list
 * starts on the entry the channel is on, and leaving it lands on the Filler row that opened it; any other starts on
 * its own first choice ([startChoice]).
 */
internal fun enteredAt(
    old: ChannelsModel,
    next: ChannelsModel,
): Int {
    val panel = next.panel
    return when {
        panel is ChannelsPanel.FillerPick -> fillerStart(next.rows.firstOrNull { it.id == panel.id })
        old.panel is ChannelsPanel.FillerPick -> choicesOf(uiOf(next)).indexOf(Choice.Filler).coerceAtLeast(0)
        else -> startChoice(panel, next.confirmingReset)
    }
}

/** The watched entry that says [policy] is what a channel is on now. */
internal fun watchedChoiceOf(policy: WatchedPolicy): Choice =
    when (policy) {
        WatchedPolicy.Include -> Choice.WatchedInclude
        WatchedPolicy.Skip -> Choice.WatchedSkip
        WatchedPolicy.PreferUnwatched -> Choice.WatchedPrefer
    }

/** What Select on a channel's watched row gives next: air played titles, skip them, prefer unwatched ones. */
internal fun WatchedPolicy.nextWatched(): WatchedPolicy =
    when (this) {
        WatchedPolicy.Include -> WatchedPolicy.Skip
        WatchedPolicy.Skip -> WatchedPolicy.PreferUnwatched
        WatchedPolicy.PreferUnwatched -> WatchedPolicy.Include
    }

internal val WATCHED_CHOICES = setOf(Choice.WatchedInclude, Choice.WatchedSkip, Choice.WatchedPrefer)

private fun MutableList<Choice>.addChanges(
    row: ChannelRow,
    on: Boolean,
    access: LineupAccess,
) {
    if (access != LineupAccess.Editable || row.kind.unreadable) return
    add(if (on) Choice.SwitchOff else Choice.SwitchOn)
    // The builder works on a starter (as a copy) or a custom channel (in place); leftovers have no rules.
    if (row.kind == ChannelKind.Starter) add(Choice.CopyToCustomise)
    if (row.kind == ChannelKind.Custom) add(Choice.Edit)
    add(Choice.ChangeNumber)
    if (row.hasOverride) add(Choice.DefaultNumber)
}

/**
 * What [choice] on [row] needs that the viewer does not have, or null (#793, #99, #1071). Reshaping the planner's
 * lineup (switching a built-in channel, numbering it) is Pro, and the viewer's own custom channels are free; Copy to
 * customise makes a custom channel, so it is held to the free cap, and copying the opt-in (adult) built-in is Pro.
 * Every choice stays listed: Select on one that needs Pro shows the note instead of acting, with the way to the
 * purchase screen where the store is available.
 */
internal fun proNeedOf(
    choice: Choice,
    row: ChannelRow?,
    isPro: Boolean,
    canAddCustom: Boolean,
): ProNeed? =
    when {
        choice in RESHAPING && !isPro && row?.viewerMade != true -> ProNeed.Reshape
        choice == Choice.FourByThreeOn && !isPro -> ProNeed.FourByThree
        choice in FILLER_CHOICES && !isPro -> ProNeed.Filler
        choice == Choice.CopyToCustomise && !canAddCustom -> ProNeed.CustomLimit
        choice == Choice.CopyToCustomise && !isPro && row?.optIn == true -> ProNeed.AdultCopy
        else -> null
    }

private val RESHAPING = setOf(Choice.SwitchOn, Choice.SwitchOff, Choice.ChangeNumber, Choice.DefaultNumber)

/**
 * Whether the Swap panel may be offered for the number [holder] has: a free viewer swaps only with a custom
 * channel they made, so a number a built-in channel holds is just taken. A holder that is not listed counts as not
 * the viewer's.
 */
internal fun swapOffered(
    isPro: Boolean,
    rows: List<ChannelRow>,
    holder: ChannelId,
): Boolean = isPro || rows.firstOrNull { it.id == holder }?.viewerMade == true

/** What the properties sheet offers for [row]: the actions panel's choices, without the one that opened the sheet. */
internal fun sheetActionsOf(
    row: ChannelRow,
    access: LineupAccess,
    reasonsRead: Boolean,
): List<Choice> = actionsOf(row, access, reasonsRead).filter { it != Choice.About }

/** The choices of whatever panel is open over [ui], in the order they are listed; none for the number picker. */
internal fun choicesOf(ui: ChannelsUi): List<Choice> {
    val panel = ui.panel
    return when {
        panel is ChannelsPanel.Number -> {
            emptyList()
        }

        panel is ChannelsPanel.FillerPick -> {
            FILLER_OPTIONS
        }

        panel is ChannelsPanel.NeedsPro -> {
            // Without a store there is nothing to buy from, so the note only closes (#1071).
            if (ui.proOffered) listOf(Choice.SeePro, Choice.Cancel) else listOf(Choice.Cancel)
        }

        panel is ChannelsPanel.Actions -> {
            val row = ui.rows.firstOrNull { it.id == panel.id }
            // A panel with nothing to pick still needs a way out that can be seen.
            val listed = row?.let { actionsOf(it, ui.access, ui.reasonsRead) }.orEmpty()
            listed.ifEmpty { listOf(Choice.Cancel) }
        }

        // The sheet beneath no panel: its own actions, or a way out when it has none.
        panel == null && ui.about != null -> {
            val row = ui.rows.firstOrNull { it.id == ui.about }
            val offered = row?.let { sheetActionsOf(it, ui.access, ui.reasonsRead) }.orEmpty()
            offered.ifEmpty { listOf(Choice.Cancel) }
        }

        panel != null || ui.confirmingReset -> {
            listOf(Choice.Confirm, Choice.Cancel)
        }

        else -> {
            emptyList()
        }
    }
}

/** Where the focus starts in [choicesOf]: on Cancel when the panel asks about something that is hard to take back. */
internal fun startChoice(
    panel: ChannelsPanel?,
    confirmingReset: Boolean,
): Int =
    when {
        panel is ChannelsPanel.ConfirmOptIn || panel is ChannelsPanel.ConfirmForget -> 1
        panel == null && confirmingReset -> 1
        else -> 0
    }

private const val BASE = 10

/** As many digits as the biggest channel number has. */
private val DIGITS =
    ChannelNumbers.all.last
        .toString()
        .length

/**
 * The picker's digits (as many as the biggest channel number has) and which one the D-pad is on. Nothing here is
 * Android, so it can be tested on the JVM.
 */
internal data class PickerState(
    val digits: List<Int>,
    val at: Int = 0,
) {
    /** The channel number the digits make. */
    val value: Int get() = digits.fold(0) { sum, d -> sum * BASE + d }

    /** The focused digit one more, 9 wrapping to 0. */
    fun up(): PickerState = step(1)

    /** The focused digit one less, 0 wrapping to 9. */
    fun down(): PickerState = step(BASE - 1)

    fun left(): PickerState = copy(at = (at - 1).coerceAtLeast(0))

    fun right(): PickerState = copy(at = (at + 1).coerceAtMost(DIGITS - 1))

    private fun step(by: Int): PickerState {
        val moved = digits.mapIndexed { i, d -> if (i == at) (d + by) % BASE else d }
        return copy(digits = moved)
    }

    companion object {
        /** A picker that shows [start], zero-padded to the digit count, on its first digit. */
        fun of(start: Int): PickerState {
            val n = start.coerceIn(0, ChannelNumbers.all.last)
            return PickerState(n.toString().padStart(DIGITS, '0').map { it.digitToInt() })
        }
    }
}

/** A D-pad direction inside a panel. */
internal enum class PanelMove { Up, Down, Left, Right }
