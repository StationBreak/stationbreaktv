// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.SyncState
import tv.stationbreak.core.domain.WalkClock
import tv.stationbreak.core.domain.lineup.repair.TodayRepairs
import tv.stationbreak.core.domain.lineup.repair.programId
import tv.stationbreak.core.engine.ExtrasFilter
import tv.stationbreak.core.engine.lineup.ChannelFloors
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.StarterCatalogView
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.model.schedule.ScheduleContent
import tv.stationbreak.core.rules.FillerMode
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Instant
import kotlin.time.TimeSource

/**
 * The [ScheduleSource] built into the app (spec 12): it reads the lineup from [service] and the library from
 * [library], and works the days out with the engine and the scheduler. Whose lineup and which libraries are not asked
 * of the caller: the account is [LibraryRepository.activeAccount] and the libraries are what [libraries] gives, the
 * same two the `LineupRefresher` uses.
 *
 * Every switched-on channel's day is built from the library as held before that day's cut-off, with **one
 * `ruleSnapshot` per distinct cut-off and never `scheduleItems`** (#275). The starter and leftovers channels all share
 * the lineup's one offset and day start, so a lineup of them is one read; a custom channel with another day start adds
 * one. The built days (settings, epoch and day pool) are kept under what they depend on, not the lineup revision: the
 * lineup's day inputs ([LineupDays.inputsOf]), the content generation the lineup was planned at
 * ([RefreshMeta.plannedGeneration]) and the cut-offs. So asking again within the same days reads nothing, and an edit
 * that changes no pool (a renumber, a swap on one side of the Kids band) builds nothing: the kept days are handed out
 * with the current lineup's channels, numbers and names ([LineupDays.rebound]), so what the guide, flipping and live
 * see follows the lineup at once. An edit that does change a pool (a switch on or off, a move into or out of the Kids
 * band that changes a policy) builds the days again.
 *
 * The key holds the generation the lineup was *planned* at, while a build reads the library as it is when it runs, so
 * kept days can be of a newer library than their key's `planned` (a sync that lands between a refresh and a build).
 * The refresh that follows every sync moves `planned`, and the days are built again then. Until it does, a lineup
 * edited back to an earlier key (an edit undone before the next refresh) may be given the days kept for that key,
 * built from the older library. Reading the generation on every lookup would close that gap at the cost of a store
 * read per tune; it is not done.
 *
 * **The day on air does not follow the library (#1214, ADR-0023 D1).** A day built while it was on air is taken over
 * by a later build of the same day input whatever the content generation did since (a sync that lands after the first
 * build, a collection pass, a background pass): from this process's memory ([RememberedDays]), else from the file of
 * another generation ([PersistedDays.onAirOfAnyGeneration]). What the library changed reaches the next day. A build
 * made while the account's first sync has not finished is never held so (#1419): today follows the synced library.
 * Items that left the library are still filled, by the repair record laid over the day (spec 26).
 *
 * [onAir] builds a channel's day once (kept on the cached `ChannelDay`) and reads the names of the blocks it returns
 * with one `programInfo` call; the days themselves stay internal to this class.
 *
 * Callers that miss the cache together share one build (single flight, #392): the first starts it in this source's own
 * scope and the rest await it, so a caller that is cancelled (a flip superseded mid-lookup) leaves the build running
 * for the others, and for the cache. A build that fails is not kept; the next caller builds again.
 *
 * The snapshots are kept apart from the days ([SnapshotCache]): days built again (a refresh after the library changed,
 * or an edit that changes a pool) read the library only if it changed (its content generation moved). A build whose
 * key is no longer the current lineup's stops at its next channel and does not report; the callers that joined it ask
 * again and get the current lineup's days. One whose lineup moved on to a revision of the same key goes on.
 *
 * [timed] is told the build of each following day that [onAir] needed: the day's index and the milliseconds it took
 * (numbers only; no item, title or URL ever reaches it), so a first tune near a day edge can be measured. [built] is
 * told every build as it completes, with where its time went ([DayBuild]; numbers only), and [laidOut] each channel
 * day's schedule layout (worked out once, on first use; [warm] does it ahead).
 *
 * [schedule] gives one window of every visible channel's airings. With [ScheduleBuild.CachedOnly] it reads only kept
 * days: it never builds, never joins a build in flight (a warmer's reads as not built) and never reads a snapshot.
 * What it can still wait for is the store, on a cold lineup (`LineupService.loaded`), and the layout of the day that
 * holds the start, which it works out if needed. A following day whose layout is not yet worked out counts as not
 * cached, so the window comes back incomplete rather than slow.
 *
 * With [persisted], the days outlive the process (#480): a build first looks for them on disk under a key of everything
 * they depend on (see [PersistedDays]), and takes them from there when it matches (`DayBuild` says `snapshot=disk`,
 * and no snapshot is read). It looks on the process's first build of a set of cut-offs, and again only when their
 * snapshots are no longer held. A cold build writes its days there afterwards, in this source's scope and on
 * [saveDispatcher] (background priority), without holding up the callers. A miss of any kind is an ordinary build.
 *
 * The per-TV repair record (spec 26, `Revisioned.repairs`) is laid over the days however they were made (built, taken
 * over or restored): a repaired channel day is its record's composed day, made with no snapshot read (its cut-off is
 * read only when another day of the build needs it, and then its unrepaired build is made too, from the snapshot in
 * hand); a recorded fix patches its block on any day. The record keeps the lineup's revision, so the key and each
 * day's input carry its digest per channel day, and a change of it builds that channel's day alone. What is written to
 * disk is always the unrepaired build; a set with a repaired day that has none is not written. On a repaired day the
 * naming fill and the stand-ins read the tail pool, by id (`scheduleItemsOf`), once and only for a gone block.
 *
 * [saved] gives the TV's saved selection and its seq together ([SavedSelection]). It is called on the tune path, and by
 * the repairer under `NonCancellable` after a failed save, so it must be a cheap, non-blocking read of what is held in
 * memory. A non-null read always carries the seq actually saved, never a default 0 once a seq is stored; null means the
 * selection is not known, and then the repairer drops, undoes and checks nothing. Once the caller's save of a selection
 * and its seq returns true, or its write has committed (even if the save then throws), [saved] must give the new seq:
 * Part 4's in-memory read reflects the write before the save returns. The repairer relies on it to tell a committed
 * save from a failed one. A selection repair shows only once its selection is saved: a lookup follows, per channel day,
 * the repair of the highest seq at or below the saved seq, with that repair's fixes of lost blocks only, and leaves out
 * every later one (the day is built as without it, with the fixes of the day as built). Until Part 4 stores the seq
 * with the selection, in one write, the seq is 0: no selection repair shows.
 *
 * Main-safe: [airings], [onAir], [schedule] and [standIns] do their work on [dispatcher] (default:
 * `Dispatchers.Default`), so building a day never runs on, or blocks, the caller's thread.
 */
@Suppress(
    "TooManyFunctions", // The one source of the days: its reads, builds and warm-up stay together.
    "LargeClass", // The same: the build, its keys and its caches share one lock and are not read apart.
    "LongParameterList", // Its timing and test hooks are each defaulted, and the rest are its own ports.
)
class BuiltInScheduleSource(
    private val service: LineupService,
    private val library: LibraryRepository,
    private val timed: (dayIndex: Long, buildMs: Long) -> Unit = { _, _ -> },
    private val built: (DayBuild) -> Unit = {},
    laidOut: (dayIndex: Long, layoutMs: Long) -> Unit = { _, _ -> },
    private val dayFinished: (ChannelId) -> Unit = {},
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    internal val probes: BuildProbes = BuildProbes(),
    private val persisted: PersistedDays? = null,
    private val saveDispatcher: CoroutineDispatcher = BackgroundSaves.dispatcher,
    shared: SharedSnapshots? = null,
    private val saved: suspend () -> SavedSelection?,
) : ScheduleSource {
    // What a set of built days depends on (see the class comment): never the revision, nor any number or name that
    // changes no pool. [planned] stands for the library's state: a refresh after a change records a new one. [records]
    // are the digests of the days' repair records (spec 26) by channel, only those that have one: the record keeps the
    // revision, so a change of it is a new key, and of that channel's day input alone (the rest are taken over).
    private data class Key(
        val account: LibraryAccount,
        val libraries: Set<ItemId>,
        val inputs: String,
        val planned: Long?,
        val cuts: List<Cut>,
        val records: Map<ChannelId, String>,
    ) {
        val cutoffs: List<Long> get() = cuts.map { it.cutoffMs }.distinct()
    }

    private val days =
        LineupDays(
            service.catalog,
            laidOut = { n, ms -> laidOut(n, ms) },
            claimsMismatch = { service.reportEvent(LineupEvent.LeftoversClaimedFromAnotherDay) },
            markersMismatch = { service.reportEvent(LineupEvent.MoveMarkersDiffered) },
        )
    private val lock = Any()

    // Access-ordered: the set least recently asked for is the one evicted.
    private val kept = LinkedHashMap<Key, List<ChannelDay>>(KEPT, 0.75f, true)
    private val inFlight = HashMap<Key, Deferred<List<ChannelDay>>>()

    /** For tests: how many callers joined a build another caller had started, and how many builds are in flight. */
    internal val joined = AtomicInteger()

    internal fun inFlightCount(): Int = synchronized(lock) { inFlight.size }

    // Builds belong to the source, not to the caller that started one: see the class comment.
    private val buildScope = CoroutineScope(SupervisorJob() + dispatcher)

    // Snapshots outlive the lineup revision they were first read for: see [SnapshotCache].
    private val snapshots = shared?.cache ?: SnapshotCache(buildScope)

    // The writes of built days to disk still running; each removes itself when done.
    private val saves = HashSet<Job>()

    // The (account, libraries, cut-offs) this process has already looked for on disk: see [shouldLook].
    private val diskLooked = HashSet<Triple<LibraryAccount, Set<ItemId>, List<Long>>>()

    // The last lineup's day inputs: worked out once per lineup and extras boundary, not on every lookup.
    private var lastInputs: Triple<Lineup, Pair<Long?, Long?>, Inputs>? = null

    // The days of earlier builds, for a build to take over what its lineup change left alone (#589).
    private val remembered = RememberedDays()

    // How many times each account's days were forgotten: a build that began before the last time keeps nothing. Keyed
    // by the canonical account, or the account itself when it has none (so a null canonical matches no other).
    private val forgets = HashMap<LibraryAccount, Int>()

    private fun epochKey(account: LibraryAccount) = canonicalAccount(account) ?: account

    private fun epochOf(account: LibraryAccount): Int = synchronized(lock) { forgets[epochKey(account)] ?: 0 }

    init {
        service.alsoForget(::forget)
        // A roll of the record prunes the repairs a saved later seq has superseded, or the reset seq hides.
        service.savedSeqFrom { saved()?.let { SavedSeqs(it.seq, it.resetSeq) } }
    }

    /**
     * Drops what this source holds of [account]'s days (kept, in flight, looked for on disk): the service calls it when
     * it forgets or resets the account's lineup, beside the days on disk. A build already running finishes for its
     * callers but keeps nothing. The epoch is per account; the saves are global: another account's write not yet
     * started is dropped too, which costs it one cold build (accepted).
     */
    internal fun forget(account: LibraryAccount) {
        val own = canonicalAccount(account)
        val mine = { other: LibraryAccount -> if (own == null) other == account else canonicalAccount(other) == own }
        synchronized(lock) {
            forgets.merge(epochKey(account), 1, Int::plus)
            kept.keys.removeAll { mine(it.account) }
            remembered.forget(mine)
            inFlight.keys.removeAll { mine(it.account) }
            diskLooked.removeAll { mine(it.first) }
            // Writes of days built before this are not wanted: stop those not yet written (one that has passed its
            // epoch check may still land; the days key on disk then no longer matches a rebuilt lineup's inputs).
            // A copy: a lazy job that completes inside the loop removes itself from [saves].
            saves.toList().forEach { it.cancel() }
        }
    }

    /** For tests: how many writes of built days to disk are still running. */
    internal fun pendingSaves(): Int = synchronized(lock) { saves.size }

    /** For tests: waits for the writes of built days to disk started so far. */
    internal suspend fun awaitSaves() = synchronized(lock) { saves.toList() }.joinAll()

    /** For tests: how many snapshot reads the cache has started. */
    internal fun snapshotReads(): Int = snapshots.reads

    /** For tests: how many snapshot reads the cache has cancelled. */
    internal fun cancelledSnapshotReads(): Int = snapshots.cancelledReads

    /** The build of days the account's current lineup no longer has stops, and its callers go on. */
    private class StaleBuild : RuntimeException("The lineup moved on while the day build ran")

    private fun isCurrent(
        account: LibraryAccount,
        revision: Long,
    ): Boolean = service.lineup(account).value?.revision == revision

    /** A lineup's day inputs ([LineupDays.inputsOf]) and the milliseconds it took to work them out. */
    private class Inputs(
        val digest: String,
        val ms: Long,
    )

    private fun inputsOf(
        lineup: Lineup,
        extrasFromMs: Long?,
        moveMarkerMs: Long?,
    ): Inputs {
        val asked = extrasFromMs to moveMarkerMs
        synchronized(lock) {
            lastInputs?.takeIf { it.first === lineup && it.second == asked }?.let { return it.third }
        }
        val began = TimeSource.Monotonic.markNow()
        val digest = days.inputsOf(lineup, extrasFromMs, moveMarkerMs)
        val inputs = Inputs(digest, began.elapsedNow().inWholeMilliseconds)
        synchronized(lock) { lastInputs = Triple(lineup, asked, inputs) }
        return inputs
    }

    private fun lookupOf(
        account: LibraryAccount,
        selection: SavedSelection,
        held: Revisioned,
        scheduled: List<Scheduled>,
    ): Lookup {
        val cuts = scheduled.map { it.cut }.distinct().sorted()
        val inputs = inputsOf(held.lineup, held.meta.extrasFromMs, held.moveMarkerMs)
        val repairs = appliedOf(held.repairs, selection.seq, selection.resetSeq)
        val records = repairs.digestsFor(scheduled)
        val key = Key(account, selection.libraries, inputs.digest, held.meta.plannedGeneration, cuts, records)
        return Lookup(held, scheduled, key, inputs.ms, repairs, selection)
    }

    /**
     * The plain and filtered snapshots of [libraries] at [cuts] (by cut-off), through this source's shared snapshot
     * reader ([SnapshotCache]): what a build of the days already read is not read again. For the repair engine.
     */
    internal suspend fun sharedSnapshotsOf(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        cuts: List<Cut>,
    ): Pair<Map<Long, RuleSnapshot>, Map<Long, RuleSnapshot>> {
        val generation = library.contentGeneration(account)
        val plain = HashMap<Long, RuleSnapshot>()
        val filtered = HashMap<Long, RuleSnapshot>()
        for (cut in cuts.distinctBy { it.cutoffMs to it.extras }) {
            val cacheKey = SnapshotCache.Key(account, libraries, cut.cutoffMs, generation, cut.extras)
            val got = snapshots.read(library, cacheKey)
            (if (cut.extras) filtered else plain)[cut.cutoffMs] = got.snapshot
        }
        return plain to filtered
    }

    /**
     * Drops the shared snapshots of [account] that name [library] ([SnapshotCache.evictNaming]): Part 4 calls it
     * before an add of [library] lands, whose walk wrote its pages with no generation bump.
     */
    internal fun evictSnapshotsNaming(
        account: LibraryAccount,
        library: ItemId,
    ) = snapshots.evictNaming(account, library)

    /** The TV's saved selection and its seq now ([saved]); null when there is none. */
    internal suspend fun savedSelection(): SavedSelection? = saved()

    // A record held back to an applied seq and reset seq, and what it gave.
    private class Applied(
        val repairs: TodayRepairs,
        val seq: Long,
        val resetSeq: Long,
        val shown: TodayRepairs,
    ) {
        fun isOf(
            repairs: TodayRepairs,
            seq: Long,
            resetSeq: Long,
        ): Boolean = this.repairs === repairs && this.seq == seq && this.resetSeq == resetSeq
    }

    // The last record held back, and what it gave: a record's digests are worked out once.
    @Volatile private var lastApplied: Applied? = null

    /** [repairs] as a lookup follows them at the saved [seq] and [resetSeq] ([TodayRepairs.applied]). */
    private fun appliedOf(
        repairs: TodayRepairs,
        seq: Long,
        resetSeq: Long,
    ): TodayRepairs {
        if (repairs.isEmpty) return repairs
        val last = lastApplied
        return if (last != null && last.isOf(repairs, seq, resetSeq)) {
            last.shown
        } else {
            repairs.applied(seq, resetSeq).also { lastApplied = Applied(repairs, seq, resetSeq, it) }
        }
    }

    /**
     * [built] as [found]'s lineup shows them. Kept so in place of [built], so the next caller need not do it again, and
     * so that callers of one lineup get the one list.
     */
    private fun bound(
        found: Lookup,
        built: List<ChannelDay>,
    ): List<ChannelDay> {
        if (days.isShownAs(built, found.scheduled)) return built
        val bound = days.rebound(built, found.scheduled)
        // Read before the lock: it asks the service, which must not be called while this lock is held.
        val current = isCurrent(found.key.account, found.held.revision)
        return synchronized(lock) {
            val now = kept[found.key]
            // Only a caller of the current lineup changes what is kept, so an older one cannot bind it back.
            when {
                now === built && current -> bound.also { kept[found.key] = it }
                now != null && days.isShownAs(now, found.scheduled) -> now
                else -> bound
            }
        }
    }

    /** The days kept for [found], as its lineup shows them; null when none are kept. */
    private fun keptFor(found: Lookup): List<ChannelDay>? {
        val built = synchronized(lock) { kept[found.key] }
        return built?.let { bound(found, it) }
    }

    override suspend fun airings(at: Instant): List<ChannelAiring> =
        withContext(dispatcher) {
            val (account, chosen) = signedIn() ?: return@withContext emptyList()
            channelDays(account, chosen, at).map { it.airing(at.toEpochMilliseconds(), service.catalog) }
        }

    /**
     * The debug probe's check that the catalog does its job: how many items air in no channel's day
     * (`LineupService.airingNowhereCount`) and how many of those a grown-up pool drops
     * (`LineupService.turnedAwayByBothHoldsCount`), as numbers. Null with no account or nothing chosen.
     */
    suspend fun airingNowhereCounts(at: Instant): Pair<Int, Int>? =
        withContext(dispatcher) {
            val (account, chosen) = signedIn() ?: return@withContext null
            service.airingNowhereCount(account, chosen.libraries, at) to
                service.turnedAwayByBothHoldsCount(account, chosen.libraries, at)
        }

    // The account and its saved selection, read together once per call; null with no account or nothing chosen.
    // The stored selection is one record per server, not keyed by account: for a moment after a switch it can still be
    // the previous account's. It says whose it is, so a selection owned by another account than the active one is no
    // selection (null owner: saved by an older build, taken as the account's). An account that switches between the
    // two reads shows the same way, as a mismatch (#305).
    private suspend fun signedIn(): Pair<LibraryAccount, SavedSelection>? {
        val account = library.activeAccount().first()
        val chosen = saved()?.takeIf { it.libraries.isNotEmpty() && it.owner.isNullOrSameAs(account) }
        return if (account == null || chosen == null) null else account to chosen
    }

    private fun LibraryAccount?.isNullOrSameAs(account: LibraryAccount?) = this == null || this == account

    override suspend fun onAir(
        channel: ChannelId,
        at: Instant,
        next: Int,
    ): ChannelOnAir? {
        require(next >= 0) { "Cannot ask for a negative number of next blocks" }
        return withContext(dispatcher) {
            val (account, chosen) = signedIn() ?: return@withContext null
            val atMs = at.toEpochMilliseconds()
            val today =
                channelDays(account, chosen, at).firstOrNull { it.channel.id == channel && it.hiddenAt(atMs) == null }
            today?.let { onAirOf(account, chosen, it, at, next) }
        }
    }

    private val keptDays =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override val daysKept: Flow<Unit> get() = keptDays

    override suspend fun schedule(
        from: Instant,
        until: Instant,
        build: ScheduleBuild,
    ): ScheduleWindow? {
        require(until > from) { "The window must end after it starts" }
        return withContext(dispatcher) {
            val (account, chosen) = signedIn() ?: return@withContext null
            // Pinned to the lineup revision of this first lookup: every day of the window must be of that revision.
            val first = lookup(account, chosen, from)
            val days =
                when {
                    first == null -> null
                    build == ScheduleBuild.CachedOnly -> keptFor(first)
                    else -> channelDays(account, chosen, from)
                }
            when {
                // No lineup: nothing to build, so AsNeeded is complete and empty; CachedOnly lacks the day.
                first == null -> {
                    ScheduleWindow(emptyList(), complete = build == ScheduleBuild.AsNeeded)
                }

                days == null -> {
                    ScheduleWindow(emptyList(), complete = false)
                }

                else -> {
                    val reading = WindowRead(account, chosen, build, first.held.revision)
                    // Which channels are shown is decided at [from], for the whole window: a repaired day hidden
                    // from its pin's end (ChannelDay.hiddenAt) is in a window that starts before then, all of it,
                    // and out of one that starts at or after it.
                    val fromMs = from.toEpochMilliseconds()
                    windowOf(reading, days.filter { it.hiddenAt(fromMs) == null }, from, until)
                }
            }
        }
    }

    /** What one [schedule] call reads: the following days it resolved (by start) and whether the lineup stayed put. */
    private class WindowRead(
        val account: LibraryAccount,
        val chosen: SavedSelection,
        val build: ScheduleBuild,
        val revision: Long,
    ) {
        val following = HashMap<Long, List<ChannelDay>?>()
        var consistent = true
    }

    private suspend fun windowOf(
        reading: WindowRead,
        visible: List<ChannelDay>,
        from: Instant,
        until: Instant,
    ): ScheduleWindow {
        val fromMs = from.toEpochMilliseconds()
        val untilMs = until.toEpochMilliseconds()
        val laid =
            visible.map { today ->
                // The end of the day after the one that holds `from`, in the channel's own epoch length (as onAir).
                val builtUntilMs = today.epochStartMs + 2 * today.settings.epochMs
                val limit = minOf(untilMs, builtUntilMs)
                val own =
                    today.day.blocks
                        .filter { it.endMs > fromMs && it.startMs < limit }
                        .map { Laid(it, today) }
                Triple(today, builtUntilMs, own + blocksUntil(reading, today, limit))
            }
        val named = naming(reading.account, laid.map { (_, _, blocks) -> blocks })
        // A lineup that moved on while the window was read may have given days of two revisions.
        if (!isCurrent(reading.account, reading.revision)) reading.consistent = false
        var complete = reading.consistent
        val rows =
            laid.mapIndexed { i, (today, builtUntilMs, blocks) ->
                // A row that stops short of the window (or of what is built) lacks a day: not built, kept or laid out.
                if ((blocks.lastOrNull()?.block?.endMs ?: fromMs) < minOf(untilMs, builtUntilMs)) complete = false
                ChannelRow(today.airing(fromMs, service.catalog), named[i], builtUntilMs)
            }
        return ScheduleWindow(rows, complete)
    }

    /**
     * The blocks of the days that follow [from]'s day, up to [limitMs] (the blocks that start before it). With
     * [ScheduleBuild.CachedOnly] only kept days whose layout is already worked out are read, and the blocks stop at the
     * first that is not; otherwise each day is built as [followingBlocks] builds it. Fewer if the channel stops airing.
     * It does not report to `timed`: that line counts only the builds a tune waited for.
     */
    private suspend fun blocksUntil(
        reading: WindowRead,
        from: ChannelDay,
        limitMs: Long,
    ): List<Laid> {
        val blocks = ArrayList<Laid>()
        var day = from
        while (day.day.endMs < limitMs) {
            day = followingDay(reading, from.channel.id, day.day.endMs) ?: break
            val of = day
            blocks +=
                day.day.blocks
                    .filter { it.startMs < limitMs }
                    .map { Laid(it, of) }
        }
        return blocks
    }

    /** The day of [channel] that starts at [startMs], or null if there is none to read (see [blocksUntil]). */
    private suspend fun followingDay(
        reading: WindowRead,
        channel: ChannelId,
        startMs: Long,
    ): ChannelDay? {
        val day = followingDays(reading, startMs)?.firstOrNull { it.channel.id == channel }
        // A kept day still being laid out would make this call do that work: it counts as not cached.
        return day?.takeUnless { reading.build == ScheduleBuild.CachedOnly && !it.isLaidOut }
    }

    /**
     * The days that start at [startMs], once per call however many rows ask, of the revision the call began with: a
     * newer revision marks the reading inconsistent and gives nothing.
     */
    private suspend fun followingDays(
        reading: WindowRead,
        startMs: Long,
    ): List<ChannelDay>? {
        if (reading.following.containsKey(startMs)) return reading.following[startMs]
        val start = Instant.fromEpochMilliseconds(startMs)
        val found = lookup(reading.account, reading.chosen, start)
        val days =
            when {
                found == null -> null
                found.held.revision != reading.revision -> null.also { reading.consistent = false }
                reading.build == ScheduleBuild.CachedOnly -> keptFor(found)
                else -> channelDays(reading.account, reading.chosen, start)
            }
        reading.following[startMs] = days
        return days
    }

    override suspend fun standIns(
        channel: ChannelId,
        block: AiringBlock,
        exclude: Set<CanonicalId>,
    ): List<AiringBlock> {
        require(block.airing is Airing.Program) { "Stand-ins are asked for the scheduled block, not ${block.airing}" }
        return withContext(dispatcher) {
            val (account, chosen) = signedIn() ?: return@withContext emptyList()
            val at = Instant.fromEpochMilliseconds(block.startMs)
            val day = channelDays(account, chosen, at).firstOrNull { it.channel.id == channel }
            day?.let { standInsOf(account, it, block, exclude) }.orEmpty()
        }
    }

    private suspend fun standInsOf(
        account: LibraryAccount,
        day: ChannelDay,
        block: AiringBlock,
        exclude: Set<CanonicalId>,
    ): List<AiringBlock> {
        val pool = day.visiblePool(library, account)
        val ids = pool.mapTo(HashSet()) { it.id }
        // A pool item with no current row is gone from the library: never a stand-in (a liveness read, not names).
        val live = if (ids.isEmpty()) emptySet() else library.currentIds(account, ids)
        val barred = exclude + (ids - live)
        val length = block.endMs - block.startMs
        val picked = StandIn.pick(day.settings, day.n, pool, block.startMs, length, barred)
        val info = if (picked.isEmpty()) emptyMap() else library.programInfo(account, picked.mapTo(HashSet()) { it.id })
        var cursor = block.startMs
        val laid = ArrayList<AiringBlock>()
        // A current row that names nothing (not a movie or an episode) cannot be shown, so it is skipped.
        for (item in picked.filter { it.id in info }) {
            if (cursor >= block.endMs) break
            val named = info.getValue(item.id)
            val end = minOf(cursor + item.runtimeMs, block.endMs)
            laid += AiringBlock(cursor, end, Airing.StandIn(item.id, named, block.startMs))
            cursor = end
        }
        return laid
    }

    private suspend fun onAirOf(
        account: LibraryAccount,
        chosen: SavedSelection,
        today: ChannelDay,
        at: Instant,
        next: Int,
    ): ChannelOnAir {
        val atMs = at.toEpochMilliseconds()
        val now = today.day.whatsOn(atMs, next)
        // The end of the day after the one that holds `at`, in the channel's own epoch length.
        val builtUntilMs = today.epochStartMs + 2 * today.settings.epochMs
        val following = followingBlocks(account, chosen, today, next - now.next.size, builtUntilMs)
        val blocks = (listOf(now.block) + now.next).map { Laid(it, today) } + following
        val airings = naming(account, listOf(blocks)).single()
        // A fill splits a block in pieces: what is on air is the piece that holds `at`, and only what follows it.
        val first = airings.indexOfFirst { atMs < it.endMs }.coerceAtLeast(0)
        val ahead = airings.drop(first)
        return ChannelOnAir(today.airing(atMs, service.catalog), ahead.first(), ahead.drop(1).take(next), builtUntilMs)
    }

    /** A block of a day's layout with the day it belongs to (its pool is what fills it, if it is gone). */
    private class Laid(
        val block: ScheduleBlock,
        val day: ChannelDay,
    ) {
        fun itemId(): CanonicalId? = (block.content as? ScheduleContent.Program)?.itemId
    }

    /**
     * The airings of each group of [groups], named with one `programInfo` read over every item. A block whose item has
     * no current row is gone: it is replaced by [GapFill] programmes from its day's pool ([ChannelDay.dayPool]), and
     * what they do not cover stays as an unnamed remainder of the gone item. With no gone block that is all that is
     * read. The unnamed rest of a recorded fix ([ChannelDay.fixRemainders]) is never filled again, and a gone block
     * inside a recorded fix is filled without that fix's pieces ([fillExclusions]).
     */
    private suspend fun naming(
        account: LibraryAccount,
        groups: List<List<Laid>>,
    ): List<List<AiringBlock>> {
        val ids = groups.flatMapTo(HashSet()) { g -> g.mapNotNull { it.itemId() } }
        val info = if (ids.isEmpty()) emptyMap() else library.programInfo(account, ids)
        val gone = groups.flatten().filter { laid -> laid.itemId()?.let { it !in info } == true }
        if (gone.isEmpty()) return groups.map { g -> g.map { it.block.toAiring(info) } }
        val live = HashMap<ChannelDay, Set<CanonicalId>>()
        val picks = HashMap<Laid, List<FillPiece>>()
        for (laid in gone) {
            val day = laid.day
            val startMs = laid.block.startMs
            if (startMs in day.fixRemainders) continue
            val pool = day.visiblePool(library, account)
            val liveIds = live.getOrPut(day) { library.currentIds(account, pool.mapTo(HashSet()) { it.id }) }
            val goneId = (laid.block.content as ScheduleContent.Program).itemId
            val fixPieces =
                day.record
                    ?.fixHolding(startMs)
                    ?.pieces
                    ?.mapNotNullTo(HashSet()) { it.programId() }
                    .orEmpty()
            val exclude = fillExclusions(pool, liveIds, goneId, fixPieces)
            picks[laid] =
                GapFill.pick(day.channel.id, pool, laid.block.startMs, laid.block.endMs, exclude) {
                    day.settings.isAirable(it.runtimeMs, it.kind)
                }
        }
        val pieceIds = picks.values.flatMapTo(HashSet()) { p -> p.map { it.item.id } }
        val pieceInfo = if (pieceIds.isEmpty()) emptyMap() else library.programInfo(account, pieceIds)
        return groups.map { g ->
            g.flatMap { laid ->
                val pieces = picks[laid]
                if (pieces == null) listOf(laid.block.toAiring(info)) else filled(laid.block, pieces, pieceInfo)
            }
        }
    }

    /**
     * The gone [block] as [pieces], each at the place the pick gave it, then, if they stop short, the rest as an
     * unnamed remainder. A piece whose row names nothing is an unnamed span of the gone item like the remainder, so
     * where a piece sits never depends on the second read.
     */
    private fun filled(
        block: ScheduleBlock,
        pieces: List<FillPiece>,
        names: Map<CanonicalId, ProgramInfo>,
    ): List<AiringBlock> {
        val gone = block.content as ScheduleContent.Program
        val laid = ArrayList<AiringBlock>()

        fun unnamed(
            from: Long,
            to: Long,
        ) = AiringBlock(from, to, Airing.Program(gone.itemId, gone.mediaStartOffsetMs + (from - block.startMs), null))
        for (piece in pieces) {
            val named = names[piece.item.id]
            laid +=
                if (named == null) {
                    unnamed(piece.startMs, piece.endMs)
                } else {
                    AiringBlock(piece.startMs, piece.endMs, Airing.Program(piece.item.id, 0, named))
                }
        }
        val covered = pieces.lastOrNull()?.endMs ?: block.startMs
        if (covered < block.endMs) laid += unnamed(covered, block.endMs)
        return laid
    }

    /**
     * Up to [count] blocks after [from]'s day, from the days that follow it, each built from its own snapshot. Fewer if
     * the channel stops airing, or if the days run to [builtUntilMs] (the end of day n + 1): nothing is built past it.
     */
    private suspend fun followingBlocks(
        account: LibraryAccount,
        chosen: SavedSelection,
        from: ChannelDay,
        count: Int,
        builtUntilMs: Long,
    ): List<Laid> {
        val blocks = ArrayList<Laid>()
        var day = from
        while (blocks.size < count && day.day.endMs < builtUntilMs) {
            val start = Instant.fromEpochMilliseconds(day.day.endMs)
            val (days, builtInMs) = channelDaysTimed(account, chosen, start)
            day = days.firstOrNull { it.channel.id == from.channel.id } ?: break
            val layout = day.day
            if (builtInMs != null) timed(day.n, builtInMs)
            val ahead = layout.whatsOn(layout.startMs, count - blocks.size - 1)
            val of = day
            blocks += Laid(ahead.block, of)
            blocks += ahead.next.map { Laid(it, of) }
        }
        return blocks
    }

    /**
     * Builds the days that will be asked for soon, so that no tune has to wait for them (#392): the days at [now], and
     * the days that follow for every channel whose day ends within [WARM_AHEAD_MS], each with its schedule layout. A
     * caller who needs a day meanwhile joins the build, which runs at the normal priority like any other: starting an
     * hour ahead is what keeps it out of the way of a tune, not a lower priority (a tune waiting on a low-priority
     * build would be slower than one that built the day itself).
     * Returns when to look again (the soonest of those moments), or null when nothing is scheduled to warm.
     */
    internal suspend fun warm(now: Instant): Instant? {
        val (account, chosen) = signedIn() ?: return null
        val nowMs = now.toEpochMilliseconds()
        val today = channelDays(account, chosen, now)
        val ends = today.map { it.epochStartMs + it.settings.epochMs }
        val following =
            ends.filter { it - nowMs <= WARM_AHEAD_MS }.distinct().flatMap {
                channelDays(account, chosen, Instant.fromEpochMilliseconds(it))
            }
        // The layout of each day is lazy: work it out here, off the caller's path.
        withContext(dispatcher) {
            (today + following).forEach {
                // So that a cancelled warm stops here and a tune that starts meanwhile gets the thread.
                yield()
                it.day
            }
        }
        // A day already within the window is next looked at when it ends (the following day is then today's).
        val wake = ends.minOfOrNull { if (it - nowMs > WARM_AHEAD_MS) it - WARM_AHEAD_MS else it }
        return wake?.let { Instant.fromEpochMilliseconds(it) }
    }

    /**
     * The switched-on channels' days at [at] over [selection], a read of this source's saved selection the caller
     * already holds: the days a tune sees. Empty when nothing is chosen. For the repair engine (spec 26), which runs
     * off the tune path and reads the selection once, in its turn.
     */
    internal suspend fun currentDays(
        account: LibraryAccount,
        selection: SavedSelection,
        at: Instant,
    ): List<ChannelDay> = if (selection.libraries.isEmpty()) emptyList() else channelDays(account, selection, at)

    /**
     * [currentDays] at [at] over [selection], on this source's [dispatcher] (main-safe), for their build only: the
     * repairer warms today's days before a selection change asks for its turn (spec 26).
     */
    internal suspend fun warmDays(
        account: LibraryAccount,
        selection: SavedSelection,
        at: Instant,
    ) {
        withContext(dispatcher) { currentDays(account, selection, at) }
    }

    /**
     * The saved selection now (none chosen: no libraries, and the seq as saved, 0 when unknown) and [currentDays] over
     * it, read once.
     */
    internal suspend fun chosenDays(
        account: LibraryAccount,
        at: Instant,
    ): Pair<SavedSelection, List<ChannelDay>> {
        val read = saved()
        val chosen =
            read?.takeIf { it.libraries.isNotEmpty() }
                ?: return SavedSelection(emptySet(), read?.seq ?: 0L, emptySet(), read?.resetSeq ?: 0L) to emptyList()
        return chosen to channelDays(account, chosen, at)
    }

    /** The switched-on channels' days at [at] over [selection], in number order. */
    internal suspend fun channelDays(
        account: LibraryAccount,
        selection: SavedSelection,
        at: Instant,
    ): List<ChannelDay> = channelDaysTimed(account, selection, at).first

    /**
     * The days at [at], and how long this call took to build them in milliseconds: null when they were already built
     * or another caller's build was joined (that build reports itself to [built]).
     */
    private suspend fun channelDaysTimed(
        account: LibraryAccount,
        selection: SavedSelection,
        at: Instant,
    ): Pair<List<ChannelDay>, Long?> {
        // A build that finds the current lineup no longer has its days (its key) stops, and the callers that joined it
        // start again here, against the lineup that is current now; so does a caller whose lineup moved on while it
        // waited. Only a new revision can send a caller round: a change to the library does not (the snapshot reads are
        // shared, see SnapshotCache, and a build is given the state it asked for). The loop is not bounded, and cannot
        // be outrun: a pass round it needs a newer revision, revisions are published only by LineupService (one at a
        // time under its lock: a refresh when the library asks for one, and an edit for each press of the user's, so a
        // person's pace and not a loop's), and a build that finishes while its key is current is kept, so the next pass
        // is a cache hit. Each await in it is a cancellation point, so a caller that gives up leaves at once.
        while (true) {
            try {
                return channelDaysOnce(account, selection, at)
            } catch (_: StaleBuild) {
                // Try again against the lineup that replaced it.
            }
        }
    }

    /**
     * The lineup held for [account], the channels scheduled at [at], the [Key] their days are kept under, how long
     * the key's day inputs took to work out ([DayBuild.inputsMs]), and the repair record the days follow ([appliedOf]).
     */
    private data class Lookup(
        val held: Revisioned,
        val scheduled: List<Scheduled>,
        val key: Key,
        val inputsMs: Long,
        val repairs: TodayRepairs,
        val selection: SavedSelection,
    )

    /**
     * Works out which days [at] needs without reading any: null if there is no lineup. The one thing that can wait is
     * `LineupService.loaded`, which reads the store when the entry is cold.
     */
    private suspend fun lookup(
        account: LibraryAccount,
        selection: SavedSelection,
        at: Instant,
    ): Lookup? {
        val held = service.loaded(account) ?: return null
        // Rolling what is past is tidying; the days are right without it, so it never delays a read.
        service.rollSoon(account, held)
        val scheduled = days.scheduled(held.lineup, at.toEpochMilliseconds(), held.meta.extrasFromMs, held.moveMarkerMs)
        return lookupOf(account, selection, held, scheduled)
    }

    private suspend fun channelDaysOnce(
        account: LibraryAccount,
        selection: SavedSelection,
        at: Instant,
    ): Pair<List<ChannelDay>, Long?> {
        val found = lookup(account, selection, at) ?: return emptyList<ChannelDay>() to null
        val key = found.key
        val began = TimeSource.Monotonic.markNow()
        var started = false
        val (hit, flight) =
            synchronized(lock) {
                val ready = kept[key]
                if (ready != null) {
                    ready to null
                } else {
                    null to
                        inFlight.getOrPut(key) {
                            started = true
                            lateinit var self: Deferred<List<ChannelDay>>
                            self =
                                buildScope.async(start = CoroutineStart.LAZY) {
                                    build(found, account, at.toEpochMilliseconds(), self)
                                }
                            self
                        }
                }
            }
        // Started outside the lock, once the entry it removes itself from is in place.
        if (started) flight?.start()
        if (!started && flight != null) joined.incrementAndGet()
        val built = hit ?: awaited(checkNotNull(flight))
        // A build that went on through a renumber gives days of the same key; they are shown as the lineup is now.
        if (!isCurrent(account, found.held.revision)) throw StaleBuild()
        return bound(found, built) to if (started) began.elapsedNow().inWholeMilliseconds else null
    }

    /**
     * The shared build's result. If the build itself was cancelled while this caller is still active, that is not this
     * caller's cancellation and must not be taken for it: it is reported as a failure of the build.
     */
    private suspend fun awaited(flight: Deferred<List<ChannelDay>>): List<ChannelDay> =
        try {
            flight.await()
        } catch (e: CancellationException) {
            if (currentCoroutineContext().isActive) throw IllegalStateException("The day build was cancelled", e)
            throw e
        }

    @Suppress("LongMethod") // One build, timed phase by phase.
    private suspend fun build(
        wanted: Lookup,
        account: LibraryAccount,
        atMs: Long,
        self: Deferred<List<ChannelDay>>,
    ): List<ChannelDay> {
        val key = wanted.key
        val lineup = wanted.held.lineup
        val scheduled = wanted.scheduled
        val epoch = epochOf(account)
        try {
            val began = TimeSource.Monotonic.markNow()
            val job = currentCoroutineContext().job
            // A stale build stops at the next of these (a snapshot read goes on for the build that replaces it). A
            // newer revision with the same key (a renumber) is not stale: the build goes on, checked against that one.
            var revision = wanted.held.revision
            val checkpoint = {
                job.ensureActive()
                if (!isCurrent(account, revision)) {
                    revision = stillWanted(account, key, atMs, wanted.selection) ?: throw StaleBuild()
                }
            }
            val before = Probed(probes)
            val allocBefore = Reading(probes.allocatedBytes())
            // Read before the generation, so a build that reads a library the first sync has finished counts as one.
            val builtAtMs = builtAt(account)
            // The generation is read before any snapshot (see [SnapshotCache]) and before the disk is looked at.
            val generation = library.contentGeneration(account)
            val nowMs = service.nowMs()
            val disk =
                persisted?.takeIf { it.enabled }?.keyOf(
                    account,
                    key.libraries,
                    generation,
                    lineup.utcOffsetMinutes,
                    key.inputs,
                    service.catalog.version,
                    scheduled,
                    builtAtMs,
                )
            val look = disk != null && shouldLook(account, key, generation)
            // The record is laid over the days however they were made: restored, taken over or built (spec 26).
            val records = wanted.repairs.recordsFor(scheduled)
            val restored = if (look) fromDisk(account, disk, scheduled, checkpoint, records) else null
            val diskMs = if (look) began.elapsedNow().inWholeMilliseconds else -1L
            val reuseBegan = TimeSource.Monotonic.markNow()
            val dayInputs = days.dayInputsOf(lineup, scheduled, atMs, wanted.held.moveMarkerMs, key.records)
            if (restored != null) {
                val read = Wanted(revision, key, atMs, lineup, scheduled, generation, wanted.selection)
                keepRestored(restored, disk, read, epoch, dayInputs, nowMs, builtAtMs)
                reportDisk(wanted, diskMs, restored.first.size, before, allocBefore)
                return restored.first
            }
            val misses = ReuseMisses()
            val reused = reusedOf(key, look, disk, scheduled, generation, dayInputs, nowMs, misses)
            val reuseMs = reuseBegan.elapsedNow().inWholeMilliseconds
            val snapshotsBegan = TimeSource.Monotonic.markNow()
            val outcomes = ArrayList<SnapshotCache.Found>()
            val (cuts, unbuilt) = cutsAndUnbuilt(scheduled, reused.keys, records)
            val read = snapshotsFor(account, key, generation, checkpoint, outcomes, cuts)
            val afterSnapshots = Probed(probes)
            val snapshotsMs = snapshotsBegan.elapsedNow().inWholeMilliseconds
            checkpoint()
            // days() never suspends, so it runs start to end on this one thread: its CPU time is that thread's.
            val threadBefore = probes.threadCpuNanos()
            var evaluations = 0
            // The days finished when the lineup moves on mid-build are right for the inputs they were built from.
            val done = ArrayList<ChannelDay>()
            val result =
                try {
                    val built =
                        days.days(
                            lineup,
                            scheduled,
                            read.plain,
                            read.filtered,
                            checkpoint,
                            reused,
                            {
                                done += it
                                dayFinished(it.channel.id)
                            },
                            unbuilt,
                            key.libraries,
                        ) { evaluations++ }
                    recorded(built, records)
                } catch (stale: StaleBuild) {
                    keep(key, done, epoch, generation, dayInputs, nowMs, builtAtMs, whole = false)
                    throw stale
                }
            val threadAfter = probes.threadCpuNanos()
            val totalMs = began.elapsedNow().inWholeMilliseconds
            keep(key, result, epoch, generation, dayInputs, nowMs, builtAtMs)
            val written = Wanted(revision, key, atMs, lineup, scheduled, generation, wanted.selection)
            if (disk != null) save(account, disk, result, written, epoch)
            // Pools and leftovers claims; the schedule layout of each day is worked out on first use (see [laidOut]).
            val after = Probed(probes)
            val allocated = Reading(probes.allocatedBytes()) - allocBefore
            val found =
                when {
                    SnapshotCache.Found.Cleared in outcomes -> SnapshotCache.Found.Cleared
                    SnapshotCache.Found.Miss in outcomes -> SnapshotCache.Found.Miss
                    else -> SnapshotCache.Found.Hit
                }
            built(
                DayBuild(
                    scheduled.firstOrNull()?.n ?: -1,
                    totalMs,
                    snapshotsMs,
                    totalMs - snapshotsMs - maxOf(diskMs, 0) - reuseMs,
                    result.size,
                    poolsCpuMs = threadCpuMs(threadBefore, threadAfter),
                    snapshotsProcCpuMs = afterSnapshots.cpuMs - before.cpuMs,
                    poolsProcCpuMs = after.cpuMs - afterSnapshots.cpuMs,
                    gcCount = after.gcCount - before.gcCount,
                    gcBlockMs = after.gcBlockMs - before.gcBlockMs,
                    snapshot = found.label,
                    evaluations = evaluations,
                    allocKb = if (allocated < 0) -1 else allocated / BYTES_PER_KB,
                    diskMs = diskMs,
                    inputsMs = wanted.inputsMs,
                    reused = reused.size,
                    reuseMs = reuseMs,
                    reuseMisses = misses.toString(),
                ),
            )
            return result
        } finally {
            // Only this build's own entry: a failed or cancelled build leaves nothing kept, so the next caller builds.
            synchronized(lock) { inFlight.remove(key, self) }
        }
    }

    /** [built] with each day's record laid over it (none: as built). */
    private fun recorded(
        built: List<ChannelDay>,
        records: Map<ChannelId, DayRecord>,
    ): List<ChannelDay> = built.map { it.withRecord(records[it.channel.id]) }

    /** The revision of [account]'s current lineup if its days at [atMs] are still [key]'s; null when they are not. */
    private fun stillWanted(
        account: LibraryAccount,
        key: Key,
        atMs: Long,
        selection: SavedSelection,
    ): Long? {
        val held = service.lineup(account).value ?: return null
        val scheduled = days.scheduled(held.lineup, atMs, held.meta.extrasFromMs, held.moveMarkerMs)
        val same = lookupOf(account, selection, held, scheduled).key == key
        return if (same) held.revision else null
    }

    /**
     * Whether this build looks for its days on disk: on the process's first build of these cut-offs (for this account
     * and these libraries), or when [snapshots] no longer holds their snapshots. Otherwise a cold build costs only the
     * pool work, and a lineup edit does not pay a file read behind the store's lock. A cold build is written either
     * way.
     */
    private fun shouldLook(
        account: LibraryAccount,
        key: Key,
        generation: Long,
    ): Boolean {
        val first = synchronized(lock) { diskLooked.add(Triple(account, key.libraries, key.cutoffs)) }
        return first ||
            !snapshots.holdsAll(
                key.cuts.map { SnapshotCache.Key(account, key.libraries, it.cutoffMs, generation, it.extras) },
            )
    }

    /**
     * The days of [disk] from [persisted] with [records] laid over them, and when the file's days were built; null for
     * none (no key, or a miss of any kind). A build that went stale while the file was read stops at [checkpoint], as
     * any other.
     */
    private suspend fun fromDisk(
        account: LibraryAccount,
        disk: DayKey?,
        scheduled: List<Scheduled>,
        checkpoint: () -> Unit,
        records: Map<ChannelId, DayRecord>,
    ): Pair<List<ChannelDay>, Long>? {
        if (persisted == null || disk == null) return null
        val restored = persisted.loadBuilt(account, disk, scheduled, days::restore)
        if (restored != null) checkpoint()
        return restored?.let { (days, builtAtMs) -> recorded(days, records) to builtAtMs }
    }

    /**
     * Keeps [restored] (days from disk, and when they were built) as a build's made at [builtAtMs]. A file written
     * before one of its days started is written again now that the day is on air (under [disk], which holds
     * [builtAtMs]), so a later process takes that day over whatever the library does next (#1214). Not during the
     * account's first sync ([builtAt]): such a day is not held, so there is nothing to write.
     */
    @Suppress("LongParameterList") // The build's own state, passed down as it read it.
    private fun keepRestored(
        restored: Pair<List<ChannelDay>, Long>,
        disk: DayKey?,
        read: Wanted,
        epoch: Int,
        dayInputs: Map<ChannelId, LineupDays.DayInput>,
        nowMs: Long,
        builtAtMs: Long,
    ) {
        val (days, fileBuiltAtMs) = restored
        keep(read.key, days, epoch, read.generation, dayInputs, nowMs, builtAtMs)
        val startedSince = read.scheduled.any { it.dayStartMs in (fileBuiltAtMs + 1)..builtAtMs }
        if (startedSince && disk != null) save(read.key.account, disk, days, read, epoch)
    }

    /**
     * When a build of [account]'s days now counts as made for the on-air rule (#1214): the clock, or [Long.MIN_VALUE]
     * (never on air, so never held) while the account's first sync has begun and not yet finished (#1419). A build
     * during a partial first sync can make thin days that are not all empty ([nothingToAir] does not catch them); once
     * the sync finishes, today is built from the synced library. Nothing saved yet (never synced) builds empty days,
     * which #1414 already lets follow the library.
     */
    private suspend fun builtAt(account: LibraryAccount): Long {
        val status = library.status(account).first()
        val firstSyncOpen = status.lastSuccess == null && status.state != SyncState.NeverSynced
        return if (firstSyncOpen) Long.MIN_VALUE else service.nowMs()
    }

    /**
     * The days of [scheduled] a build takes over, by channel. A day built while it was on air is taken over whatever
     * the library did since (#1214, D1): from this process's memory ([RememberedDays]), else, when the build [look]s
     * at the disk, from the file a build of another generation left ([PersistedDays.onAirOfAnyGeneration]). On air is
     * by the clock ([nowMs]), not by the moment asked for: a guide window into tomorrow does not pin tomorrow.
     * Days of a build with nothing to air in any channel ([nothingToAir]) are not taken over from another generation
     * (#1414).
     */
    @Suppress("LongParameterList") // The build's own state, passed down as it read it.
    private suspend fun reusedOf(
        key: Key,
        look: Boolean,
        disk: DayKey?,
        scheduled: List<Scheduled>,
        generation: Long,
        dayInputs: Map<ChannelId, LineupDays.DayInput>,
        nowMs: Long,
        misses: ReuseMisses,
    ): Map<ChannelId, ChannelDay> {
        val carried =
            if (look && disk != null && persisted != null) {
                persisted.onAirOfAnyGeneration(key.account, disk, scheduled, days::restore, nowMs)
            } else {
                emptyMap()
            }
        return carried +
            synchronized(lock) {
                remembered.reusable(key.account, key.libraries, generation, scheduled, dayInputs, nowMs, misses)
            }
    }

    // Remembered for the next lineup to take over from (#589), as made at [builtAtMs], and, when [whole] (the build
    // finished), kept under [key]; not when the account's days were forgotten while the build ran ([forget]).
    private fun keep(
        key: Key,
        result: List<ChannelDay>,
        epoch: Int,
        generation: Long,
        inputs: Map<ChannelId, LineupDays.DayInput>,
        nowMs: Long,
        builtAtMs: Long,
        whole: Boolean = true,
    ) = synchronized(lock) {
        if (epoch != (forgets[epochKey(key.account)] ?: 0)) return@synchronized
        // A repaired day with no build has nothing a later lineup could take over (it would claim nothing).
        val built = result.filter { it.built }
        remembered.remember(key.account, key.libraries, generation, inputs, built, nowMs, builtAtMs)
        if (!whole) return@synchronized
        kept[key] = result
        while (kept.size > KEPT) kept.remove(kept.keys.first())
        keptDays.tryEmit(Unit)
    }

    // The days a build made for a revision, at a moment, under a key: what [save] checks they are still wanted for.
    // [lineup], [scheduled] and [generation] are what the build read, for the save to finish a set ([unrepaired]).
    private class Wanted(
        val revision: Long,
        val key: Key,
        val atMs: Long,
        val lineup: Lineup,
        val scheduled: List<Scheduled>,
        val generation: Long,
        val selection: SavedSelection,
    )

    // Written in the source's scope, so a caller is never held up by it and a cancelled caller does not stop it, and on
    // [saveDispatcher], at background priority, so it never competes with a tune for the CPU. Only days the current
    // lineup still wants are written: those of a revision that is current, or whose key a newer revision has (a
    // renumber after the build's last checkpoint, [stillWanted]; the disk key is made of that key's inputs, so the
    // file is the newer revision's too, and without this a renumber would leave it unwritten until the next build).
    private fun save(
        account: LibraryAccount,
        disk: DayKey,
        result: List<ChannelDay>,
        wanted: Wanted,
        epoch: Int,
    ) {
        val current =
            isCurrent(account, wanted.revision) ||
                stillWanted(account, wanted.key, wanted.atMs, wanted.selection) != null
        val to = persisted?.takeIf { current && epochOf(account) == epoch } ?: return
        // An account forgotten (signed out, reset, rebuilt) since the build began gets nothing written ([forget]): the
        // epoch is the build's own, not read here, so a build that ends after the forget cannot put its days back.
        val job =
            buildScope.launch(saveDispatcher, start = CoroutineStart.LAZY) {
                val whole = if (result.all { it.built }) result else unrepaired(account, result, wanted)
                if (whole != null && epochOf(account) == epoch) to.save(account, disk, whole)
            }
        synchronized(lock) { saves += job }
        job.invokeOnCompletion { synchronized(lock) { saves -= job } }
        job.start()
    }

    /**
     * The set's unrepaired build, for the save of a set in which some repaired days were made from their record alone
     * ([ChannelDay.built] false), so that the whole set is written and a restart restores every day from disk (the
     * older hardware loses its process often). It runs here, on [saveDispatcher] and never on a tune's path: the
     * days that were built are taken over as they are, and the rest are built from snapshots read directly (not through
     * [snapshots], whose reads run at the normal priority), so they are what a build with no record gives. Null, and
     * nothing written, when the library moved since the build, before or during the read (the snapshot would then be
     * of a newer library than the key says; the next build writes), or when the read fails.
     */
    @Suppress("TooGenericExceptionCaught") // A failed background save is never a crash: the next build writes.
    private suspend fun unrepaired(
        account: LibraryAccount,
        result: List<ChannelDay>,
        wanted: Wanted,
    ): List<ChannelDay>? =
        try {
            if (library.contentGeneration(account) != wanted.generation) {
                null
            } else {
                val built = result.filter { it.built }.associateBy { it.channel.id }
                val cuts = cutsToRead(wanted.scheduled, built.keys)
                val (plain, filtered) = snapshotsOf(library, account, wanted.key.libraries, cuts)
                if (library.contentGeneration(account) != wanted.generation) {
                    null
                } else {
                    val libraries = wanted.key.libraries
                    days.days(wanted.lineup, wanted.scheduled, plain, filtered, reused = built, libraries = libraries)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

    // A disk hit, reported as a build: the whole time is the file's read ([DayBuild.diskMs]), and no snapshot was read
    // and no pool worked out.
    private fun reportDisk(
        wanted: Lookup,
        ms: Long,
        channels: Int,
        before: Probed,
        allocBefore: Reading,
    ) {
        val after = Probed(probes)
        val allocated = Reading(probes.allocatedBytes()) - allocBefore
        built(
            DayBuild(
                wanted.scheduled.firstOrNull()?.n ?: -1,
                ms,
                0,
                0,
                channels,
                poolsCpuMs = 0,
                snapshotsProcCpuMs = after.cpuMs - before.cpuMs,
                poolsProcCpuMs = 0,
                gcCount = after.gcCount - before.gcCount,
                gcBlockMs = after.gcBlockMs - before.gcBlockMs,
                snapshot = DISK,
                evaluations = 0,
                allocKb = if (allocated < 0) -1 else allocated / BYTES_PER_KB,
                diskMs = ms,
                inputsMs = wanted.inputsMs,
            ),
        )
    }

    /** What a build read: a snapshot per cut-off, and for the days the extras filter applies to, the filtered one. */
    private class Read(
        val plain: Map<Long, RuleSnapshot>,
        val filtered: Map<Long, RuleSnapshot>,
    )

    /** One snapshot per cut of [key], from [snapshots] when the library has not changed since it was read. */
    @Suppress("LongParameterList") // The build's state, passed down.
    private suspend fun snapshotsFor(
        account: LibraryAccount,
        key: Key,
        generation: Long,
        checkpoint: () -> Unit,
        outcomes: MutableList<SnapshotCache.Found>,
        cuts: List<Cut> = key.cuts,
    ): Read {
        val plain = HashMap<Long, RuleSnapshot>()
        val filtered = HashMap<Long, RuleSnapshot>()
        for (cut in cuts) {
            checkpoint()
            val cacheKey = SnapshotCache.Key(account, key.libraries, cut.cutoffMs, generation, cut.extras)
            val got = snapshots.read(library, cacheKey)
            outcomes += got.found
            (if (cut.extras) filtered else plain)[cut.cutoffMs] = got.snapshot
        }
        return Read(plain, filtered)
    }

    internal companion object {
        /** How many built sets of days are kept: today and tomorrow for a few revisions. */
        const val KEPT = 8

        /**
         * How long before a channel's day ends the day after it is built in the background. A build took up to 26 s on
         * the slowest reference device (#392); an hour leaves room for it however busy the device is, and costs one
         * early build per channel day.
         */
        const val WARM_AHEAD_MS = 60 * 60 * 1000L

        /** `DayBuild.snapshot` for days read from disk ([PersistedDays]). */
        const val DISK = "disk"

        const val NANOS_PER_MS = 1_000_000L
        const val BYTES_PER_KB = 1024L
    }
}

/**
 * Where the time of one build of the days went, in milliseconds (numbers only: no id, name or title). [day] is the
 * first scheduled channel's epoch number, [snapshotsMs] the `ruleSnapshot` reads, [poolsMs] working out the pools
 * and leftovers claims of every channel's day, and [channels] how many days were built. The schedule layout of each
 * day is not part of it: it is timed on its own ([BuiltInScheduleSource]'s `laidOut`).
 *
 * The rest are for telling a slow algorithm from a starved or waiting one, and are all -1 when unknown:
 * - [poolsCpuMs] is the CPU time of the building thread over the pool work, which never suspends and so stays on one
 *   thread: far below [poolsMs] means the thread waited or was descheduled.
 * - [snapshotsProcCpuMs] and [poolsProcCpuMs] are the **process's** CPU time over the snapshot phase and the pool
 *   phase (`Process.getElapsedCpuTime()` deltas). They include every thread of the app, Room's among them and the
 *   garbage collector's, so they are an upper bound on the phase's own CPU, not a measure of it.
 * - [gcCount] and [gcBlockMs] are the collections and the milliseconds the app was blocked by collections across the
 *   whole build, process-wide.
 * - [snapshot] is where the snapshots came from: `hit` (all kept), `miss` (some read or joined a read) or `cleared`
 *   (some were kept but the garbage collector had dropped them), the worst of the cut-offs of the build. `disk` is a
 *   build that read the days themselves from disk ([PersistedDays]): no snapshot was read and no pool worked out, so
 *   [ms] is [diskMs], and [snapshotsMs], [poolsMs], [poolsCpuMs], [poolsProcCpuMs] and [evaluations] are 0.
 * - [evaluations] is how many times `PoolEvaluator.evaluate` ran in the build, and [allocKb] the kilobytes the app
 *   allocated across the build (`art.gc.bytes-allocated`, process-wide), -1 when unknown.
 * - [inputsMs] is the time it took to work out the lineup's day inputs ([LineupDays.inputsOf], the days' key), once
 *   per lineup: the same number for every build of that lineup, -1 when unknown.
 * - [reused] is how many of the [channels]' days were taken over from an earlier build of another lineup, not built
 *   (#589): the lineup change left their inputs alone.
 * - [reuseMs] is the time it took to work out each channel's day inputs and match them to the remembered days; it is
 *   not part of [poolsMs].
 * - [reuseMisses] says why the channels not taken over were not (#1656): `unseen` (no earlier build), `changed` (other
 *   day inputs), `offAir` (of another generation and not on air when built).
 * - [diskMs] is the time spent looking for the days on disk ([PersistedDays]): the whole build on a `disk` hit, the
 *   failed look on a miss, and -1 when the disk was not looked at.
 */
@Suppress("LongParameterList") // Numbers only, one per fact of the build.
class DayBuild(
    val day: Long,
    val ms: Long,
    val snapshotsMs: Long,
    val poolsMs: Long,
    val channels: Int,
    val poolsCpuMs: Long = -1,
    val snapshotsProcCpuMs: Long = -1,
    val poolsProcCpuMs: Long = -1,
    val gcCount: Long = -1,
    val gcBlockMs: Long = -1,
    val snapshot: String = "",
    val evaluations: Int = -1,
    val allocKb: Long = -1,
    val diskMs: Long = -1,
    val inputsMs: Long = -1,
    val reused: Int = 0,
    val reuseMs: Long = -1,
    val reuseMisses: String = "",
)

/**
 * The clocks a build reads to report where its time went (numbers only). Each says -1 when it cannot tell. The app
 * gives Android's: `Debug.threadCpuTimeNanos()`, `Process.getElapsedCpuTime()` and `Debug.getRuntimeStat` for
 * `art.gc.gc-count`, `art.gc.blocking-gc-time` and `art.gc.bytes-allocated`. The defaults are the JVM's thread CPU time
 * and nothing else.
 */
class BuildProbes(
    val threadCpuNanos: () -> Long = ThreadCpu::nanos,
    val processCpuMs: () -> Long = { -1L },
    val gcCount: () -> Long = { -1L },
    val gcBlockMs: () -> Long = { -1L },
    val allocatedBytes: () -> Long = { -1L },
)

private fun threadCpuMs(
    before: Long,
    after: Long,
): Long = if (before < 0 || after < before) -1 else (after - before) / BuiltInScheduleSource.NANOS_PER_MS

/** The process-wide readings at one moment; the difference of two is -1 if either was unknown. */
private class Probed(
    probes: BuildProbes,
) {
    val cpuMs = Reading(probes.processCpuMs())
    val gcCount = Reading(probes.gcCount())
    val gcBlockMs = Reading(probes.gcBlockMs())
}

@JvmInline
private value class Reading(
    val value: Long,
) {
    operator fun minus(earlier: Reading): Long = if (value < 0 || earlier.value < 0) -1 else value - earlier.value
}

/** The JVM's CPU time of the calling thread, or -1 where that is not available (the app passes Android's own). */
internal object ThreadCpu {
    fun nanos(): Long =
        try {
            val bean =
                java.lang.management.ManagementFactory
                    .getThreadMXBean()
            if (bean.isCurrentThreadCpuTimeSupported) bean.currentThreadCpuTime else -1L
        } catch (_: Exception) {
            -1L
        } catch (_: LinkageError) {
            -1L
        }
}

// The day as it airs at [atMs]: its hidden reason is the record's from a repair's pin end ([ChannelDay.hiddenAt]).
private fun ChannelDay.airing(
    atMs: Long,
    catalog: StarterCatalogView,
) = ChannelAiring(
    id = channel.id,
    number = checkNotNull(channel.number),
    name = name,
    epochStart = Instant.fromEpochMilliseconds(epochStartMs),
    hidden = hiddenAt(atMs),
    ceilingRank = ceilingRank,
    recipeKey = channel.source.recipeKey(),
    floor = ChannelFloors.of(channel, catalog),
    fillerOn = channel.asksForFiller(),
)

// Whether the channel's stored rules ask for filler (a mode other than none); a leftovers channel never does.
private fun LineupChannel.asksForFiller(): Boolean =
    when (val s = source) {
        is ChannelSource.Starter -> s.rules.fillerMode != FillerMode.None
        is ChannelSource.Custom -> s.rules.fillerMode != FillerMode.None
        is ChannelSource.Leftovers, is ChannelSource.Unusable -> false
    }

private fun ScheduleBlock.toAiring(info: Map<CanonicalId, ProgramInfo>): AiringBlock =
    when (val c = content) {
        is ScheduleContent.Program -> {
            AiringBlock(startMs, endMs, Airing.Program(c.itemId, c.mediaStartOffsetMs, info[c.itemId]))
        }

        ScheduleContent.Slate -> {
            AiringBlock(startMs, endMs, Airing.Slate)
        }

        ScheduleContent.Break -> {
            AiringBlock(startMs, endMs, Airing.Break)
        }
    }

/**
 * One `ruleSnapshot` per distinct cut-off of [cuts]: the plain ones by cut-off, and for the cuts the extras filter
 * applies to, the filtered ones.
 */
internal suspend fun snapshotsOf(
    library: LibraryRepository,
    account: LibraryAccount,
    libraries: Set<ItemId>,
    cuts: Collection<Cut>,
): Pair<Map<Long, RuleSnapshot>, Map<Long, RuleSnapshot>> {
    val plain = HashMap<Long, RuleSnapshot>()
    val filtered = HashMap<Long, RuleSnapshot>()
    // Two cuts that differ only in the day they start on read the same snapshot.
    for (cut in cuts.distinctBy { it.cutoffMs to it.extras }) {
        val read = library.ruleSnapshot(account, libraries, Instant.fromEpochMilliseconds(cut.cutoffMs))
        if (cut.extras) filtered[cut.cutoffMs] = ExtrasFilter.filter(read).snapshot else plain[cut.cutoffMs] = read
    }
    return plain to filtered
}

/**
 * The multi form of [snapshotsOf] (#684): per distinct cut-off of [cuts], one [LibraryRepository.ruleSnapshots] walk
 * of every one of [selections], so all of them are of one state of the library. The result is by cut-off, then in the
 * order of [selections], each snapshot as read (no extras filter: [splitByExtras] applies it per selection). A
 * [walkClock] given is put in the walk's context, to be told how long its transaction took.
 */
internal suspend fun snapshotsOf(
    library: LibraryRepository,
    account: LibraryAccount,
    selections: List<Set<ItemId>>,
    cuts: Collection<Cut>,
    walkClock: WalkClock? = null,
): Map<Long, List<RuleSnapshot>> {
    val out = HashMap<Long, List<RuleSnapshot>>()
    for (cutoffMs in cuts.map { it.cutoffMs }.distinct()) {
        val at = Instant.fromEpochMilliseconds(cutoffMs)
        out[cutoffMs] =
            if (walkClock == null) {
                library.ruleSnapshots(account, selections, at)
            } else {
                withContext(walkClock) { library.ruleSnapshots(account, selections, at) }
            }
    }
    return out
}

/**
 * One selection's snapshots out of a [snapshotsOf] walk, as the single form gives them: the plain ones by cut-off for
 * the cuts the extras filter does not apply to, and the filtered ones for the cuts it does ([raw] is the selection's
 * snapshot per cut-off, as read).
 */
internal fun splitByExtras(
    raw: Map<Long, RuleSnapshot>,
    cuts: Collection<Cut>,
): Pair<Map<Long, RuleSnapshot>, Map<Long, RuleSnapshot>> {
    val plain = HashMap<Long, RuleSnapshot>()
    val filtered = HashMap<Long, RuleSnapshot>()
    for (cut in cuts.distinctBy { it.cutoffMs to it.extras }) {
        val read = raw.getValue(cut.cutoffMs)
        if (cut.extras) filtered[cut.cutoffMs] = ExtrasFilter.filter(read).snapshot else plain[cut.cutoffMs] = read
    }
    return plain to filtered
}

/**
 * Where the built days are written to disk: one thread at the lowest priority, so that encoding a day (a second or so
 * on the slowest TVs) runs only when nothing a viewer waits for wants the CPU. Made on first use, and a daemon.
 */
internal object BackgroundSaves {
    val dispatcher: CoroutineDispatcher by lazy {
        Executors
            .newSingleThreadExecutor { task ->
                Thread(task, "day-saves").apply {
                    priority = Thread.MIN_PRIORITY
                    isDaemon = true
                }
            }.asCoroutineDispatcher()
    }
}
