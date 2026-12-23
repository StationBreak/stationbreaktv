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
import tv.stationbreak.core.domain.kids.KidsLock
import tv.stationbreak.core.domain.kids.PinResult
import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind

/**
 * The household title chip (#991): what it offers on a movie or an episode ([offer]), and what an action does
 * ([apply]). Hide and unhide are free; moving to a band and marking explicit are Pro, and a free viewer sees them as an
 * upsell only while the store is [offered] (the channel builder's rule). Every change goes through the household's
 * [store], so the hard limit lives in one place, and the chip never offers a move it would refuse.
 *
 * With a Family Mode PIN set, an action needs it ([ChipAnswer.NeedsPin]) unless the [grace] window runs; a correct PIN
 * opens the window and each action renews it. With no PIN set an action is a plain selection. The PIN is checked by the
 * Family Mode [lock], so its counting and lockout apply here as everywhere; the chip never turns the lock off.
 *
 * Nothing here logs, and nothing names a title.
 */
class TitleChip(
    private val store: HouseholdOverrideStore,
    private val accounts: Flow<LibraryAccount?>,
    private val lock: KidsLock,
    private val pro: ProEntitlement,
    private val offered: StateFlow<Boolean>,
    private val grace: PinGrace,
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
        val account = accounts.first() ?: return ChipAnswer.Unavailable
        val id = subject.idOf(scope) ?: return ChipAnswer.Done(OverrideResult.Refused)
        if (action.needsPro && !pro.pro.value) return ChipAnswer.ProRequired
        val menu = offerOf(subject, store.load(account)).menus[scope]
        if (menu == null || !menu.allows(action)) return ChipAnswer.Done(OverrideResult.Refused)
        authorize(pin)?.let { return it }
        // An action inside the window starts it over; one with no PIN set has no window to start.
        grace.renew()
        return ChipAnswer.Done(change(account, id, action))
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

    // Null when the action may go on; the answer that stops it otherwise.
    private suspend fun authorize(pin: String?): ChipAnswer? {
        if (!lock.state.first().pinSet || grace.isOpen) return null
        if (pin == null) return ChipAnswer.NeedsPin
        return when (val checked = lock.verify(pin)) {
            PinResult.Ok -> {
                grace.open()
                null
            }

            PinResult.NoPin -> {
                null
            }

            is PinResult.Wrong -> {
                ChipAnswer.Wrong(checked.triesLeft)
            }

            is PinResult.LockedOut -> {
                ChipAnswer.LockedOut(checked.remainingMillis)
            }

            PinResult.Unavailable -> {
                ChipAnswer.Unavailable
            }
        }
    }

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
    return RatingTier.hardLimited(entry, null)
}
