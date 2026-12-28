// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import tv.stationbreak.core.domain.lineup.ChannelStatus
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.LineupAccess
import tv.stationbreak.core.domain.lineup.ResetResult
import tv.stationbreak.core.domain.lineup.neighbourOf
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.feature.channels.builder.BuilderMode

/** A new list: it is kept, and a dialog about a channel that changed or went is closed. */
internal fun onList(
    m: ChannelsModel,
    list: List<ChannelSummary>,
): ChannelsModel {
    val panel = m.panel
    val before = panel?.let { p -> m.channels.firstOrNull { it.id == p.id } }
    val after = panel?.let { p -> list.firstOrNull { it.id == p.id } }
    val keep = panel == null || before == null || before == after
    val currentNumber =
        list.firstOrNull { it.id == m.current && it.state == ChannelStatus.On }?.number ?: m.currentNumber
    return m.copy(
        channels = list,
        panel = if (keep) panel else null,
        holder = if (keep) m.holder else null,
        // The sheet reflects a change to its channel and closes only when the channel is gone.
        about = m.about?.takeIf { id -> list.any { it.id == id } },
        currentNumber = currentNumber,
        listsDuringReset = m.listsDuringReset + 1,
        listed = true,
        // A wanted channel the first list lacks may still arrive (the lineup is read in steps): it takes the
        // focus from New when it does, unless the viewer has moved by then.
        pendingFocus = m.pendingFocus ?: m.wantFocus.takeIf { !m.listed && it !in list.map { c -> c.id } },
        awaitingList = false,
    )
}

// A builder asked for while the access loaded opens when it is Editable, or says so when it is ReadOnly.
internal fun builderWhenKnown(m: ChannelsModel): ChannelsModel {
    val want = m.wantBuilder?.takeIf { m.settledFor(it) } ?: return m
    return when (m.access) {
        LineupAccess.Editable -> {
            if (want !is BuilderMode.Edit && m.canAddCustom != true) {
                capReached(m.copy(wantBuilder = null))
            } else {
                m.copy(builder = want, wantBuilder = null)
            }
        }

        LineupAccess.ReadOnly -> {
            m.copy(wantBuilder = null, message = ChannelsMessage.NotEditable)
        }

        LineupAccess.Loading -> {
            m
        }
    }
}

internal fun mended(
    m: ChannelsModel,
    oldIds: List<ChannelId>,
    ids: List<ChannelId>,
): ChannelsFocus? {
    val focus = m.focus
    return when {
        focus == null -> firstFocus(m, ids)
        focus == ChannelsFocus.Reset || focus == ChannelsFocus.Forget -> focus
        focus == ChannelsFocus.New || focus == ChannelsFocus.Household -> focus
        focus.id in ids -> focus
        ids.isEmpty() -> ChannelsFocus.Reset
        else -> ChannelsFocus.Row(ids[oldIds.indexOf(focus.id).coerceIn(0, ids.lastIndex)])
    }
}

private fun firstFocus(
    m: ChannelsModel,
    ids: List<ChannelId>,
): ChannelsFocus? =
    when {
        m.wantFocus != null && m.wantFocus in ids -> ChannelsFocus.Row(m.wantFocus)

        // A channel to start on is waited for until the first list arrives; after it, or with none, the list
        // starts on New (a wanted channel that comes later takes the focus: see onList).
        !m.listed && m.wantFocus != null -> null

        else -> ChannelsFocus.New
    }

private val ChannelsFocus.id: ChannelId?
    get() = (this as? ChannelsFocus.Row)?.id

internal fun uiOf(m: ChannelsModel): ChannelsUi =
    ChannelsUi(
        rows = m.rows,
        focus = m.focus,
        access = m.access,
        choosing = m.choosing,
        panel = m.panel,
        message = m.message,
        confirmingReset = m.confirmingReset,
        choice = m.choice,
        picker = m.picker,
        reasonsRead = m.reasonsRead,
        builder = m.builder,
        gettingReady = m.wantBuilder != null,
        useMyCollections = m.householdWant ?: m.useMyCollections,
        changesStartAtMs = m.changesStartAtMs,
        isPro = m.isPro,
        // A cap not known yet counts as no cap; the builder itself waits for the answer (#805).
        canAddCustom = m.canAddCustom != false,
        holder = m.holder,
        about = m.about,
        properties = m.properties,
        listed = m.listed,
        seeingPro = m.seeingPro,
        proOffered = m.proOffered,
        fillerDefault = m.fillerDefault,
        fillerLibraryChosen = m.fillerLibraryChosen,
        fillerLibraryName = m.fillerLibraryName,
        rulesFiller = m.rulesFiller,
    )

// A new channel was refused for the free cap: the Pro note says so (#1071).
// Pro arriving another way (a restore, a purchase on the purchase screen, the store catching up) leaves a Pro
// note with nothing left to say, so it closes; the purchase screen over it, if it shows, stays until Back.
internal fun proChanged(
    m: ChannelsModel,
    isPro: Boolean,
): ChannelsModel =
    if (isPro && m.panel is ChannelsPanel.NeedsPro) {
        m.copy(isPro = true, panel = null)
    } else {
        m.copy(isPro = isPro)
    }

internal fun capReached(m: ChannelsModel): ChannelsModel = m.copy(panel = ChannelsPanel.NeedsPro(ProNeed.CustomLimit))

/** What to tune when the screen closes, or null to leave the picture as it is. */
internal fun closingOf(m: ChannelsModel): ChannelId? {
    val on =
        m.channels
            .filter { it.state == ChannelStatus.On && it.number != null }
            .sortedBy { it.number }
    val current = m.current
    return when {
        // The lowest On of the list the reset made; until that list arrives there is nothing to name.
        m.reset == ResetResult.Chosen -> {
            if (m.awaitingList) null else on.firstOrNull()?.id
        }

        m.reset == ResetResult.NotChosenYet -> {
            null
        }

        current == null || on.any { it.id == current } -> {
            null
        }

        else -> {
            // The domain's rule, as cable does: the next higher, else the next lower; never the lowest.
            val gone = m.currentNumber
            // The lowest On is the fallback only when the gone channel's number was never known (it was
            // never On while this screen showed): there is no neighbour to name then.
            if (gone == null) on.firstOrNull()?.id else on.map { it.id to it.number }.neighbourOf(gone)
        }
    }
}
