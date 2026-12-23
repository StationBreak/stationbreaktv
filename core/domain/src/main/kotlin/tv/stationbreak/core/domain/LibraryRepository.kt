// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import kotlinx.coroutines.flow.Flow
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.CollectionNames
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.model.schedule.ScheduleItem
import kotlin.time.Instant

/**
 * Whose library the saved copy holds: one user on one server. Every saved row is keyed by it, so a different account on
 * the same TV never sees the first account's library (ADR-0002, spec 06 Unit 2). It holds IDs only, never a token.
 *
 * It is an identity key, compared whole to tell one account's rows from another's: a new field must be an identity
 * field (part of whose library this is), never a detail about the account or its session.
 */
data class LibraryAccount(
    val server: ServerId,
    val user: UserId,
)

/** Why the last sync did not finish. A closed set: no cause, URL or message travels with it. */
enum class SyncFailure {
    /** The server could not be reached. The saved library is untouched and still usable. */
    Network,

    /** The server rejected the session. The sync stops and does not loop. */
    SessionExpired,

    /** The server answered, but not with something the sync could use. */
    Server,

    /** The server's answer looked wrong (for example an empty library that had items), so nothing was changed. */
    Suspect,

    /**
     * A chosen library's writes were refused again and again by the cache (it was unticked, held or stamped meanwhile),
     * or the choice went while the set was read again. Appended last: the saved library stores the ordinal.
     */
    CacheRace,

    /**
     * The server answered soundly (it lists libraries) but none of the chosen libraries is among them or exists:
     * they were deleted, or this account lost access. Nothing is removed (an empty or wrong answer must never wipe the
     * channels); the viewer is asked to choose again (#507). Appended last, as above.
     */
    LibrariesGone,
}

/** Where the saved library stands. */
sealed interface SyncState {
    /** Nothing has been saved for this account yet. */
    data object NeverSynced : SyncState

    /** The account's first sync is running: [copied] items are saved so far, of [total] once the first page said. */
    data class FirstSyncRunning(
        val copied: Int,
        val total: Int?,
    ) : SyncState

    /** The saved library is complete as of the last success, and nothing is syncing in a way the user should see. */
    data object Idle : SyncState

    /** The last sync stopped for [failure]. Whatever was saved before is still there. */
    data class LastSyncFailed(
        val failure: SyncFailure,
    ) : SyncState
}

/** [state] with the time of the last successful sync ([lastSuccess], null until one ends), which is kept offline. */
data class LibraryStatus(
    val state: SyncState,
    val lastSuccess: Instant?,
)

/**
 * What the sign-in and sign-out path tells the saved library (spec 06 task 2.12): who is signed in now, and who has
 * signed out. A [SessionRepository] with no cache uses [None].
 */
interface AccountCache {
    /** [account] is the one signed in now: every other account's saved library is deleted. Its own is kept. */
    suspend fun useAccount(account: LibraryAccount)

    /** [account] signed out: its saved library is deleted. */
    suspend fun forget(account: LibraryAccount)

    /** No cache to tell. */
    data object None : AccountCache {
        override suspend fun useAccount(account: LibraryAccount) = Unit

        override suspend fun forget(account: LibraryAccount) = Unit
    }
}

/**
 * Several [AccountCache]s told as one, in order: the saved library first, then what is derived from it (the built days
 * on disk, #480). Each is told even if one before it throws; the first throw is rethrown after all have been told.
 */
class AccountCaches(
    private vararg val caches: AccountCache,
) : AccountCache {
    override suspend fun useAccount(account: LibraryAccount) = each { it.useAccount(account) }

    override suspend fun forget(account: LibraryAccount) = each { it.forget(account) }

    @Suppress("TooGenericExceptionCaught") // Rethrown once every cache has been told.
    private suspend fun each(tell: suspend (AccountCache) -> Unit) {
        var first: Throwable? = null
        for (cache in caches) {
            try {
                tell(cache)
            } catch (e: Throwable) {
                if (first == null) first = e
            }
        }
        first?.let { throw it }
    }
}

/**
 * The saved copy of the user's chosen libraries (F0.6): what the scheduler reads and what the sync keeps current. No
 * database, Room, WorkManager or Jellyfin type appears here (ADR-0004); `data:library` implements it. Nothing throws
 * for a missing account: an account with nothing saved reads as empty.
 *
 * All times are UTC instants (stored as milliseconds). The library stays readable with no network.
 */
@Suppress("TooManyFunctions") // One port by decision: the reads, the signals and the choice of libraries stay together.
interface LibraryRepository : AccountCache {
    /**
     * The state and the last-success time of [account]'s library, as a flow that emits the current value first and
     * again on every change (the first-sync count included).
     */
    fun status(account: LibraryAccount): Flow<LibraryStatus>

    /**
     * The status of the account signed in now (the one [AccountCache.useAccount] last named), or null while nobody is.
     * It follows a change of account, and ends up null again when the active account signs out.
     */
    fun activeStatus(): Flow<LibraryStatus?>

    /**
     * The account signed in now (the one [AccountCache.useAccount] last named), or null while nobody is. It emits the
     * current value first and follows a change of account, and ends up null again when the active account signs out.
     */
    fun activeAccount(): Flow<LibraryAccount?>

    /**
     * The usable items of the [libraries] created before [createdBefore], ordered by item ID. An item that is deleted
     * (a tombstone), has no creation date, or has a missing, zero or negative running time is left out (S0.6.3): the
     * scheduler only ever sees items it can trust. F1.1 passes `epochStart - grace`.
     *
     * Not for the scheduler (spec 09, Vimes H4): it reads the current rows and hides tombstones, so an edit or a
     * deletion made after a day's cut-off would reshuffle that day. The scheduler reads [scheduleItems].
     */
    @Deprecated(
        "The scheduler must read scheduleItems, which holds the library as this TV saw it before the cut-off. " +
            "Kept only for its current tests; to be removed (spec 09, Granny M2).",
    )
    suspend fun snapshot(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        createdBefore: Instant,
    ): List<MediaItem>

    /**
     * The library as this TV held it before [cutoff], in the form the scheduler takes (spec 09, Unit 2). The scheduler
     * passes `cutoff = S - G` for the day it builds, and every TV on the account then builds the same day, because an
     * edit seen at or after the cut-off is not in it (docs/rules-format, "Edits").
     *
     * For each item, in any of the [libraries], it returns the version held before the cut-off: the newest version this
     * TV first saw before it, or, when it has none that old (a new install, or an item first seen later), the oldest
     * version it holds. The libraries, the deletion time (kept until `deletedAt < cutoff`) and the checks below are all
     * applied to **that** version's fields, not to the item's current ones, so an item that moved library or came back
     * after the cut-off is judged as it was.
     *
     * It leaves out, and never rejects, what the scheduler would refuse (an unsupported kind, an item, series or
     * library ID that is not canonical, a missing runtime or creation time, a time beyond +-2^52 ms, a malformed
     * premiere date, a year outside
     * 1..9999, a negative season or episode, a movie with series data). The result is in canonical-ID order.
     *
     * [cutoff] must equal the `S - G` that `buildDay` uses for the day being built (the day's start minus its grace
     * window). Any other instant gives inputs that day was not built from, and TVs on the account can then differ.
     *
     * **The safe range is `cutoff >= now - 72 h`** (the longest epoch plus the largest grace window, Vimes L-1). The
     * saved library purges history more than 30 days old, so a cut-off older than that retention can find its held
     * version gone and is answered from a later copy (the current row, as for a new install). A coming day's cut-off is
     * always inside the range. It is a documented contract and not a `require`: the cut-off comes from the day being
     * built, and a read of a day long past should degrade to the newest copy, not throw on a device whose clock is off.
     * `PurgeSafetyPropertyTest` pins both sides of the range.
     *
     * **The scheduler must use this and never [snapshot]**, which hides deleted items and uses the current fields.
     */
    suspend fun scheduleItems(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        cutoff: Instant,
    ): List<ScheduleItem>

    /**
     * The rule engine's input as this TV held it before [cutoff] (spec 10, Unit 3): the items, the series they belong
     * to and the collections, in one [RuleSnapshot]. This is the format's *library snapshot* (rules-format rule 5) as
     * held before `cutoff`. It is unrelated to the deprecated `snapshot`, which goes in #265.
     *
     * Everything is taken as held before the cut-off, with the rules of [scheduleItems]: the newest version this TV
     * first saw before it, or, when it has none that old, the oldest it holds. **The items are exactly what
     * [scheduleItems] returns for the same arguments**, in the same order, with the rating, genres, tags and season the
     * rules read beside them; an item the scheduler would refuse is not in it. The series are those the returned
     * episodes point to, as held before the cut-off (a tombstoned one is kept until `deletedAt < cutoff`; an episode
     * whose series is unknown has no entry). The collections are those not deleted before the cut-off, with the
     * members held before it, **whatever the [libraries] are**, because their members are IDs. `collectionsSynced`
     * says whether a full pass over the account's collections has succeeded yet. A series or collection whose own ID
     * is not canonical, and a collection member whose ID is not, are skipped.
     *
     * It is one read of one state: a write that lands while it runs is not seen. A channel that needs the scheduler's
     * items takes them from `RuleSnapshot.items` and does not call [scheduleItems] again for the same day.
     *
     * [cutoff] must equal the `S - G` of the day being built, as for [scheduleItems]. **The safe range is
     * `cutoff >= now - 72 h`**, the same documented contract (Vimes L-1) and not a `require`: an older cut-off degrades
     * to the newest copy and does not throw.
     *
     * **Cache contract (#392, #480).** The result depends only on [account], [libraries], [cutoff] and the state of
     * the saved library, and every change to that state moves [contentGeneration]: a write to an item, series or
     * collection, the delete of a library's rows ([applySelection]), and the collection pass that turns
     * `collectionsSynced` true (it writes no row, but changes the result). A write to a library being added moves
     * nothing (spec 26), so [libraries] must never name one: the add lands before its library is read for a day. A
     * caller may therefore keep a snapshot under the key (account, libraries, cutoff, generation), the generation read
     * *before* the snapshot, and reuse it while that key holds: the in-memory cache
     * and the persisted day key both key on the generation alone (#487, #480), and [collectionPassCompleted], which
     * every completed pass moves, is no part of either. A purge must not change what this returns: it deletes only
     * rows superseded or tombstoned before any cut-off a day build reads, which is why it does not bump. Anything new
     * that this result comes to depend on must move the generation, or the caches of the day build serve it stale;
     * `RuleSnapshotKeyContractTest` pins this for the Room implementation.
     *
     * A **planning read** (spec 12: choosing which channels a lineup holds) may pass `cutoff = now`, which is inside
     * the safe range. Such a snapshot is never used to build a day: a day is built only from the `S - G` cut-off.
     */
    suspend fun ruleSnapshot(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        cutoff: Instant,
    ): RuleSnapshot

    /**
     * [ruleSnapshot] of each of [selections] at [cutoff], from one walk of the library (#684): the result has one
     * snapshot per selection, in order, and element i equals `ruleSnapshot(account, selections[i], cutoff)` as read at
     * one state of the library (all of them, not a state per selection). A selection may be empty, and the same set
     * may appear twice. The key contract of [ruleSnapshot] holds for each element: a caller that keeps one files it
     * under the generation read *before* the walk, never one read after it (none does today: the repair's walk seeds no
     * cache). There is no default (a loop of
     * [ruleSnapshot] would be N walks): an implementation reads the library once and takes each selection from it.
     */
    suspend fun ruleSnapshots(
        account: LibraryAccount,
        selections: List<Set<ItemId>>,
        cutoff: Instant,
    ): List<RuleSnapshot>

    /**
     * The items [ids] as this TV held them before [cutoffMs] (spec 26), whatever library each is in: for each id the
     * version [scheduleItems] would take at that cut-off (the newest first seen before it, else the oldest held), left
     * out when that version was deleted before the cut-off, when the scheduler would refuse it (as [scheduleItems]
     * leaves it out), or when the id is unknown. In canonical-ID order, each id once. So for the same arguments it is
     * `scheduleItems(account, every library, cutoff)` narrowed to [ids], but read by id (an indexed read, in chunks the
     * platform SQLite can bind), never the whole library.
     *
     * It resolves a repaired day's tail pool (the items its record names) and a repair's recorded tail items: the same
     * arguments give the same items, so a fill made from them answers the same on every lookup. Empty [ids] read
     * nothing. Like [scheduleItems] it is for building a day, not for display.
     */
    suspend fun scheduleItemsOf(
        account: LibraryAccount,
        ids: Set<CanonicalId>,
        cutoffMs: Long,
    ): List<ScheduleItem>

    /**
     * [items], which a day built earlier already holds, without those the household has hidden since (#1611): all of
     * them here, as the saved library knows no household. A fill or a stand-in picks only from what is left.
     */
    suspend fun visibleItems(
        account: LibraryAccount,
        items: List<ScheduleItem>,
    ): List<ScheduleItem> = items

    /**
     * The current names of [account]'s collections that are not deleted (spec 12), by ID. A [RuleSnapshot] holds no
     * names, so this is where a collection hint is matched. Each ID is normalised with `CanonicalId.parseOrNull`, and
     * only text that is not an ID at all is left out (the first name wins if two spellings give one ID). This is
     * the current state, not an as-of read, so it is for planning a lineup and never for building a day.
     */
    suspend fun collectionNames(account: LibraryAccount): CollectionNames

    /**
     * The names of the items [ids] for a banner that says what is on (spec 14): the item's name and, for an episode,
     * its series' name and season and episode numbers. It reads the current rows, so an id with no current row
     * (deleted, a tombstone, another account's, or unknown) is absent from the result, and so is a row that is not a
     * movie or an episode. A series that is itself deleted gives a null series name. This is for display only, never
     * for building a day.
     */
    suspend fun programInfo(
        account: LibraryAccount,
        ids: Set<CanonicalId>,
    ): Map<CanonicalId, ProgramInfo>

    /**
     * The genres of [account]'s live items and series (the channel builder's picker), one per folded name (the first
     * spelling in plain `String` order), sorted by folded name. No row cap: the screen lists them lazily. Current
     * state, never for building a day.
     */
    suspend fun distinctGenres(account: LibraryAccount): List<String>

    /** The tags of [account]'s live items and series, as [distinctGenres]. They span every library it has saved. */
    suspend fun distinctTags(account: LibraryAccount): List<String>

    /**
     * The studios of [account]'s live items and series, each as the sync stores it (cleaned, not folded), distinct, by
     * folded name and then name. The builder shows a studio by one of these spellings. Current state, never for
     * building a day.
     */
    suspend fun distinctStudios(account: LibraryAccount): List<String>

    /**
     * Up to [limit] live shows and films of [account] whose name contains [text] (ASCII case-insensitive; `%`, `_` and
     * `\` match themselves), by name and then ID. Episodes are never hits. It reads the saved library only and never
     * asks the server. The caller bounds [text]'s length; empty text finds nothing.
     */
    suspend fun searchTitles(
        account: LibraryAccount,
        text: String,
        limit: Int,
    ): List<TitleHit>

    /** The names of the live shows and films among [ids], for the words of a channel's sources. */
    suspend fun titleNames(
        account: LibraryAccount,
        ids: Set<CanonicalId>,
    ): Map<CanonicalId, String>

    /**
     * Which of [ids] have a current row (not deleted) for [account], whatever their kind: a liveness check with no
     * names read. An id with no current row (deleted, a tombstone, another account's, or unknown) is absent. Like
     * [programInfo] it reads the current state, so it is never for building a day.
     */
    suspend fun currentIds(
        account: LibraryAccount,
        ids: Set<CanonicalId>,
    ): Set<CanonicalId>

    /**
     * Signals that a whole collection pass of [account] completed. The value is the **start** time of the most recent
     * completed pass, and null until one has. It emits the current value first. It also emits null when the account's
     * saved data is cleared (it signed out, or another account became active), and Room may re-emit the same value,
     * for instance on a write to another account's rows. So a non-null value not seen before means a completed pass;
     * null, or a value seen before, is never a trigger. A consumer acts only on a non-null value that differs from the
     * last one it acted on, and never compares the value with `lastSuccess` or with now as an end time. The sync engine
     * finishes the items (and so [status]'s `lastSuccess` moves) *before* it runs the collection pass, so a reader that
     * needs the collections waits for this and not for `lastSuccess`. A pass that stops part-way does not signal.
     * It moves with every completed pass, one that changed nothing included, so it is no measure of change: a key
     * that must survive a quiet pass uses [contentGeneration] alone (see [ruleSnapshot]).
     */
    fun collectionPassCompleted(account: LibraryAccount): Flow<Instant?>

    /**
     * [account]'s content generation: a number kept with the saved library that goes up for that account and never
     * repeats a value the account held before. It changes exactly when a committed write changed what a day is built
     * from in that account's library rows (an item, series or collection that is new, edited in a field the scheduler
     * or the rules read, deleted or back, a member added or removed, or a library's rows deleted by [applySelection]),
     * or when the first full collection pass turns `collectionsSynced` true. Since spec 26 a page written to a library
     * being added (one with an add stamp), a change to provider ids alone, and a tick move nothing. The bump is in the
     * same transaction as the write, so a write that rolls back or finds everything as stored leaves it alone, and
     * another account's writes never move it. Because it is durable it can be compared across process
     * restarts: a reader keeps the value it planned from and finds the library changed since when the two differ,
     * even if the process died before it could act. When the account's saved data is dropped (a sign-out, another
     * account, a cache rebuild) the number starts again above anything the old data reached, so a value a reader kept
     * never matches a different library state. That holds while the device clock does not go backwards: a clock that
     * does can cost one extra refresh or, in a freak case, one missed. It says the library differs,
     * never how. A suspend read and not a flow, since the reader decides at a trigger or at start. It is the key a
     * cached [ruleSnapshot] stands on (see there).
     */
    suspend fun contentGeneration(account: LibraryAccount): Long

    /**
     * How many collection passes of [account] ended without completing since the last one that completed: failed,
     * cancelled, or killed with the process (a pass is recorded as started, and a start that finds the previous one
     * never finished counts it). A completed pass sets it to zero, and so does a cache rebuild. A pass that is running
     * now is not counted yet. A lineup reads it to decide that collections are not coming: the first lineup, to make
     * its first choice, and a finalised one, to take a newer catalog.
     */
    suspend fun failedCollectionPasses(account: LibraryAccount): Int

    /**
     * How many live items of the [libraries] a snapshot leaves out for a missing, zero or negative running time (the
     * diagnostics number). The rows stay stored.
     */
    @Deprecated(
        "Counts what snapshot leaves out. scheduleItems has its own drop counts, held internally for now (spec 09).",
    )
    suspend fun excludedCount(
        account: LibraryAccount,
        libraries: Set<ItemId>,
    ): Int

    /**
     * The one writer of the cached library set (spec 26; it replaces `select`). Keeps [keep]'s libraries (the chosen
     * ones and the ones being added; an added one is pending, with its stamp), keeps any other library whose hold lies
     * after [nowMs] (and sets [holds]), and deletes every other library's rows.
     *
     * **The add lifecycle.** Ticking a library gives it a stamp here (in [keep] and [addStamps]): it is pending and
     * being added, and the pages its walk writes move no [contentGeneration], so no day reads it yet. When its walk
     * has ended, [landAdd] with the same stamp lands it: the stamp is cleared, the library is fetched and the
     * generation moves once, and from then on it is a chosen library like any other (its writes move the generation).
     * Unticking a library, added or chosen, either holds it (left out of [keep], with a hold in [holds]: its rows stay
     * until the hold ends, and a held library loses its stamp, so it is never being added and never lands) or deletes
     * it (left out of [keep] and [holds]).
     *
     * - A library in [keep] has no hold. One not saved before is marked pending, to be fetched, with its stamp from
     *   [addStamps] if it has one.
     * - A library given a stamp it did not have (a new add, or the re-tick of a held or earlier library) is marked
     *   pending and its checkpoint deleted, in the same transaction, so it is read again from the start. A library in
     *   [keep] that [addStamps] does not name keeps the stamp it has. Only a library with no stamp is ever marked
     *   fetched by the sync: [landAdd] lands an add. A new stamp for a chosen library that has landed (not new, not
     *   held, not being added) throws [IllegalArgumentException] and changes nothing.
     * - [holds] gives, for a library leaving [keep], the moment until which its rows are kept (a repair of the days
     *   that used it reads them); a library left out of [keep] and [holds] keeps the hold it has. A held library has no
     *   stamp (a stamp it had is cleared), and is kept by its hold alone. A hold at or before
     *   [nowMs] has expired, and the library's rows go. A stamp outside [keep], and a hold inside it or for a library
     *   not saved, are ignored. When the device clock is far past the last successful sync (the history purge's
     *   forward-jump guard), no hold expires in that call.
     * - A series row of a library whose rows go, that a live episode of a library that stays still names, moves to
     *   that library first (the smallest such ID), so a series shared by two libraries is not lost.
     *
     * [contentGeneration] moves only when this deletes a library's rows (an unticked library, a hold that expired, or
     * an add dropped after its walk wrote rows, which may have moved in from a chosen library), once per call.
     * Ticking a library (pending, with a stamp), setting or clearing a hold, and dropping an add that holds no row
     * move nothing.
     */
    suspend fun applySelection(
        account: LibraryAccount,
        keep: Set<ItemId>,
        addStamps: Map<ItemId, Long> = emptyMap(),
        holds: Map<ItemId, Long> = emptyMap(),
        nowMs: Long,
    )

    /**
     * Lands the add of [library] that [applySelection] stamped with [stamp] (spec 26), once its walk has ended: in one
     * transaction, when the library still has that stamp and the proof that its walk under that stamp ended (schema
     * 11: the add walk's last transaction records it), the stamp and the proof are cleared, the library is marked
     * fetched and [contentGeneration] moves once (the rows its walk wrote moved nothing, and now become a day's
     * inputs). It returns true then. With any other stamp, none (already landed, held, or never added), no proof, or
     * no such library, nothing changes and it returns false, so a landing that lost a race with a newer tick or an
     * untick does no harm, and an add whose walk did not end never lands.
     */
    suspend fun landAdd(
        account: LibraryAccount,
        library: ItemId,
        stamp: Long,
    ): Boolean

    /** The chosen libraries that have not been fully fetched yet. */
    suspend fun pendingLibraries(account: LibraryAccount): Set<ItemId>

    /**
     * Every library row [account] keeps (spec 26, schema 11), in ID order: chosen, being added and held, with all of
     * its lifecycle. Another account's rows are never in it. A read of the current state, for the selection's own
     * decisions (which adds are proven, which libraries a pass leaves out); never for building a day.
     */
    suspend fun storedLibraries(account: LibraryAccount): List<StoredLibrary>

    /**
     * Reverts the add of [library] under [stamp] whose walk was never proven to end (spec 26, schema 11): in one
     * transaction, only while the library still has that stamp, has no proof for it and no hold, the stamp is cleared,
     * the library is pending again (not fetched) and marked to be read again from the start with no stamp, and its
     * checkpoint goes. The rows its walk wrote become a chosen library's, so [contentGeneration] moves once when it
     * holds any. It returns true then. A proven add (it lands instead), another stamp, none, a hold, no such library,
     * or an account that is not the signed-in one change nothing and give false.
     */
    suspend fun revertUnproven(
        account: LibraryAccount,
        library: ItemId,
        stamp: Long,
    ): Boolean

    /**
     * Where each of the [gone] items (deleted, so kept as tombstones for 30 days) came back under a new id (spec 26),
     * found only among the live rows of [libraries], the TV's playable libraries. Matching is conservative, and the
     * first rule that finds any candidate decides:
     * 1. A shared identity id: the provider ids `imdb`, `tmdb` and `tvdb` only (never another key, such as a
     *    collection's), with no identity key on both sides that disagrees.
     * 2. An episode of the same series with the same season and episode number (a series that came back under a new id
     *    is found the same way, by a shared identity id, else by its name when exactly one live series has it).
     * 3. A film of the same title and year.
     *
     * A disagreeing identity id rules a candidate out of rules 2 and 3 (the name fallbacks), and when it rules out one
     * of several candidates, none is taken. Each match also needs a runtime within 2 minutes or 2%, and only when
     * exactly one live item fits and no other gone item claims it or saw it. A gone id with no row, or one still live,
     * is absent from the result. The caller still checks a match against the channel's rules and holds.
     */
    suspend fun successors(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        gone: Set<CanonicalId>,
    ): Map<CanonicalId, CanonicalId>
}

/**
 * One library row the cache keeps (spec 26, schema 11), as [LibraryRepository.storedLibraries] reads it. [fetched] is
 * false until the sync has read all of it. [addStamp] is set while it is being added, and [walkedStamp] equals it once
 * that add's walk has ended (the proof [LibraryRepository.landAdd] needs). [heldUntilMs] is set while it is held:
 * unticked, its rows kept until then. [rewalkPending] marks a chosen library whose unproven add was reverted
 * ([LibraryRepository.revertUnproven]): it is read again from the start, and the mark goes when that walk ends.
 */
data class StoredLibrary(
    val id: ItemId,
    val fetched: Boolean,
    val addStamp: Long?,
    val walkedStamp: Long?,
    val heldUntilMs: Long?,
    val rewalkPending: Boolean,
)

/** Whether a [TitleHit] is a show or a film. */
enum class TitleKind { Show, Film }

/** A show or film found by name; [year] is the film's production year, null for a show or when unknown. */
data class TitleHit(
    val id: CanonicalId,
    val name: String,
    val kind: TitleKind,
    val year: Int?,
)
