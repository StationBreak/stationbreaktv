// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.engine.HouseholdOverrides
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleItem
import kotlin.time.Instant

/**
 * The library as one household sees it (#991): [library] with that account's hides and placements laid over
 * everything the lineup reads from it ([HouseholdOverrides.apply]), so the planner, the day build, the previews and the
 * repair see one list and none keeps a copy of the rule.
 *
 * It also moves the content generation ([HouseholdOverrideList.keyed]) when the household's list is not empty and
 * changes. Every cache of the day build keys on that generation (the snapshot cache, the built days in memory and on
 * disk, the lineup's `plannedGeneration`), so a hide or a move builds the next day and plans the lineup again, as a
 * sync that changed the library does. The day on air is not built again (ADR-0023): the repair takes the titles out of
 * what is left of it (`HouseholdRepair`, #1611). With no list, the generation, and so every key, is the library's own.
 *
 * Everything else is the library's. The list is read on each call from [overrides]: after the first read it is
 * served from memory, but each read still waits for the store's lock.
 */
class HouseholdOverlay(
    private val library: LibraryRepository,
    private val overrides: HouseholdOverrideStore,
) : LibraryRepository by library {
    // A caller must read the generation before the snapshot it keys, as the library contract requires, so a change
    // between the two leaves the snapshot newer than its key, never older. This only adds the list to the number.
    override suspend fun contentGeneration(account: LibraryAccount): Long =
        overrides.load(account).keyed(library.contentGeneration(account))

    override suspend fun ruleSnapshot(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        cutoff: Instant,
    ): RuleSnapshot = library.ruleSnapshot(account, libraries, cutoff).overlaid(account)

    override suspend fun ruleSnapshots(
        account: LibraryAccount,
        selections: List<Set<ItemId>>,
        cutoff: Instant,
    ): List<RuleSnapshot> {
        val list = overrides.load(account).overrides
        return library.ruleSnapshots(account, selections, cutoff).map { HouseholdOverrides.apply(it, list) }
    }

    override suspend fun scheduleItems(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        cutoff: Instant,
    ): List<ScheduleItem> = library.scheduleItems(account, libraries, cutoff).visible(account)

    // A repair's record may still name an item the household has hidden since: it is not given back.
    override suspend fun scheduleItemsOf(
        account: LibraryAccount,
        ids: Set<CanonicalId>,
        cutoffMs: Long,
    ): List<ScheduleItem> = library.scheduleItemsOf(account, ids, cutoffMs).visible(account)

    override suspend fun visibleItems(
        account: LibraryAccount,
        items: List<ScheduleItem>,
    ): List<ScheduleItem> = items.visible(account)

    private suspend fun RuleSnapshot.overlaid(account: LibraryAccount): RuleSnapshot =
        HouseholdOverrides.apply(this, overrides.load(account).overrides)

    private suspend fun List<ScheduleItem>.visible(account: LibraryAccount): List<ScheduleItem> =
        HouseholdOverrides.visible(this, overrides.load(account).overrides)
}
