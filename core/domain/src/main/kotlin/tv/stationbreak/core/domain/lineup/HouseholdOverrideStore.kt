// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.flow.Flow
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.ordering.fnv1a64

/** One row of a household's list: the movie, series or episode [id] and what the household did to it. */
data class OverrideEntry(
    val id: CanonicalId,
    val override: TitleOverride,
)

/** What a change of a household's list came to. */
enum class OverrideResult {
    Saved,

    /** The list does not allow it: a title marked explicit cannot be moved onto a young band. Nothing changed. */
    Refused,

    /** It could not be written. Nothing changed. */
    Unavailable,
}

/**
 * A household's overrides (#991): at most one per title, by item or series ID. Immutable; every change returns the new
 * list. This is the one place the list's own rule lives, so a store cannot differ from another.
 *
 * Nothing in it is a title or a name, and nothing leaves the TV: it is never written to the server.
 */
class HouseholdOverrideList private constructor(
    val overrides: Map<CanonicalId, TitleOverride>,
) {
    val isEmpty: Boolean get() = overrides.isEmpty()

    /** The rows, by ID. */
    val entries: List<OverrideEntry>
        get() = overrides.entries.sortedBy { it.key.value }.map { OverrideEntry(it.key, it.value) }

    /**
     * This list with [override] on [id], replacing what was there; null when it may not be: a title marked explicit
     * cannot be moved onto a young band (undo the mark first), the same hard limit the engine keeps
     * (`HouseholdOverrides.canPlace`), and a hide over such a title keeps the mark
     * ([TitleOverride.HideMarkedExplicit]), so hiding cannot get round the limit.
     */
    fun with(
        id: CanonicalId,
        override: TitleOverride,
    ): HouseholdOverrideList? {
        val now = overrides[id]
        val markedExplicit =
            now == TitleOverride.Place(HouseholdPlacement.Explicit) || now == TitleOverride.HideMarkedExplicit
        val toYoung = override is TitleOverride.Place && override.placement.young
        val stored =
            if (override == TitleOverride.Hide && markedExplicit) TitleOverride.HideMarkedExplicit else override
        return if (markedExplicit && toYoung) null else HouseholdOverrideList(overrides + (id to stored))
    }

    /**
     * This list without [entry], or itself when it holds no such row (a row that changed since is not removed). A
     * hide over an explicit mark gives the mark back; anything else goes back to its natural place.
     */
    fun without(entry: OverrideEntry): HouseholdOverrideList =
        when {
            overrides[entry.id] != entry.override -> {
                this
            }

            entry.override == TitleOverride.HideMarkedExplicit -> {
                HouseholdOverrideList(overrides + (entry.id to TitleOverride.Place(HouseholdPlacement.Explicit)))
            }

            else -> {
                HouseholdOverrideList(overrides - entry.id)
            }
        }

    /**
     * [generation] (the library's content generation) as the day build must key it with this list: itself when the
     * list is empty, so a household with no overrides keys exactly as before; otherwise a number of both, which moves
     * when either does, so what was built or planned from a snapshot without the change is built again.
     */
    fun keyed(generation: Long): Long = if (isEmpty) generation else mixed(generation)

    private fun mixed(generation: Long): Long = fnv1a64("$generation|${canonicalText()}".encodeToByteArray()).toLong()

    private fun canonicalText(): String =
        entries.joinToString(";") { (id, override) ->
            "${id.value}=" + if (override is TitleOverride.Place) override.placement.name else override.toString()
        }

    override fun equals(other: Any?): Boolean = other is HouseholdOverrideList && other.overrides == overrides

    override fun hashCode(): Int = overrides.hashCode()

    // Ids only: it never shows what the household did.
    override fun toString(): String = "HouseholdOverrideList(size=${overrides.size})"

    companion object {
        val EMPTY = HouseholdOverrideList(emptyMap())

        /** The list of [entries]; a later row for the same ID wins. */
        fun of(entries: Iterable<OverrideEntry>): HouseholdOverrideList {
            val byId = entries.associate { it.id to it.override }
            return HouseholdOverrideList(byId)
        }
    }
}

/**
 * Where a household's title overrides are kept (#991): per [LibraryAccount], so two accounts on one TV hold their own,
 * on this TV only. Never the shared starter catalog, never the repo and never the media server. A change reaches the
 * lineup through [HouseholdOverlay], which keys the day build on the list, and [changes], which tells the refresher.
 *
 * Nothing here throws for a storage fault: a read that cannot be answered is [HouseholdOverrideList.EMPTY] (and is not
 * remembered, so the next read tries again), and a write says in its [OverrideResult] whether it reached storage.
 */
interface HouseholdOverrideStore {
    /**
     * An account whose list was changed and stored, once per change. The lineup refresher listens: the day build
     * keys on the list ([HouseholdOverlay]), so the lineup is behind then and is planned again.
     */
    val changes: Flow<LibraryAccount>

    /** [account]'s list now. */
    suspend fun load(account: LibraryAccount): HouseholdOverrideList

    /**
     * Replaces [account]'s list with what [change] makes of the stored one, in one write; [change] returns null to
     * refuse ([OverrideResult.Refused]) and the stored list itself when there is nothing to do. One writer at a time:
     * [change] sees the list the write replaces.
     */
    suspend fun edit(
        account: LibraryAccount,
        change: (HouseholdOverrideList) -> HouseholdOverrideList?,
    ): OverrideResult

    /** Puts [id] on the ignore list: the scheduler never schedules it, or, for a series, it or its episodes, again. */
    suspend fun hide(
        account: LibraryAccount,
        id: CanonicalId,
    ): OverrideResult = edit(account) { it.with(id, TitleOverride.Hide) }

    /**
     * Takes [id] off the ignore list (a title that was marked explicit is marked again); a title that is not hidden
     * is left as it is.
     */
    suspend fun unhide(
        account: LibraryAccount,
        id: CanonicalId,
    ): OverrideResult =
        edit(account) { list ->
            list.overrides[id]?.takeIf { it.hides }?.let { list.without(OverrideEntry(id, it)) } ?: list
        }

    /** Moves [id] to [band]. A title marked explicit is [OverrideResult.Refused] a young band. */
    suspend fun moveToBand(
        account: LibraryAccount,
        id: CanonicalId,
        band: NumberBand,
    ): OverrideResult = edit(account) { it.with(id, TitleOverride.Place(band.placement())) }

    /** Marks [id] explicit: After Hours. */
    suspend fun markExplicit(
        account: LibraryAccount,
        id: CanonicalId,
    ): OverrideResult = edit(account) { it.with(id, TitleOverride.Place(HouseholdPlacement.Explicit)) }

    /** Removes [entry] if the list still holds exactly it: the title goes back to its natural place. */
    suspend fun undo(
        account: LibraryAccount,
        entry: OverrideEntry,
    ): OverrideResult = edit(account) { it.without(entry) }
}

/** The placement of a band a parent picked ([NumberBand] names are [HouseholdPlacement]'s). */
fun NumberBand.placement(): HouseholdPlacement =
    when (this) {
        NumberBand.Tots -> HouseholdPlacement.Tots
        NumberBand.Kids -> HouseholdPlacement.Kids
        NumberBand.Teens -> HouseholdPlacement.Teens
        NumberBand.Adults -> HouseholdPlacement.Adults
    }

/** The band a placement names, or null for [HouseholdPlacement.Explicit]: After Hours is no band. */
fun HouseholdPlacement.band(): NumberBand? = NumberBand.entries.firstOrNull { it.placement() == this }
