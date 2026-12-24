// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.selection

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.FirstSync
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.SelectionStore
import tv.stationbreak.core.domain.SelectionWriter
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.StayCurrentRequests
import tv.stationbreak.core.domain.lineup.BuiltInScheduleSource
import tv.stationbreak.core.domain.lineup.LineupService
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import tv.stationbreak.core.domain.lineup.TodayRebuild
import tv.stationbreak.core.domain.lineup.repair.TodayRepairer
import tv.stationbreak.core.domain.lineup.repair.refuseInTurn
import tv.stationbreak.core.domain.selection.SelectionAllocation.Allocated
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.Session
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.TimeSource

/** What the selection reports, by name only: never an ID, a name or a count that could tell one. */
enum class SelectionEvent {
    /** The resume at start failed; the next operation puts the library cache in line first. */
    SelectionResumeFailed,

    /** A cache write failed after the selection was saved: the next operation puts the cache in line first. */
    RoomBehind,

    /** An add whose read was never proven to end was set back to be read again. */
    UnprovenReverted,

    /** No account is active in the library cache, so nothing was stored (a sign-in activates it, as a restore does). */
    NoActiveAccount,

    /** A stored choice is another account's (a sign-in's clear failed): it is not changed, followed or reconciled. */
    ForeignChoice,

    /** The choice could not be dropped (a sign-in or a switch of user goes on; the picker's Done clears again). */
    ClearFailed,

    /** A row the cache would refuse a new stamp was held first, then stamped. */
    HeldBeforeStamp,

    /** A step after a committed setup save failed (the add pass's restart, or the first sync's request). */
    SetupFollowUpFailed,

    /** The seq could not be raised above the cache's stamps at start; the next operation's floor covers it. */
    RaiseSkipped,

    /** The add pass could not be asked for after a committed write (the write stands; the next start asks again). */
    RestartFailed,

    /**
     * A listing was answered, but following it failed part way: what it noted before the failure stands (the listed
     * libraries may have been noted), and the rest was not done. The next listing is followed again.
     */
    ListingFollowFailed,
}

/**
 * The re-entry marker of the selection (spec 26, Part 4 §2): set while [LibrarySelection]'s lock is held, so a call of
 * the selection from inside it fails at once with [IllegalStateException] instead of waiting on itself.
 */
internal object InSelection : CoroutineContext.Element, CoroutineContext.Key<InSelection> {
    override val key: CoroutineContext.Key<*> get() = this
}

/**
 * The one writer of the library selection (spec 26, Part 4 §2): a change after setup, the setup itself, the landing of
 * an add, the following of the server's listing, the expiry of holds, the first sync's library set and the resume at
 * start. Each writes
 * its stores in one order, the repair record first, then the settings (the truth), then the library cache, and runs
 * to its end once it has started (a caller that goes away does not stop it).
 *
 * - **One at a time.** Every operation but [resumeAtStart] first waits for the resume ([await]), then takes the
 *   selection's lock. The lock comes before the repairer's turn, so a call from inside either fails at once
 *   ([InSelection], and the repairer's own marker). A cache write that failed after a committed save is reported and
 *   put right by the next operation, before it does anything else.
 * - **The seq.** Every seq is allocated by the repairer, floored one above the highest add stamp the cache holds, read
 *   under the lock each time, so no seq ever equals a stamp left in the cache. Before any lineup exists there is no
 *   record to repair, and a change is a plain save (one above the stored seq and that floor). [selectionChanges] is
 *   the stored seq, published only once the save that moved it (and the cache write after it) is done.
 * - **The stamps.** A library ticked is added with the change's seq as its stamp; it is chosen only once its read has
 *   ended and [passLanded] saves it. A chosen library never keeps a stamp: a proven one is landed, an unproven one is
 *   set back to be read again with no stamp ([LibraryRepository.revertUnproven]), and stay current is asked to run.
 * - **The holds.** A library leaving the cache is held while a programme of it is pinned on air (the repairer's
 *   `heldPins`), never for less than the hold its row already has.
 *
 * Its callers see it through narrow ports: the guide and live through [LibrarySelectionView], the Libraries screen
 * through [LibraryChoices], setup through [LibrarySetup], the add pass through [AddLandings], the first sync through
 * [FirstSyncLibraries], stay current through [ServerListings] and [HoldExpiry], and the app start through
 * [SelectionResume]. Its writes reach the settings through [SelectionWriter] ([store]) alone. [resumed] is the
 * gate the app binds as [SelectionReady]: the resume opens it, and the selection waits on it; the selection is not a
 * [SelectionReady] itself, so nothing that waits can open it.
 *
 * Its work is split across internal collaborators it builds, each run only under its lock and taking none of its
 * own: [SelectionOwnership] (whose a choice is, and what is published), [SelectionAllocation] (the seq and the
 * settings writes), [SelectionCache] (the cache's library rows), [SelectionReconciler] (the resume, the catch-up and
 * the steps after a save) and [SelectionFollower] (the server's listing). It keeps the lock, the re-entry marker and
 * the ports.
 */
@Suppress("LongParameterList", "TooManyFunctions") // The stores and ports it writes, one for one; one per step.
class LibrarySelection(
    private val store: SelectionStore,
    private val library: LibraryRepository,
    private val server: MediaServer,
    private val session: () -> Session?,
    repairer: TodayRepairer,
    service: LineupService,
    private val source: BuiltInScheduleSource,
    private val passes: LibraryPasses,
    private val firstSync: FirstSync,
    stayCurrent: StayCurrentRequests,
    private val resumed: ResumeGate,
    config: SelectionConfig = SelectionConfig(),
    clock: Clock = Clock.System,
    private val resumeTook: (Long) -> Unit = {},
    private val changeTook: (ChangeTiming) -> Unit = {},
    private val ticks: TimeSource = TimeSource.Monotonic,
    // Where a listing is followed, off the caller's path.
    private val followScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val report: (SelectionEvent) -> Unit = {},
) : LibraryChoices,
    LibrarySetup,
    AddLandings,
    FirstSyncLibraries,
    ServerListings,
    HoldExpiry,
    SelectionResume,
    TodayRebuild {
    private val mutex = Mutex()
    private val ownership = SelectionOwnership(library)
    private val allocation = SelectionAllocation(store, library, repairer, service, clock)
    private val cache = SelectionCache(library, repairer, stayCurrent, clock, report)
    private val reconciler =
        SelectionReconciler(store, library, passes, firstSync, ownership, allocation, cache, report)
    private val follower = SelectionFollower(config, clock, ownership, allocation, reconciler)

    override val selection: StateFlow<ChoiceView?> = ownership.selection

    /**
     * The seq of the stored selection (D14, level-based): it moves with every save that changes what plays, and only
     * once that save (and its cache write) is done. The lineup refresher follows it.
     */
    val selectionChanges: StateFlow<Long> = ownership.selectionChanges

    // --- Entry ------------------------------------------------------------------------------------------------------

    // Refused from inside a repairer turn or this lock; waits for the resume; then under the lock, to its end, with
    // the cache put in line first when an earlier write left it behind.
    // [fromAddPass]: the add pass is the caller, inside its own worker, so the catch-up does not ask for the add pass
    // (that would replace the very worker that called): the worker reads the adds again itself.
    private suspend fun <T> locked(
        catchUpFirst: Boolean = true,
        fromAddPass: Boolean = false,
        block: suspend () -> T,
    ): T {
        refuseReentry()
        resumed.await()
        return mutex.withLock {
            withContext(NonCancellable + InSelection) {
                if (catchUpFirst && cache.cacheBehind) reconciler.catchUp(restartPasses = !fromAddPass)
                block()
            }
        }
    }

    private suspend fun refuseReentry() {
        refuseInTurn()
        check(currentCoroutineContext()[InSelection] == null) { "Entered from inside the selection's own lock" }
    }

    private suspend fun activeAccount(): LibraryAccount? = ownership.activeAccount()

    // The active account, or null reported: a change or a setup with none stores nothing.
    private suspend fun activeAccountOrReport(): LibraryAccount? =
        activeAccount().also { if (it == null) report(SelectionEvent.NoActiveAccount) }

    // --- LibraryChoices ---------------------------------------------------------------------------------------------

    // Answers as soon as the server does, with the stored choice read without the lock: a change may hold the lock
    // for long on a slow TV, and the screen must not wait for it. The listing is followed afterwards ([follow]).
    override suspend fun listing(): LibraryListing {
        refuseReentry()
        val held = session() ?: return LibraryListing.NotSignedIn(selection.value)
        val listed = server.libraries(held)
        val account = LibraryAccount(held.server.id, held.userId)
        follow(account, listed)
        return when (listed) {
            is ServerResult.Success -> LibraryListing.Listed(listed.value, selection.value, account)
            is ServerResult.Failure -> LibraryListing.Unavailable(listed.error, selection.value)
        }
    }

    // The follows that may still run, each until it ends. Under [follows]' own lock.
    private val follows = HashSet<Job>()

    // Follows [listed] on [followScope], under the lock as [followServer] always is, when it has work for the lock (a
    // listing that failed or listed nothing changes nothing). It is started undispatched, so once the resume has run
    // it queues on the lock before the listing returns: an operation asked for after the listing (the lock is fair)
    // runs after it, as when the listing was followed in place. One that fails is reported; the listing has answered.
    // Undispatched, its body runs on the caller's thread (Main, for the screen) until it first really suspends: the
    // wait for the lock if that is contended, otherwise the first store or Room call (an open gate and an uncontended
    // mutex do not suspend, and withContext(NonCancellable + InSelection) keeps the thread). A follow queued behind a
    // slow change runs on a listing that is old by the time it gets the lock: [followServer] checks the account and
    // the choice's ownership again under the lock, so an old listing never writes for another account's choice.
    @Suppress("TooGenericExceptionCaught") // Whatever the follow throws, the listing stands.
    private fun follow(
        account: LibraryAccount,
        listed: ServerResult<List<Library>>,
    ) {
        if ((listed as? ServerResult.Success)?.value.isNullOrEmpty()) return
        val job =
            followScope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    followServer(account, listed)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    report(SelectionEvent.ListingFollowFailed)
                }
            }
        synchronized(follows) { follows += job }
        // Registered after it is added: one already ended is taken out at once.
        job.invokeOnCompletion { synchronized(follows) { follows -= job } }
    }

    // Every follow that may still run, whatever order they reach the lock in.
    override suspend fun followed() {
        synchronized(follows) { follows.toList() }.joinAll()
    }

    // Its time, by step, is reported however it ends ([changeTook]).
    override suspend fun change(ticked: Set<ItemId>): ChangeResult {
        val steps = ChangeSteps(ticks)
        try {
            return locked {
                steps.locked()
                val account = activeAccountOrReport() ?: return@locked ChangeResult.Failed
                // Stale (the lineup or its repairs moved while the repair ran): once more, from a fresh read.
                changeOnce(account, ticked, steps) ?: changeOnce(account, ticked, steps) ?: ChangeResult.Failed
            }
        } finally {
            changeTook(steps.timing())
        }
    }

    // One attempt at a change; null when it was stale.
    @Suppress("ReturnCount") // Each early return is a reason nothing is stored.
    private suspend fun changeOnce(
        account: LibraryAccount,
        ticked: Set<ItemId>,
        steps: ChangeSteps,
    ): ChangeResult? {
        val stored = store.loadSelection() ?: return ChangeResult.Failed
        // Another account's choice (a sign-in whose clear failed) is not this account's to change.
        if (!ownership.owns(account, stored)) return ChangeResult.Failed.also { report(SelectionEvent.ForeignChoice) }
        val chosen = stored.chosen intersect ticked
        if (chosen.isEmpty()) return ChangeResult.LastLibrary
        val kept = stored.adding.filterKeys { it in ticked }
        val added = ticked - stored.chosen - stored.adding.keys
        if (added.isNotEmpty() && !follower.lists(added)) return ChangeResult.NotListed
        if (chosen == stored.chosen && kept == stored.adding && added.isEmpty()) return ChangeResult.Saved
        val next = { seq: Long ->
            stored.copy(chosen = chosen, seq = seq, adding = kept + added.associateWith { seq }).withMissingKept()
        }
        // Today's repair only when a chosen library goes; an add or a dropped add changes no programme on air.
        val repaired = chosen.takeIf { it != stored.chosen }
        val saved =
            when (
                val outcome =
                    steps.allocating { allocation.allocate(account, stored, repaired, next, steps) }
            ) {
                Allocated.Stale -> return null
                is Allocated.Failed -> return ChangeResult.Failed
                is Allocated.Saved -> next(outcome.seq)
            }
        steps.caching { reconciler.afterSave(account, stored, saved) }
        return ChangeResult.Saved
    }

    // The explicit rebuild of the rest of today (#1634): the stored selection saved again under the next seq, with
    // today's tails laid out again for the household's list (ADR-0025 trigger e). It takes this lock as a change does,
    // and the refresher follows the seq as for a change, so the check for lost and removed blocks runs after it.
    override suspend fun rebuildRestOfToday(): RebuildOutcome =
        locked {
            val account = activeAccountOrReport() ?: return@locked RebuildOutcome.Unavailable
            // Stale (the lineup or its repairs moved while the repair ran): once more, from a fresh read.
            rebuildOnce(account) ?: rebuildOnce(account) ?: RebuildOutcome.Failed
        }

    // One attempt at a rebuild; null when it was stale.
    private suspend fun rebuildOnce(account: LibraryAccount): RebuildOutcome? {
        val stored = store.loadSelection()
        // No choice, or another account's (a sign-in whose clear failed): not this account's to rebuild from.
        if (stored == null || !ownership.owns(account, stored)) {
            return RebuildOutcome.Unavailable.also { if (stored != null) report(SelectionEvent.ForeignChoice) }
        }
        val next = { seq: Long -> stored.copy(seq = seq) }
        return when (val outcome = allocation.rebuild(account, next)) {
            null -> {
                RebuildOutcome.NoLineup
            }

            Allocated.Stale -> {
                null
            }

            is Allocated.Failed -> {
                RebuildOutcome.Failed
            }

            is Allocated.Saved -> {
                reconciler.afterSave(account, stored, next(outcome.seq))
                RebuildOutcome.Done
            }
        }
    }

    // --- LibrarySetup -----------------------------------------------------------------------------------------------

    // No catch-up first: a choice still stored may be the last account's, and must not reach this one's cache.
    @Suppress("ReturnCount") // Each early return is a reason nothing is stored.
    override suspend fun choose(ids: Set<ItemId>): SetupResult =
        locked(catchUpFirst = false) {
            if (ids.isEmpty()) return@locked SetupResult.Failed
            val account = activeAccountOrReport() ?: return@locked SetupResult.Failed
            val held = store.loadSelection()
            if (held != null) {
                // A setup follows a clear (every sign-in path clears first): it never writes over this account's
                // choice; one still stored is a clear that failed, and the caller clears again and asks once more.
                if (ownership.owns(account, held)) return@locked SetupResult.ChoiceStillStored
                // Another account's choice (its clear failed before this sign-in): not this one's, so it goes here.
                if (!store.clearLibraries()) {
                    report(SelectionEvent.ClearFailed)
                    return@locked SetupResult.Failed
                }
            }
            // A listing of the last account's server says nothing about this choice.
            follower.forget()
            if (!allocation.reset(account, ids)) return@locked SetupResult.Failed
            // An add under way was of the old choice. The save has committed: what follows cannot fail the setup.
            if (held?.adding.orEmpty().isNotEmpty()) {
                reconciler.followUp(SelectionEvent.SetupFollowUpFailed) { passes.restart() }
            }
            cache.guarded {
                cache.branches(account, ids, library.storedLibraries(account))
                // The cache follows the new choice now, not only when the first sync reads its set: a stay-current
                // pass before that run meets every chosen library's row, and none of a library the setup dropped.
                val saved = store.loadSelection()?.takeIf { ownership.owns(account, it) }
                if (saved != null) {
                    cache.applyToCache(account, saved, library.storedLibraries(account))
                } else {
                    // The save committed, but the read for its cache write gave nothing: the next operation catches up.
                    cache.markBehind()
                    report(SelectionEvent.RoomBehind)
                }
            }
            // The first sync reads the new libraries, replacing any run still going: one running now read the choice
            // this setup replaced (Task 4.4b, R1). On the same account, its first sync long finished, nothing else
            // would read them. Queued after the save, under this lock, so its library set is the new choice's.
            reconciler.followUp(SelectionEvent.SetupFollowUpFailed) { firstSync.retry() }
            ownership.publishOwned(store.loadSelection())
            SetupResult.Saved
        }

    // No catch-up first: by now the next account may be the active one, and the old account's selection must not
    // be written to its cache.
    override suspend fun clear(): Boolean =
        locked(catchUpFirst = false) {
            follower.forget()
            val adding = store.loadSelection()?.adding.orEmpty()
            val cleared = store.clearLibraries()
            // The caller goes on (a sign-in, a switch of user); the picker's Done clears again before its setup.
            if (!cleared) report(SelectionEvent.ClearFailed)
            // Only an add under way has a worker to stop.
            if (adding.isNotEmpty()) reconciler.restartPasses()
            ownership.publishOwned(store.loadSelection())
            cleared
        }

    // --- The add pass -----------------------------------------------------------------------------------------------

    /**
     * Lands the add of [id] under [stamp] once its read has ended and proved it (the add pass calls it): the library
     * is saved as chosen under a new seq, with the repair of today that the change makes, then landed in the cache,
     * then published. While the selection is gone, the landed library becomes the whole choice, and the gone ones
     * leave the cache (held while a programme of theirs is on air).
     */
    override suspend fun passLanded(
        account: LibraryAccount,
        id: ItemId,
        stamp: Long,
    ): LandResult =
        locked(fromAddPass = true) {
            if (activeAccount() != account) return@locked LandResult.NotCurrent
            landOnce(account, id, stamp) ?: landOnce(account, id, stamp) ?: LandResult.Retry
        }

    @Suppress("ReturnCount") // Each early return is a reason nothing is landed.
    private suspend fun landOnce(
        account: LibraryAccount,
        id: ItemId,
        stamp: Long,
    ): LandResult? {
        val stored = store.loadSelection() ?: return LandResult.NotCurrent
        if (stored.adding[id] != stamp || !ownership.owns(account, stored)) return LandResult.NotCurrent
        val row = library.storedLibraries(account).firstOrNull { it.id == id }
        // The walk's proof is the cache's: without it the read did not end, and the library is not chosen yet.
        if (row?.addStamp != stamp || row.walkedStamp != stamp) return LandResult.Unproven
        val after = if (stored.gone) setOf(id) else stored.chosen + id
        val next = { seq: Long ->
            stored.copy(chosen = after, seq = seq, adding = stored.adding - id, gone = false).withMissingKept()
        }
        // The repair reads the libraries afresh: no shared snapshot may still leave the added one out.
        source.evictSnapshotsNaming(account, id)
        val saved =
            when (val outcome = allocation.allocate(account, stored, after, next)) {
                Allocated.Stale -> return null
                is Allocated.Failed -> return if (outcome.terminal) LandResult.Failed else LandResult.Retry
                is Allocated.Saved -> next(outcome.seq)
            }
        cache.guarded {
            if (!library.landAdd(account, id, stamp)) {
                // Lost a race in the cache: branch it again, so a chosen library never keeps a stamp.
                cache.branches(account, setOf(id), library.storedLibraries(account))
            }
            if (stored.gone) cache.applyToCache(account, saved, library.storedLibraries(account))
        }
        ownership.publish(saved)
        return LandResult.Landed
    }

    /**
     * The library set of the first sync (it replaces the engine's own write): under the lock, the chosen libraries
     * are branched (a stamped one landed or set back), and the cache keeps the chosen and the adding libraries, each
     * add with its stamp. The result is the chosen libraries, which the first sync reads. The lock is held only for
     * this, never for the sync.
     */
    override suspend fun firstSyncLibraries(account: LibraryAccount): Set<ItemId> =
        locked {
            val stored = store.loadSelection()?.takeIf { ownership.owns(account, it) } ?: return@locked emptySet()
            cache.branches(account, stored.chosen, library.storedLibraries(account))
            cache.applyToCache(account, stored, library.storedLibraries(account))
            stored.chosen
        }

    /**
     * The libraries being added for [account], each with its stamp: empty when [account] is not the active account or
     * the stored choice is not its own. The add pass reads its work from this alone.
     */
    override suspend fun pendingAdds(account: LibraryAccount): Map<ItemId, Long> =
        locked(fromAddPass = true) {
            if (activeAccount() != account) return@locked emptyMap()
            store
                .loadSelection()
                ?.takeIf { ownership.owns(account, it) }
                ?.adding
                .orEmpty()
        }

    /**
     * Puts the library cache in line with the stored selection (the add pass calls it after a refused write). It does
     * not ask for the add pass: the caller is that pass, which reads the adds again itself.
     */
    override suspend fun reconcile() {
        locked(catchUpFirst = false, fromAddPass = true) { reconciler.catchUp(restartPasses = false) }
    }

    /**
     * The add pass gave up the add of [id] under [stamp] for this run of the app: published as stalled while that
     * stamp is still the stored one. Another account's, or an older stamp, changes nothing. Nothing is stored.
     */
    override suspend fun addGivenUp(
        account: LibraryAccount,
        id: ItemId,
        stamp: Long,
    ) {
        locked(catchUpFirst = false, fromAddPass = true) {
            if (activeAccount() != account) return@locked
            ownership.giveUp(account, id, stamp)
            ownership.publishOwned(store.loadSelection(), account)
        }
    }

    // --- The server's listing ---------------------------------------------------------------------------------------

    /**
     * Follows one listing of the server's libraries (the two-read rule). A failed listing, an empty one, and one of an
     * account that is not the signed-in one change nothing. Otherwise it counts: a chosen or adding library it lacks
     * has its first miss noted, and one it lists has it cleared. A library is confirmed missing when a later counted
     * listing lacks it too, at least [SelectionConfig.missingConfirmAfter] after the first miss: an add leaves the
     * adds, and a chosen library is unticked, unless that would leave none, when the selection is gone instead (the
     * choice, the cache and the holds kept). A listed chosen library ends gone.
     */
    override suspend fun followServer(
        account: LibraryAccount,
        listed: ServerResult<List<Library>>,
    ) {
        val libraries = (listed as? ServerResult.Success)?.value ?: return
        // An empty listing while libraries are chosen is more likely a server fault: it does not count.
        if (libraries.isEmpty()) return
        locked {
            if (activeAccount() == account) {
                val ids = libraries.mapTo(HashSet()) { it.id }
                follower.listed(ids)
                // Another account's choice is not followed for this one.
                store.loadSelection()?.takeIf { ownership.owns(account, it) }?.let {
                    follower.follow(account, it, ids, libraries.renames())
                }
            }
        }
    }

    // --- Hold expiry ------------------------------------------------------------------------------------------------

    /**
     * Expires [account]'s holds that have ended (D12; stay current asks after a run whose incremental pass completed):
     * the cache is written from the stored selection with no new hold, so a held library whose hold lies behind now
     * leaves through the same move code as an untick, and one still ahead stays. Nothing is written when no row is
     * held, when [account] is not the signed-in one, when the stored choice is not its own, or when the cache is still
     * behind after the catch-up (a write that asks for no hold must not delete a library whose untick never reached
     * the cache, D1). A failed write is reported and leaves the cache behind for the next operation.
     */
    override suspend fun expireHolds(account: LibraryAccount) {
        locked {
            // The catch-up first (in [locked]) failed: the cache may hold an untick owed a hold. The next one retries.
            if (cache.cacheBehind) return@locked
            if (activeAccount() != account) return@locked
            val stored = store.loadSelection()?.takeIf { ownership.owns(account, it) } ?: return@locked
            cache.guarded {
                val rows = library.storedLibraries(account)
                if (rows.any { it.heldUntilMs != null }) cache.applyToCache(account, stored, rows, pins = false)
            }
        }
    }

    // --- Resume -----------------------------------------------------------------------------------------------------

    /**
     * Run once at start, before any other operation (each waits for the gate it opens): warms the stored selection,
     * raises its seq above the cache's stamps, and puts the cache in line with it, which repairs whatever a crash left
     * between a save and its cache write. It always opens [resumed], however it ends; a failure is reported, and the
     * next operation then puts the cache in line first. A call from inside the selection is thrown as it is.
     */
    @Suppress("TooGenericExceptionCaught") // Whatever fails, the resume completes and the next operation catches up.
    override suspend fun resumeAtStart() {
        // A call from inside the selection is a bug, not a failed resume: it is thrown as it is.
        refuseReentry()
        val began = ticks.markNow()
        try {
            mutex.withLock {
                withContext(NonCancellable + InSelection) { reconciler.resume() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            cache.markBehind()
            report(SelectionEvent.SelectionResumeFailed)
        } finally {
            resumed.open()
            resumeTook(began.elapsedNow().inWholeMilliseconds)
        }
    }
}
