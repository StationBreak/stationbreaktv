// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind

/**
 * The household title chip (#991): what it offers on a movie or an episode ([offer]), and what an action does
 * ([apply]). Hide and unhide are free; moving to a band and marking explicit are Pro, and a free viewer sees them as an
 * upsell only while the store is [offered] (the channel builder's rule). Every change goes through the household's
 * [store], so the hard limit lives in one place, and the chip never offers a move it would refuse.
 *
 * With a Family Mode PIN set, an action needs it ([ChipAnswer.NeedsPin]) unless the grace window runs; a correct PIN
 * opens the window and each action renews it. With no PIN set an action is a plain selection. The PIN is checked by the
 * Family Mode lock, so its counting and lockout apply here as everywhere; the chip never turns the lock off (see
 * [ChipPin]).
 *
 * Nothing here logs, and nothing names a title.
 */
class TitleChip(
    private val store: HouseholdOverrideStore,
    private val accounts: Flow<LibraryAccount?>,
    private val gate: ChipPin,
    private val pro: ProEntitlement,
    private val offered: StateFlow<Boolean>,
) {
    /** The chip for [subject], or null with no signed-in account. */
    suspend fun offer(subject: ChipSubject): ChipOffer? {
        val account = accounts.first() ?: return null
        return offerOf(subject, store.load(account))
    }

    /**
     * Does [action] on [scope] of [subject], asking for the PIN first when one is set and no grace window runs: with
     * [pin] null that answers [ChipAnswer.NeedsPin]; with the PIN it is checked, and a right one opens the window.
     */
    suspend fun apply(
        subject: ChipSubject,
        scope: ChipScope,
        action: ChipAction,
        pin: String? = null,
    ): ChipAnswer {
        val account = accounts.first()
        val id = subject.idOf(scope)
        return when {
            account == null -> ChipAnswer.Unavailable
            id == null -> ChipAnswer.Done(OverrideResult.Refused)
            else -> attempt(account, id, Request(subject, scope, action), pin)
        }
    }

    private suspend fun attempt(
        account: LibraryAccount,
        id: CanonicalId,
        request: Request,
        pin: String?,
    ): ChipAnswer {
        val stopped = vetted(account, request) ?: gate.check(pin)
        if (stopped != null) return stopped
        val result = change(account, id, request.action)
        // A saved change inside the window starts it over; one refused or not written does not, and with no PIN set
        // there is no window to start.
        if (result == OverrideResult.Saved) gate.renew()
        return ChipAnswer.Done(result)
    }

    // The answer that refuses [action] before any PIN is asked for, or null when the menu allows it.
    private suspend fun vetted(
        account: LibraryAccount,
        request: Request,
    ): ChipAnswer? {
        if (request.action.needsPro && !pro.pro.value) return ChipAnswer.ProRequired
        val menu = offerOf(request.subject, store.load(account)).menus[request.scope]
        return if (menu == null || !menu.allows(request.action)) ChipAnswer.Done(OverrideResult.Refused) else null
    }

    /**
     * The household's marks, by item or series ID, now and at each change of its list: what the guide's panel and the
     * info panel show of a title. Empty with no signed-in account.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun marks(): Flow<Map<CanonicalId, ChipMark>> =
        accounts.flatMapLatest { account ->
            if (account == null) {
                flowOf(emptyMap())
            } else {
                store.changes
                    .filter { it == account }
                    .onStart { emit(account) }
                    .map { markedBy(store.load(account)) }
            }
        }

    private fun markedBy(list: HouseholdOverrideList): Map<CanonicalId, ChipMark> =
        list.overrides.mapValues { (_, override) ->
            val menu = ChipMenu.of(override, limited = true, pro = false, offered = false)
            ChipMark(menu.state, menu.placedOn)
        }

    private fun offerOf(
        subject: ChipSubject,
        list: HouseholdOverrideList,
    ): ChipOffer {
        val series = subject.seriesId
        val seriesOverride = series?.let { list.overrides[it] }
        val own = list.overrides[subject.id]
        val hard = !subject.factsKnown || hardLimited(subject)
        val isPro = pro.pro.value
        val itemMenu =
            if (own == null && seriesOverride?.hides == true) {
                ChipMenu(ChipState.HiddenWithSeries, null, emptyList(), emptyList())
            } else {
                val limited = hard || marksExplicit(own) || marksExplicit(seriesOverride)
                ChipMenu.of(own, limited, isPro, offered.value)
            }
        val menus = mutableMapOf(ChipScope.Item to itemMenu)
        if (series != null) {
            val limited = hard || marksExplicit(seriesOverride)
            menus[ChipScope.Series] = ChipMenu.of(seriesOverride, limited, isPro, offered.value)
        }
        val start = if (itemMenu.state == ChipState.HiddenWithSeries) ChipScope.Series else ChipScope.Item
        return ChipOffer(menus.keys.toList(), menus, start)
    }

    private fun marksExplicit(override: TitleOverride?): Boolean =
        override == TitleOverride.Place(HouseholdPlacement.Explicit) || override == TitleOverride.HideMarkedExplicit

    private suspend fun change(
        account: LibraryAccount,
        id: CanonicalId,
        action: ChipAction,
    ): OverrideResult =
        when (action) {
            ChipAction.Hide -> store.hide(account, id)
            ChipAction.Unhide -> store.unhide(account, id)
            ChipAction.MarkExplicit -> store.markExplicit(account, id)
            is ChipAction.MoveTo -> store.moveToBand(account, id, action.band)
            ChipAction.Restore -> store.edit(account) { list -> restored(list, id) }
        }

    // A move or an explicit mark goes; a hide is not this action's, and is left alone.
    private fun restored(
        list: HouseholdOverrideList,
        id: CanonicalId,
    ): HouseholdOverrideList {
        val placed = list.overrides[id] as? TitleOverride.Place ?: return list
        return list.without(OverrideEntry(id, placed))
    }

    // What one [apply] asks for, carried together to the checks.
    private class Request(
        val subject: ChipSubject,
        val scope: ChipScope,
        val action: ChipAction,
    )
}

/**
 * Whether the title [subject] describes is under the hard limit (the engine's own rule, [RatingTier.hardLimited]):
 * rated R, NC-17 or TV-MA, or carrying an adult genre. It reads what the server said of the title; the engine reads
 * the library's own tags too, and ignores a young placement it finds forbidden, so this is the chip's best view of it.
 */
internal fun hardLimited(subject: ChipSubject): Boolean {
    val episode = subject.seriesId != null
    val item =
        ScheduleItem(
            id = subject.id,
            kind = if (episode) ScheduleItemKind.Episode else ScheduleItemKind.Movie,
            runtimeMs = 1L,
            createdAtMs = 0L,
            deletedAtMs = null,
            premiereDate = null,
            productionYear = null,
            seriesId = subject.seriesId,
            seasonNumber = null,
            episodeNumber = null,
        )
    val entry =
        RuleItem(
            item = item,
            libraryId = subject.id,
            seasonId = null,
            officialRating = subject.rating,
            genres = subject.genres,
            tags = emptyList(),
        )
    val series =
        subject.seriesId?.let { RuleSeries(it, subject.seriesRating, genres = emptyList(), tags = emptyList()) }
    return RatingTier.hardLimited(entry, series)
}
