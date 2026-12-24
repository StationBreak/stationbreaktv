// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.model.ItemId
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Instant

/**
 * Keeps the active account's lineup up to date (spec 12) without wasted work. The lineup is **behind** when it is
 * absent, not yet finalised, planned from an older catalog than this app's, planned from a different set of libraries
 * than the user has chosen now, or planned from an older content generation than the library holds now
 * ([LibraryRepository.contentGeneration], durable, so a change that landed before a process died still counts).
 * [LineupService.refresh] runs
 * - at start, when the lineup is behind;
 * - when the last successful sync time advances (the items are in), if the lineup is behind. A failed or running sync
 *   moves no time;
 * - when [LibraryRepository.collectionPassCompleted] shows a pass (the collections are in), if the lineup is behind or
 *   has taken in no pass yet.
 *
 * So a restart with nothing changed refreshes nothing, whatever the launch sync did: a sync or a collection pass that
 * wrote nothing leaves the generation where it was, and the pass signal's replay of the latest pass is compared with
 * the pass stored with the lineup ([RefreshMeta.collectionPassActedOn]). A pass that is new to the lineup but changes
 * nothing is recorded without planning ([LineupService.notePass]), so the next start does not find it new either.
 * Every refresh stores the generation and the pass it read before it, so a start refresh and the pass signal that
 * follows it are one refresh.
 *
 * A refresh that throws is reported ([LineupEvent.RefreshFailed]) and stores nothing, so the lineup stays behind and
 * the refresh is tried again by the next trigger of any kind, and at the next start, for as long as the generation (or
 * the other reason) still differs. There is no timer of its own: with no further trigger it waits for the next one.
 *
 * A first lineup that cannot get its collections is not left empty: once the library reports that collection passes
 * keep ending without completing ([LibraryRepository.failedCollectionPasses], two or more), the next refresh plans
 * without them (see [LineupService.refresh]), for an unfinalised lineup and for a finalised one waiting on a newer
 * catalog. Either is behind, so any trigger, or the next start, makes that refresh.
 *
 * While a sync run is writing the library ([sync]) the triggers its own writes cause, a success and a pass, are held:
 * one run moves the last success, completes a collection pass and may write again after both (the studios re-read), so
 * acting on each would plan the lineup two or three times for one run, and still miss its last writes (#434). When the
 * writing ends, one check asks what a success and a pass would have asked together: refresh if the lineup is behind or
 * has taken in no pass yet, otherwise record a new pass. The start check is not held: a lineup already behind when the
 * process starts (an earlier process died before its end-of-run refresh) is refreshed at once, as before, and the end
 * check then finds it current unless the run wrote more. A run that never ends (the process dies) leaves nothing
 * undone: the generation is durable, so the next start sees it.
 *
 * A household change (spec 23, "Use my collections") also leaves the lineup behind once its boundary has passed
 * ([RefreshMeta.replanFromMs]), so a starter whose switch-on waited for the boundary is planned in with no library
 * change. The background roll that tidies a past boundary signals the refresher ([LineupService.replanRequests]).
 *
 * Once each check after a run's writing ends, whatever it did (a refresh, a recorded pass or nothing), [afterSync] runs
 * (spec 26: the repair of today's blocks whose item left the library). It also runs once after the start check, for
 * each account followed, whether that check refreshed or found the lineup current (the lost-block check is held in
 * memory only, so a new process checks once; ADR-0025 §4); when a sync run is writing at that start, the check is owed
 * and made by the first later trigger that finds no run writing (normally that run's end), so it is made once. If the
 * run's end source itself fails and is listened to again, an end that came during its wait is seen then. A source
 * listened to again (it fails alone) does not ask the start check again. It runs when no libraries are chosen too, and
 * only while the account is still the active one. One that throws is reported ([LineupEvent.AfterSyncFailed]) and
 * changes nothing else.
 *
 * A change of the household's list ([householdChanges]: a hide, a move or an explicit mark, #1611) refreshes if the
 * lineup is behind and then runs [afterSync] too, so what the parent took out leaves the rest of today now and not at
 * the next day. It is held to a run's end while a sync writes, by the start check's rule.
 *
 * Refreshes run one at a time: one collector handles every trigger in turn. A refresh that throws never stops later
 * ones or reaches the app scope. A trigger source that itself fails is reported the same way and listened to again
 * after a wait that starts at one second and doubles up to five minutes. Nothing runs while nobody is signed in or no
 * libraries are chosen ([libraries] gives null or none).
 *
 * The account is [LibraryRepository.activeAccount], the one the sync uses; [libraries] reads the user's playable
 * libraries each time it is asked, so a changed choice is seen by the next trigger.
 *
 * A saved change of the choice is a trigger of its own (spec 26 Part 4, D14): each value of [selectionChanges]
 * refreshes if the lineup is behind, then runs [afterSync], held to a run's end while a sync writes, by the start
 * check's rule (one check made then covers both), and judged after the refresh, so a run that began during it keeps
 * the check for its end. [selectionChanges] is the selection's seq, a state: the seq as the account's follow began is
 * no change, and a source listened to again (after a failure) gives the newest seq, so a change made meanwhile is
 * still seen. One change waits at most: changes that arrive while one is handled make one more, never one each.
 */
@Suppress("LongParameterList") // The ports it listens to and acts through, each with its own meaning.
class LineupRefresher(
    private val service: LineupService,
    private val library: LibraryRepository,
    private val libraries: suspend () -> Set<ItemId>?,
    private val sync: SyncActivity,
    private val selectionChanges: StateFlow<Long>,
    private val initialBackoffMs: Long = INITIAL_BACKOFF_MS,
    private val afterSync: suspend (LibraryAccount) -> Unit = {},
    // The account whose choice the libraries are, or null when not known (an older build's record): see
    // [SavedSelection.owner]. A selection owned by another account than the one refreshed is not refreshed from (#305).
    private val selectionOwner: suspend () -> LibraryAccount? = { null },
    // The accounts whose household list was changed (#991): the day build keys on it, so the lineup is behind then, and
    // what the change took out is still in today's schedule until [afterSync] has run.
    private val householdChanges: Flow<LibraryAccount> = emptyFlow(),
    private val report: (LineupEvent) -> Unit,
) {
    private var started: Job? = null

    /**
     * Starts listening in [scope]. A second call does nothing: [started] is never cleared, so this is one-shot, meant
     * for an app-scoped singleton.
     */
    @Suppress("TooGenericExceptionCaught") // Whatever a refresh throws is reported, never allowed to reach the scope.
    @Synchronized
    fun start(scope: CoroutineScope) {
        if (started != null) return
        started =
            scope.launch {
                try {
                    library
                        .activeAccount()
                        .distinctUntilChanged()
                        .collectLatest { account -> if (account != null) follow(account) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // The saved library itself failed to answer: nothing to listen to now. The next app start retries.
                    report(LineupEvent.RefreshFailed)
                }
            }
    }

    /**
     * Plans the active account's lineup now, whatever the lineup's state, and builds today's schedule again for every
     * channel (#812): the work the 06:00 boundary makes, without waiting for it and without the checks that make a
     * current lineup a no-op ([LineupService.rebuildToday]). The plan applies from the start of today.
     * Only the debug and benchmark builds call it. The viewer's edits are kept. Runs under the account's lock, so it
     * waits for a refresh in hand and is not mixed with it. A failure is thrown to the caller, who reports it; nothing
     * is stored then.
     */
    @Suppress("ReturnCount") // Each early return is a reason there is nothing to do.
    suspend fun rebuildToday(): RebuildTodayResult {
        val account = library.activeAccount().first() ?: return RebuildTodayResult.NoAccount
        val chosen = libraries()?.takeIf { it.isNotEmpty() } ?: return RebuildTodayResult.NoLibraries
        // The choice is the active account's: the same check a refresh makes (#305).
        if (selectionOwner()?.let { it != account } == true) return RebuildTodayResult.NoLibraries
        return if (service.rebuildToday(account, chosen)) RebuildTodayResult.Done else RebuildTodayResult.NoLineup
    }

    private suspend fun follow(account: LibraryAccount) {
        // The start check always says what it found, so the check after it runs once whatever it was.
        val start =
            flow {
                emit(if (isStale(account)) Trigger.Start else Trigger.StartCurrent)
            }
        val passes =
            library
                .collectionPassCompleted(account)
                .filterNotNull()
                .distinctUntilChanged()
                .map { Trigger.Pass }
        // The success the follow began with is where the sync stands, not news: the start check and the pass signal
        // cover it. It is read before any trigger is listened to, so a success that lands before this listener has
        // subscribed is still news (#891: `drop(1)` took the first value seen as the baseline, and lost a success that
        // came first on a busy machine).
        val successes =
            library
                .status(account)
                .map { it.lastSuccess }
                .successesAfter(AtomicReference(library.lastSuccessOrNull(account)))
                .map { Trigger.Success }
        // A run that ends: the first value of the follow is where things stand, so only a change to "not running" is
        // news. The last state seen is kept outside the flow, so this source listened to again after its own failure
        // compares its first value with it: a run that was writing when it failed and ended in the wait is seen to end.
        // A run that starts and ends wholly inside that wait, or between two values the collector sees, is not seen
        // (the signal is a state); the check owed then waits for the next trigger of any kind.
        val runEnds =
            sync
                .writing()
                .runEndsAfter(AtomicReference<Boolean?>(null))
                .map { Trigger.SyncEnded }
        // A household change reached its boundary (said by the background roll): the lineup is behind then.
        val replans = service.replanRequests.filter { it == account }.map { Trigger.Replan }
        // A hide or a move of this household (#991) moved the generation the days are keyed on: behind, as a replan
        // is, and what it took out is still in today's days, so the check after it is owed.
        val household = householdChanges.filter { it == account }.map { Trigger.Household }
        // The selection's seq as this follow began counts as seen: only a later, different value is a change.
        val owed = Owed(selectionChanges.value)
        // A state: listened to again after a failure, it gives its newest value, so no change is lost (D14).
        val selections = selectionChanges.map { Trigger.Selection }
        // Each source is listened to again alone (#651): one that fails waits and resubscribes by itself, so the others
        // keep listening, and a run's end or a replan that comes while it waits is not lost with the merge.
        listOf(start, passes, successes, runEnds, replans, household, selections)
            .map { it.retriedAlone(initialBackoffMs, report) }
            .merge()
            // The triggers are handed over through a buffer, so a trigger source that fails (and is listened to again)
            // never cancels the check in hand: that check runs on in the collector, and its triggers after it.
            .buffer()
            .collect { trigger ->
                if (owed.take(trigger, selectionChanges.value)) act(account, trigger, owed)
            }
    }

    /**
     * What one followed account owes: the check after the start check, and after a selection change. The check
     * after the start check is owed once for this account. When the first start meets a sync writing, it stays owed:
     * the next trigger that finds no sync writing (a run's end) makes it, and clears it. A selection change and a
     * household change owe it by the same rule.
     *
     * A selection change is judged by the seq now, not by the value its trigger came with (D14): the first trigger
     * that finds a seq other than [lastSeen] handles every change up to it, and the triggers queued behind it find the
     * same seq and do nothing. So a burst is one more check, and older changes are dropped.
     */
    private class Owed(
        private var lastSeen: Long,
    ) {
        private var startChecked = false
        private var check = false

        /** Whether [trigger] is acted on, given the selection's seq [now]; marks the check owed. */
        fun take(
            trigger: Trigger,
            now: Long,
        ): Boolean {
            if (trigger == Trigger.Selection) {
                if (now == lastSeen) return false
                lastSeen = now
                check = true
            }
            if (trigger == Trigger.Household) check = true
            if ((trigger == Trigger.Start || trigger == Trigger.StartCurrent) && !startChecked) {
                startChecked = true
                check = true
            }
            return true
        }

        /** Whether the owed check is made now: only when no sync run is [writing]. Making it clears it. */
        fun checkNow(writing: Boolean): Boolean = (check && !writing).also { if (it) check = false }
    }

    @Suppress("TooGenericExceptionCaught") // An unreadable start state just means: refresh.
    private suspend fun isStale(account: LibraryAccount): Boolean =
        try {
            // With no libraries chosen yet, only the lineup itself can be behind; act() will do nothing about it.
            behind(account, service.loaded(account), libraries()?.takeIf { it.isNotEmpty() })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            true
        }

    // See the class doc. [chosen] null means the choice is not known: then it and the generation are not compared.
    private suspend fun behind(
        account: LibraryAccount,
        held: Revisioned?,
        chosen: Set<ItemId>?,
    ): Boolean {
        if (held == null || needsPlan(held.lineup) || held.meta.replanDue(service.nowMs())) return true
        return chosen != null &&
            (
                held.meta.plannedLibraries != chosen.map { it.value }.sorted() ||
                    held.meta.plannedGeneration != library.contentGeneration(account)
            )
    }

    // Not yet finalised, planned from an older catalog than this app's, or holding an unedited starter that predates
    // `alignToGrid: false` (the planner sets it, but only when a plan runs, and a steady library would never run one).
    private fun needsPlan(lineup: Lineup): Boolean {
        val catalog = service.catalog.version
        return !lineup.finalised || lineup.catalogVersion < catalog || lineup.channels.any(::needsBackToBack)
    }

    private fun needsBackToBack(channel: LineupChannel): Boolean {
        val source = channel.source as? ChannelSource.Starter ?: return false
        return !source.edited && source.rules.timing.alignToGrid == null
    }

    private suspend fun act(
        account: LibraryAccount,
        trigger: Trigger,
        owed: Owed,
    ) {
        // A run's own success or pass is held until it stops writing: its end is a trigger of its own, which
        // checks everything these would. A start is not: what it finds behind was there before this run.
        val ownWrite = trigger == Trigger.Success || trigger == Trigger.Pass
        if (ownWrite && sync.writing().first()) return
        if (trigger != Trigger.StartCurrent) refreshFor(account, trigger)
        // Asked after the refresh: a run that began during it keeps an owed check for its own end.
        val owedNow = owed.checkNow(writing = sync.writing().first())
        if (trigger == Trigger.SyncEnded || owedNow) runAfterSync(account)
    }

    @Suppress("TooGenericExceptionCaught", "ReturnCount") // Each early return is a reason there is nothing to do.
    private suspend fun refreshFor(
        account: LibraryAccount,
        trigger: Trigger,
    ) {
        try {
            val chosen = libraries()?.takeIf { it.isNotEmpty() } ?: return
            // The choice is the active account's. The account flow may not have delivered a change yet (nothing is
            // cancelled then), so ask the port again, directly, just before refreshing: if the account is no longer
            // this one, the libraries read may be the new account's, and nothing is refreshed or recorded.
            currentCoroutineContext().ensureActive()
            if (library.activeAccount().first() != account) return
            if (selectionOwner()?.let { it != account } == true) return
            val held = service.loaded(account)
            val pass = library.collectionPassCompleted(account).first()
            if (!worthRefreshing(trigger, account, held, chosen, pass)) {
                // Nothing to plan, but the lineup does hold this pass's collections: say so, or the next start would
                // find the pass new.
                val pastPass = trigger == Trigger.Pass || trigger == Trigger.SyncEnded
                if (pastPass && pass != null) service.notePass(account, pass)
                return
            }
            service.refresh(account, chosen)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            report(LineupEvent.RefreshFailed)
        }
    }

    @Suppress("TooGenericExceptionCaught") // Whatever the hook throws is reported, never allowed to stop the refresher.
    private suspend fun runAfterSync(account: LibraryAccount) {
        try {
            currentCoroutineContext().ensureActive()
            if (library.activeAccount().first() != account) return
            afterSync(account)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            report(LineupEvent.AfterSyncFailed)
        }
    }

    // Start is asked again: another trigger may have caught the lineup up since the start check ran.
    private suspend fun worthRefreshing(
        trigger: Trigger,
        account: LibraryAccount,
        held: Revisioned?,
        chosen: Set<ItemId>,
        pass: Instant?,
    ): Boolean =
        when (trigger) {
            Trigger.Start, Trigger.StartCurrent, Trigger.Success, Trigger.Replan, Trigger.Household,
            Trigger.Selection,
            -> {
                behind(account, held, chosen)
            }

            Trigger.Pass -> {
                // The lineup has taken in no pass yet: its collections are not in, whatever else is so.
                pass != null && (held?.meta?.collectionPassActedOn == null || behind(account, held, chosen))
            }

            Trigger.SyncEnded -> {
                // What the run's success and its pass would each have asked.
                behind(account, held, chosen) || (pass != null && held?.meta?.collectionPassActedOn == null)
            }
        }

    internal companion object {
        /** The wait after the first trigger failure; each further one doubles it, up to [MAX_BACKOFF_MS]. */
        const val INITIAL_BACKOFF_MS = 1_000L

        /**
         * The triggers a resubscription can send again, so none of them shows a source is healthy. Start and
         * StartCurrent are not here: the start source emits once and ends, so it cannot fail after emitting.
         */
        private val REPLAYED: Set<Trigger> = setOf(Trigger.Selection)

        /**
         * This source, listened to again after a failure: it is reported, and the wait doubles to a cap. A trigger
         * from a real source (a pass or a sync) that gets through means it is healthy again, so its next failure waits
         * the initial time. Selection is not one: every resubscription replays the seq.
         */
        private fun Flow<Trigger>.retriedAlone(
            initialMs: Long,
            report: (LineupEvent) -> Unit,
        ): Flow<Trigger> {
            val backoff = Backoff(initialMs)
            return onEach { if (it !in REPLAYED) backoff.reset() }
                .retryWhen { cause, _ ->
                    if (cause is CancellationException) {
                        false
                    } else {
                        report(LineupEvent.RefreshFailed)
                        delay(backoff.next())
                        true
                    }
                }
        }

        /** The longest wait between listening again: five minutes. */
        const val MAX_BACKOFF_MS = 300_000L

        /** The wait before listening again after failure number [attempt] (0 is the first), doubling to the cap. */
        fun backoffMs(
            attempt: Long,
            initialMs: Long,
        ): Long {
            // Past this many doublings the cap is reached; stopping there keeps the shift from overflowing.
            val doublings = attempt.coerceIn(0L, MAX_DOUBLINGS).toInt()
            return minOf(MAX_BACKOFF_MS, initialMs shl doublings)
        }

        private const val MAX_DOUBLINGS = 20L

        /**
         * The ends of a sync run in this state flow: a value of false after one of true, the last state seen being
         * [last] (null before the first, which is a baseline, not news, #891). Listening again after a failure starts
         * from [last], so an end that came while this source waited is not lost.
         */
        fun Flow<Boolean>.runEndsAfter(last: AtomicReference<Boolean?>): Flow<Unit> =
            distinctUntilChanged().mapNotNull { now -> if (last.getAndSet(now) == true && !now) Unit else null }

        /**
         * The successes after [seen]: values equal to it at the start are where the sync stood, not news, and each one
         * passed on becomes [seen], so listening again after a failure does not send the last one twice (#891).
         */
        fun Flow<Instant?>.successesAfter(seen: AtomicReference<Instant?>): Flow<Instant> =
            distinctUntilChanged()
                .dropWhile { it == seen.get() }
                .filterNotNull()
                .onEach { seen.set(it) }
    }

    /** The waits between failures of one trigger source: the initial wait, doubling to the cap; [reset] starts over. */
    internal class Backoff(
        private val initialMs: Long,
    ) {
        private var failures = 0L

        /** The wait after the next failure. */
        fun next(): Long = backoffMs(failures++, initialMs)

        /** A trigger got through: the next failure waits the initial time again. */
        fun reset() {
            failures = 0L
        }
    }

    private sealed interface Trigger {
        /** The start check found the lineup behind. */
        data object Start : Trigger

        /** The start check found the lineup current: nothing to refresh, but the check after it still runs. */
        data object StartCurrent : Trigger

        data object Success : Trigger

        data object Pass : Trigger

        data object SyncEnded : Trigger

        data object Replan : Trigger

        /** The household's list changed (#1611): refresh if behind, then the check (held while a run writes). */
        data object Household : Trigger

        /** The selection's seq changed: refresh if behind, then the check after it (held while a run writes). */
        data object Selection : Trigger
    }
}

/** What [LineupRefresher.rebuildToday] did. */
enum class RebuildTodayResult {
    /** The lineup was planned and today's days dropped to be built again. */
    Done,

    /** Nobody is signed in: nothing done. */
    NoAccount,

    /** No libraries are chosen for the active account: nothing done. */
    NoLibraries,

    /** The account's IDs are not canonical, so it has no lineup: nothing done. */
    NoLineup,
}

// The last success the library has, or null if it cannot say: then the first success seen counts as news, which at
// worst is one refresh more, never a follow that stops (#891).
@Suppress("TooGenericExceptionCaught") // A failing library must not stop the follow; the triggers retry it.
private suspend fun LibraryRepository.lastSuccessOrNull(account: LibraryAccount): Instant? =
    try {
        status(account).first().lastSuccess
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
