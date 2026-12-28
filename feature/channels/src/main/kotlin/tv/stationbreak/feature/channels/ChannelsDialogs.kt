// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import tv.stationbreak.core.domain.lineup.ChannelChange

// What the dialogs over the list do to the model of the visit: asking, answering and closing.

// See Pro on a note shows the purchase screen over it. Nothing to buy from without a store: the note has no See Pro
// then (#1071).
internal fun seeingProFromNote(m: ChannelsModel): ChannelsModel {
    val open = m.builder == null && m.panel is ChannelsPanel.NeedsPro
    return if (open && m.proOffered) m.copy(seeingPro = true) else m
}

// See Pro on the builder's own Pro line (#1146): only with a store, as on the list's note.
internal fun seeingProFromBuilder(m: ChannelsModel): ChannelsModel {
    val offered = m.builder != null && m.proOffered
    return if (offered) m.copy(seeingPro = true) else m
}

/** Back or Cancel: what is open closes, the innermost first (a wait for the builder, a panel, the reset question). */
internal fun dismissed(m: ChannelsModel): ChannelsModel =
    when {
        m.wantBuilder != null -> m.copy(wantBuilder = null)
        m.panel is ChannelsPanel.FillerPick || m.panel is ChannelsPanel.WatchedPick -> fillerClosed(m)
        m.panel != null -> m.copy(panel = null, holder = null)
        m.confirmingReset -> m.copy(confirmingReset = false)
        m.about != null -> m.copy(about = null)
        else -> m.copy(message = null)
    }

/**
 * The filler or watched list is done (#1884, #95): back to the actions panel it was opened from, or to the sheet
 * beneath when it was opened from there.
 */
internal fun fillerClosed(m: ChannelsModel): ChannelsModel {
    val id = m.panel?.id ?: return m
    return m.copy(panel = if (m.about == id) null else ChannelsPanel.Actions(id))
}

/** The change an open Swap panel asks for, taking the number from its holder; null when none is open. */
internal fun swapChange(m: ChannelsModel): ChannelChange? {
    val panel = m.panel as? ChannelsPanel.Swap
    val holder = m.holder
    return when {
        panel == null || holder == null -> null
        panel.toDefault -> ChannelChange.ClearNumber(panel.id, holder)
        else -> ChannelChange.SetNumber(panel.id, panel.number, holder)
    }
}

/**
 * The question is open: [ChannelsPanel.ConfirmForget] starts on Cancel (see [startChoice]). While a forget or reset is
 * out, or a choice is being made, nothing opens (a yes would be refused by [forgetStarted] with no word said).
 */
internal fun forgetAsked(m: ChannelsModel): ChannelsModel {
    val busy = m.pending || m.choosing
    return if (busy) m else m.copy(panel = ChannelsPanel.ConfirmForget)
}

/** The viewer said yes: the question closes and the forget is out; null when there is no question to answer. */
internal fun forgetStarted(m: ChannelsModel): ChannelsModel? =
    m
        .takeIf { it.panel is ChannelsPanel.ConfirmForget && !it.pending && !it.choosing }
        ?.copy(panel = null, message = null, pending = true)
