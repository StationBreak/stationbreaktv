// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.EditOutcome
import tv.stationbreak.core.engine.lineup.EditRefusal
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.LineupEdit
import tv.stationbreak.core.engine.lineup.MovedNotice
import tv.stationbreak.core.engine.lineup.isViewerCustom
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId

/**
 * Changes a lineup through [LineupService], under its lock (spec 21): the engine's edits stay on this side of the
 * port. [libraries] is the libraries the viewer chose, read when a reset plans a new lineup; null means none chosen
 * or unreadable. [switchOns] is told of each channel the viewer really switches on (one that was off), once it is
 * saved. Without Pro ([pro]), a change that touches a built-in channel (the planner's lineup) and a reset are refused
 * (#793): the viewer's own custom channels, and "use my collections", stay free.
 */
class ChannelManager(
    private val service: LineupService,
    private val pro: ProEntitlement,
    private val switchOns: ChannelSwitchOns,
    private val libraries: suspend () -> Set<ItemId>?,
) : ChannelEditor {
    // A failure to load (a store that throws, though none should) is tried again twice, a second apart, so a passing
    // fault does not leave the screen read-only until it re-collects; then it is shown as ReadOnly: nothing can be
    // changed then.
    override fun access(account: LibraryAccount): Flow<LineupAccess> =
        flow {
            service.loaded(account)
            emitAll(service.lineup(account))
        }.retryWhen { failure, attempt ->
            (failure !is CancellationException && attempt < ACCESS_RETRIES).also { if (it) delay(ACCESS_RETRY_MS) }
        }.map {
            when {
                it == null -> LineupAccess.Loading
                it.writable -> LineupAccess.Editable
                else -> LineupAccess.ReadOnly
            }
        }.catch { failure ->
            if (failure is CancellationException) throw failure
            service.reportEvent(LineupEvent.AccessFailed)
            emit(LineupAccess.ReadOnly)
        }.distinctUntilChanged()

    override suspend fun change(
        account: LibraryAccount,
        change: ChannelChange,
    ): ChangeResult {
        // "Done" also means "changed nothing", so a switch-on counts only for a channel known to be off before it.
        val wasOff = change is ChannelChange.SwitchOn && isOff(account, change.id)
        val result = attempt(account, change)
        if (wasOff && result == ChangeResult.Done && change is ChannelChange.SwitchOn) {
            switchOns.switchedOn(account, change.id)
        }
        return result
    }

    // Any failure other than cancellation (a store that throws, though none should) is Failed, and reported: the
    // service saves before it publishes, so nothing it has not saved is ever shown.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun attempt(
        account: LibraryAccount,
        change: ChannelChange,
    ): ChangeResult =
        try {
            if (!pro.pro.value && touchesBuiltIn(service.loaded(account)?.lineup?.channels, change)) {
                ChangeResult.Refused(ChangeRefusal.NeedsPro)
            } else {
                // Asked again in the lock (#1063): a refund that lands while the edit waits for it is not missed.
                val edited =
                    service.edit(account, change.toEdit(), librariesFor(change)) {
                        pro.pro.value || !touchesBuiltIn(it.channels, change)
                    }
                resultOf(edited)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            service.reportEvent(LineupEvent.EditFailed)
            ChangeResult.Failed
        }

    // True when the change touches a channel of [channels] that is not the viewer's own readable custom one (or is one
    // locked after a refund, [lockedCustoms]), or swaps with one. An unknown ID is left to the engine to refuse as
    // unknown. "Use my collections" touches no channel.
    private fun touchesBuiltIn(
        channels: List<LineupChannel>?,
        change: ChannelChange,
    ): Boolean {
        val touched =
            when (change) {
                is ChannelChange.SwitchOn -> listOf(change.id)
                is ChannelChange.SwitchOff -> listOf(change.id)
                is ChannelChange.SetNumber -> listOfNotNull(change.id, change.swapWith)
                is ChannelChange.ClearNumber -> listOfNotNull(change.id, change.swapWith)
                is ChannelChange.UseMyCollections -> emptyList()
            }
        // Fail closed: with no lineup to look at, a free viewer's change is gated.
        return when {
            touched.isEmpty() -> {
                false
            }

            channels == null -> {
                true
            }

            else -> {
                val locked = channels.lockedCustomIds()
                touched.any { id ->
                    channels.firstOrNull { it.id == id }?.let { !it.isViewerCustom() || id in locked } == true
                }
            }
        }
    }

    private fun isOff(
        account: LibraryAccount,
        id: ChannelId,
    ): Boolean {
        val state =
            service
                .lineup(account)
                .value
                ?.lineup
                ?.channels
                ?.firstOrNull { it.id == id }
                ?.state
        return state != null && state != ChannelState.On
    }

    // Only the household switch plans again, so only it reads the viewer's libraries; none known saves the edit alone.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun librariesFor(change: ChannelChange): Set<ItemId>? =
        if (change !is ChannelChange.UseMyCollections) {
            null
        } else {
            try {
                libraries()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                service.reportEvent(LineupEvent.ResetLibrariesUnavailable)
                null
            }
        }

    // A read only: nothing is cleared, so a glance, a crash or a power cut while the note shows loses nothing. A
    // lineup that may not be written shows none, since the viewer's dismissal could not be kept.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun peekMovedNotices(account: LibraryAccount): List<MovedChannel> =
        try {
            val lineup = service.loaded(account)?.takeIf { it.writable }?.lineup
            val byId = lineup?.channels?.associateBy { it.id }.orEmpty()
            val live =
                MovedNotice.live(lineup?.movedNotices.orEmpty(), byId.keys, MovedNotice.dayOf(service.nowMs()))
            live
                .mapNotNull { notice ->
                    byId[notice.id]?.let { MovedChannel(it.displayName(service.catalog), notice.from, notice.to) }
                }.sortedWith(compareBy({ it.to }, { it.name }))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            service.reportEvent(LineupEvent.AccessFailed)
            emptyList()
        }

    // One atomic edit clears them all. With none pending the check refuses, nothing is written, and that counts as
    // told. A failed or refused save, or a lineup that may not be written, is not: the note stays pending.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun acknowledgeMoved(account: LibraryAccount): Boolean =
        try {
            when (service.edit(account, LineupEdit.AcknowledgeMoved) { it.movedNotices.isNotEmpty() }) {
                is Saved.Ok, Saved.Denied -> true
                else -> false
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            service.reportEvent(LineupEvent.EditFailed)
            false
        }

    // A choice that cannot be read is an expected failure here, as is none chosen: nothing is written, and the caller
    // may try again. So is a failure of the plan or the save itself: it is reported (ResetFailed) and is
    // [ResetResult.Failed]. That "nothing changed" holds because of LineupService.reset's order: all that can throw
    // (the plan, the encoding, the store's save) comes before anything is published or forgotten, and what follows a
    // save that succeeded (forgetting the derived days, publishing) does not throw. A store whose save throws after
    // writing is the one gap: the file then holds the new lineup and memory the old, until the next load.
    // Only cancellation goes through.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun reset(account: LibraryAccount): ResetResult {
        if (!pro.pro.value) return ResetResult.NeedsPro
        val chosen =
            try {
                libraries()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                service.reportEvent(LineupEvent.ResetLibrariesUnavailable)
                null
            }
        return if (chosen.isNullOrEmpty()) ResetResult.LibrariesUnavailable else resetFrom(account, chosen)
    }

    // The service's own forget, for the viewer's explicit choice and free of Pro (a privacy action). A store that
    // throws is the same as one that could not remove the lineup: false. Only cancellation goes through.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun forget(account: LibraryAccount): Boolean =
        try {
            service.forget(account)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }

    // Only the service's call is guarded: the mapping of its result cannot fail.
    @Suppress("TooGenericExceptionCaught") // Any failure of the plan or the save: see [reset].
    private suspend fun resetFrom(
        account: LibraryAccount,
        chosen: Set<ItemId>,
    ): ResetResult {
        // Read before the reset: a refresh that lands in between only makes the answer Chosen (a list is awaited).
        val shown = service.lineup(account).value?.let { service.channels(account).first() }
        val saved =
            try {
                service.reset(account, chosen) { pro.pro.value }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                service.reportEvent(LineupEvent.ResetFailed)
                return ResetResult.Failed
            }
        return when (saved) {
            null -> ResetResult.NotEditable
            Saved.Failed -> ResetResult.SaveFailed
            ResetSaved.Unavailable -> ResetResult.LibrariesUnavailable
            Saved.Denied -> ResetResult.NeedsPro
            is Saved.Ok -> service.chosenOf(saved.value, account, shown)
        }
    }
}

// What a saved reset left: nothing on yet, the list the screen already had (no new one will follow), or a new one.
// The lists are compared, not the lineups: a reset also drops marks that no list shows.
private suspend fun LineupService.chosenOf(
    fresh: Lineup,
    account: LibraryAccount,
    shown: List<ChannelSummary>?,
): ResetResult =
    when {
        !fresh.hasOn() -> ResetResult.NotChosenYet
        channels(account).first() == shown -> ResetResult.ChosenUnchanged
        else -> ResetResult.Chosen
    }

private fun resultOf(saved: EditSaved<EditOutcome>?): ChangeResult =
    saved.mapped(
        done = { ChangeResult.Done },
        refused = { ChangeResult.Refused(it.toRefusal()) },
    ) {
        when (it) {
            Unsaved.NotEditable -> ChangeResult.NotEditable
            Unsaved.SaveFailed -> ChangeResult.SaveFailed
            Unsaved.Invalid -> ChangeResult.Refused(ChangeRefusal.Invalid)
            Unsaved.Denied -> ChangeResult.Refused(ChangeRefusal.NeedsPro)
        }
    }

private fun EditRefusal.toRefusal(): ChangeRefusal =
    when (this) {
        EditRefusal.UnknownChannel -> ChangeRefusal.UnknownChannel

        EditRefusal.NotSwitchable -> ChangeRefusal.NotSwitchable

        EditRefusal.OptInNotConfirmed -> ChangeRefusal.OptInNotConfirmed

        EditRefusal.LastOn -> ChangeRefusal.LastOn

        EditRefusal.NoFreeNumber -> ChangeRefusal.NoFreeNumber

        EditRefusal.OutOfRange -> ChangeRefusal.OutOfRange

        EditRefusal.KidsBandOnly -> ChangeRefusal.KidsBandOnly

        is EditRefusal.BelowBand -> ChangeRefusal.BelowBand(BandNeeded.of(needs))

        is EditRefusal.NumberTaken -> ChangeRefusal.NumberTaken(holder)

        // The custom-channel edits are not reachable from a ChannelChange.
        EditRefusal.NotCustom,
        EditRefusal.NotShuffle,
        EditRefusal.IdTaken,
        EditRefusal.CustomLimit,
        is EditRefusal.OutsideBand,
        -> ChangeRefusal.Invalid
    }

private fun Lineup.hasOn() = channels.any { it.state == ChannelState.On }

private fun ChannelChange.toEdit(): LineupEdit =
    when (this) {
        is ChannelChange.SwitchOn -> LineupEdit.SwitchOn(id, confirmedOptIn)
        is ChannelChange.SwitchOff -> LineupEdit.SwitchOff(id)
        is ChannelChange.SetNumber -> LineupEdit.SetNumber(id, number, swapWith)
        is ChannelChange.ClearNumber -> LineupEdit.ClearNumber(id, swapWith)
        is ChannelChange.UseMyCollections -> LineupEdit.UseMyCollections(on)
    }

/** Why an edit through the service was not applied and not refused by the engine either. */
internal enum class Unsaved { NotEditable, SaveFailed, Invalid, Denied }

/**
 * What came of an edit through [LineupService.edit], in the caller's own words: [done] when it was applied (or changed
 * nothing), [refused] with the engine's reason, [other] when it was not made for any other reason. The one mapping of
 * `Saved`, shared by the channel and the builder managers.
 */
internal inline fun <R> EditSaved<EditOutcome>?.mapped(
    done: () -> R,
    refused: (EditRefusal) -> R,
    other: (Unsaved) -> R,
): R =
    when (this) {
        null -> {
            other(Unsaved.NotEditable)
        }

        Saved.Failed -> {
            other(Unsaved.SaveFailed)
        }

        EditSaved.Invalid -> {
            other(Unsaved.Invalid)
        }

        Saved.Denied -> {
            other(Unsaved.Denied)
        }

        is Saved.Ok -> {
            when (val outcome = value) {
                is EditOutcome.Applied -> done()
                is EditOutcome.Refused -> refused(outcome.refusal)
            }
        }
    }

private const val ACCESS_RETRIES = 2L
private const val ACCESS_RETRY_MS = 1_000L
