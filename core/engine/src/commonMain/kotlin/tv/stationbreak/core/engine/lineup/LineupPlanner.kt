// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.PoolEvaluator
import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.airableRuntimeMs
import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.CollectionNames
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.rules.AdultMark
import tv.stationbreak.core.rules.ChannelRules

/**
 * Chooses and keeps current an account's channel lineup (spec 12, "Choosing the lineup"). Pure: the same inputs give
 * the same lineup.
 *
 * Known effects, accepted for now:
 * - An unedited starter stored without `alignToGrid` is set to false (back to back) once, on the next start or
 *   refresh after the update (the refresher plans for it even when the library has not changed). What is on now
 *   changes at once, and each TV switches at its own next start, so two TVs can differ until both have started.
 * - Rules resolved again (on a synced call or from a newer catalog) start at the next broadcast-day start, the
 *   `boundaryMs` the caller gives: the starter keeps its previous rules for the days before it
 *   (`ChannelSource.Starter.withNewRules`), so today's schedule never changes under the viewer. A change of the curated
 *   on-set is recorded in the lineup's basis the same way (`withBasisFor`). The exceptions apply at once: the back to
 *   back fix of an old file, and a viewer's reset.
 * - Starters that keep previous rules are the keepers: first the protected ones, then the switched-on starters, by
 *   channel number (then recipe key), the two together at most [LineupDefaults.KEEPER_COPIES]; then the withholding
 *   ones (an unedited hidden starter, or an unedited opt-in one not on: the leftovers withhold their pools for the day
 *   under their rules for it; the opt-in ones first), up to the room the file has left (`keeperRoom`:
 *   [RecipeResolver.MAX_CATALOG_STARTERS] + [LineupDefaults.KEEPER_COPIES] copies in all, the bound
 *   `RecipeResolver.STARTER_RULES_BUDGET_BYTES` is sized for, less one for each starter the plan ends with, a newer
 *   catalog's added recipes included). In every group, only a starter whose rules fit the per-copy budget is a keeper.
 *   Only a keeper is ever given a copy. A protected starter (D1, spec 23: a member of a pending curation basis, or an
 *   unedited starter on the air today whose rules for today are programmed) is one today's curation reads: they are
 *   keepers first, so they take new rules at the boundary (`withNewRules`) and never drop their previous rules before
 *   it. A starter that is not a keeper takes new rules at once and has any previous ones dropped (`withRulesNow`): one
 *   on the air beyond the keeper bound (more than [LineupDefaults.KEEPER_COPIES] on): what it
 *   airs today, and for a programmed one the homes it wins, can change in the middle of the day; one of any group whose
 *   rules are above the per-copy budget (rules from an older app that resolved without one): the same, for what it airs
 *   or withholds; a withholding one beyond the room (many hidden starters on a full lineup): what the leftovers
 *   withhold can shift once in the middle of a day; one that is not on, not withholding and not in a pending basis
 *   (nothing of it airs or is withheld today); and one that starts at the boundary (it airs nothing before). A shelved
 *   starter that switches on takes its new rules at once too. The same mid-day change can follow a quiet plan, with
 *   nothing resolved again: a renumber or a switch-on can move a starter that holds previous rules out of the keepers
 *   (the protected ones, then the switched-on ones by number, up to [LineupDefaults.KEEPER_COPIES]), and the plan
 *   then drops them (`withoutPrevious`), so it airs its newer rules from that moment.
 * - A starter the viewer switches on in the middle of a day airs from now (`onSinceMs`). A programmed one is not in the
 *   basis's on-set, so until the boundary it airs its whole pool: the titles no basis channel homes as its own, and the
 *   titles a basis channel homes as guests (`Curation.lateOn`; never a made-for-kids title on a grown-up channel, and
 *   the anime rule holds), so it is not empty for the day, and the leftovers claim from the basis on-set (spec 23,
 *   A5, F5): their current day does not move, and both can air the same title until the boundary. A starter that is
 *   not programmed claims its day pool at once, so the leftovers' current day moves once for it.
 * - The planner selects by identity (`Selection.select`, spec 23) on every plan, under the boundary's "Use my
 *   collections" flag; every recipe of the catalog is themed.
 *   A refresh switches nothing on in the middle of a day: an untouched shelved starter the selection picks is on from
 *   the boundary (`onSinceMs` is the boundary, a time ahead, and it is not on the air before it: `leavesAtMs` in
 *   reverse), so today's on-set, kept in the basis, never has it and the next day's does. Not picked again before
 *   then, or switched off by the viewer, it goes back on the shelf, having never aired. The first choice switches its
 *   picks on at once (nothing has aired). An untouched starter on the air
 *   that the selection leaves out stays on until the boundary (`leavesAtMs`) and then goes to the shelf
 *   (`Lineup.rolled`); picked again before then, it stays. Ties between channels follow each recipe's number, as in
 *   the day build, never the channel's. A starter on the air that the viewer chose
 *   (switched on or renumbered) is pinned: never shelved, and a leaving time is cleared; an edited one is never
 *   touched. The planner's own picks are capped at [LineupDefaults.PLANNER_PICKS] (the seat rule, ADR-0023): a
 *   starter the viewer only touched (renumbered, swapped, or switched off and on again as an undo) is a ranked pin,
 *   and inside the top of the selection's one order takes one of those seats. A starter the viewer added (switched on
 *   while the planner had not picked it: [ViewerChoice.Added]) takes part in the homing, is never ranked and takes
 *   no seat wherever its score falls, so the room is always the planner's own picks, short only when too few
 *   starters qualify (one the homing to the added ones thins below the bar is shelved, with no free starter left to
 *   replace it). A custom channel, an edited starter, an opt-in starter, the leftovers, an added starter and a pinned
 *   starter outside the top cost no seat, so the lineup is the picks plus those. A shelved starter the viewer chose
 *   or edited is not switched on by the planner, but gets its reason. A starting pick the planner takes back is put
 *   on the shelf with the time of that plan, never one ahead: only the viewer's switch-off of a pick waiting for the
 *   boundary leaves a Shelf starter whose start is still ahead, which is how a later switch-on is told to be the
 *   undo of it.
 * - What the curation reads of a recipe besides the rules (its themes, tags, studios and format, for the fit score)
 *   is not frozen for the day: a catalog update can move today's homes on the curated channels. Every app build
 *   rebuilds the days anyway (`PersistedDays`), so this is the same once-per-update change.
 * - Whether a channel is on the air on a day is decided by the day ([LineupDay]: `startsAfter`, `leavesBy`,
 *   `isCuratedOn`), the rule the day build reads too. A clock that jumps backwards over a day start below a channel's
 *   `onSinceMs` makes a started channel look as if it starts later: it has an empty day, and a viewer's switch-off
 *   shelves it rather than hiding it. It recovers once the clock passes that day start again.
 * - While a newer catalog waits for a full collection pass, no starter switches on or leaves, whatever catalog the
 *   lineup is on (`PlannerSelection.modeOf`): the swap from catalog 2 waits whole.
 * - A lineup read from a file before version 3 has the viewer's choices inferred once, before its first selection (the
 *   catalog swap) and anything else of the newer catalog (A7, E7, `withInferredChoices`): an unedited starter on the
 *   air that is opt-in or outside the older planner's top is the viewer's (touched, never added: the inference makes
 *   no addition, so an old file's switch-on that later drifts into the top takes a seat as it did). A starter the older
 *   planner put on that no longer fills reads as the viewer's too, and is pinned. The inference reads the library as
 *   it is at that plan, on
 *   each TV, so two TVs that swap on different days can infer differently (per-TV history). It can miss both ways:
 *   too many pinned is accepted (the viewer can switch them off); too few means a viewer's switch-on from before the
 *   swap that sat inside the older top reads as the planner's, and a later selection can shelve it (recoverable:
 *   switching it on again pins it).
 * - A hidden starter holds back from the leftovers what its CURRENT recipe would air (its rules for the day), so a
 *   catalog update can narrow what it holds back, from the next day (owner accepted 2026-11-04; ADR-0023).
 * - The planner's homing (the selection and the shelved starters' reasons) reads the snapshot of this plan without the
 *   channels' rating ceilings, while a day is built from the snapshot at its cut-off and under its ceilings: a channel
 *   the selection judged full enough can air thinner than judged.
 * - The guide window past the next 06:00 shows the days as the lineup holds them until the background roll writes the
 *   new revision at the boundary (`Lineup.rolled`): a change waiting for the boundary shows there only from then.
 * - A downgrade to the build before the day-boundary machinery reads no `onSinceMs` ahead as a start: a starter
 *   switched on for the boundary airs at once there.
 * - A newer catalog that retires a curated recipe changes today's curated on-set at once: the day build curates only
 *   recipes of the app's catalog (`isCuratedOn`), and the starter freezes as a custom channel, so no basis covers
 *   it. One that moves a recipe's ordering in or out of the curated order waits for the boundary only on a keeper
 *   (previous rules); on any other starter it applies at once. A boundary for both is future work. Catalog 3 retires
 *   no recipe, and its move of every recipe into the curated order reaches the starters on the air as keepers.
 * - The viewer's number override always holds. A new recipe treats both default and override numbers as taken, so
 *   when its default is held by a viewer's override it joins the shelf with no number, and never shares one.
 */
object LineupPlanner {
    /**
     * The lineup after a library sync.
     *
     * Until a lineup is finalised it is chosen afresh at [standardOffsetMinutes]. The first choice waits for a full
     * collection pass (`collectionsSynced`), so every recipe's collection hints resolve before it ranks and the same
     * library gives every TV the same lineup; until then the lineup has no channels. With [withoutCollections] it does
     * not wait: a collection pass that never completes would otherwise keep the lineup empty, or on an old catalog,
     * for good. The caller decides when that is (the planner stays pure and only obeys). The choice is made with the
     * collection names it was given (none, if no pass has run), and a pass that lands later reaches the starters
     * through the hint pass below. A snapshot with no items (a library not synced yet) chooses nothing either. A kid
     * recipe fills only with what is made for children (the kid hold, ADR-0019). Otherwise the first choice
     * finalises, however few recipes fill (#1246): the leftovers channels are switched on, and the best
     * [LineupDefaults.PLANNER_PICKS] recipes are chosen by identity (`Selection.select`; the leftovers and the kept
     * channels cost no place): "filling" means qualifying once every title has its home. Every other recipe goes on
     * the shelf at its default number, carrying its [ShelfReason] (NoNumber for one without a number).
     *
     * A finalised lineup keeps its offset, its numbers and every switched-on or hidden channel's state. A shelved,
     * unedited starter is selected again ([PlannerSelection]): the candidates are the unedited, numbered starters
     * not hidden that are not opt-in or that the viewer switched on (pinned); the room
     * is [LineupDefaults.PLANNER_PICKS] places, of which only a pinned starter inside the top of the one order of free
     * and pinned starters takes one (the leftovers, own channels, edited, opt-in and outside-top pinned starters take
     * none); an untouched starter left out is shelved at [boundaryMs], with its
     * reason, and every shelved starter carries a current reason. On every call with a full collection pass
     * (`collectionsSynced`) each unedited starter that is on or on the shelf, or hidden and opt-in, is resolved
     * again from its recipe, keeping its seed and timing, so a collection that appears later reaches it. A call
     * without one resolves no channel again, apart from a starter it switches on. A newer catalog refreshes unedited
     * starters (keeping seed and timing), freezes starters whose recipe left as custom channels and shelves new
     * recipes (with no number when theirs is taken). A newer catalog is applied only with a full collection pass (or
     * [withoutCollections]); until then the lineup keeps its catalog version. A leftovers channel whose key is in the
     * catalog takes its rating ceiling from it on every call, deferred catalog or not. A catalog older than the
     * lineup's changes nothing.
     *
     * Each recipe is resolved at most once per call, and each channel's pool is evaluated at most once per call for
     * each set of rules it is weighed with: on a day the "Use my collections" flag differs between today and the
     * boundary, a pool whose rules the flag changes is evaluated under both, and only then.
     *
     * A first choice can be made around [kept] channels (a reset keeps the viewer's own channels; the caller picks
     * them, and for a lineup not yet finalised, whose own channels a first choice replaces, it passes the ones to
     * keep). They go into the lineup as they are. Their numbers count as taken: a catalog channel whose default one is
     * held takes the first number free in its own band, or (a starter) goes on the shelf with no number when that band
     * is full. A leftovers channel is always on, so it never goes on the shelf for that: it takes any free number it
     * may use, its own band first and then, for the grown-up one, the other bands up to 599 (the kids one stays in the
     * Kids band, being a kid channel; only if that band is full too has it no number).
     * The kept channels sit on top and cost the planner no place: it picks [LineupDefaults.PLANNER_PICKS] starters
     * whatever they are, so a reset and the boundary after it agree. The leftovers channels are always switched on (the
     * "Odds and ends" decision), so the lineup can hold more.
     * A finalised lineup ignores [kept]: it is planned from its own channels. [movedNotices] are the pending notices of
     * a lineup a reset replaces (#1097): those of the kept channels go on to the new one.
     *
     * "Use my collections" is a setting, and a plan keeps it: a lineup not yet finalised keeps its own flag (and, while
     * it waits, its basis); the first choice ranks under the flag and applies it at once, with no basis, as a reset
     * does (nothing chosen has aired yet). A lineup planned from nothing ([current] null) takes [useMyCollections] (a
     * reset passes the flag of the lineup it replaces; a new account has the default, on).
     *
     * [keptReasons], with [snapshotGeneration] (the content generation [snapshot] was read at), lets a refresh that
     * selects reuse the kept starters' shelf reasons of the plan before when nothing they are worked out from changed
     * ([KeptReasonsMemo]); without both every such refresh works them out. Either way the reasons are the same.
     */
    @Suppress("LongParameterList")
    fun plan(
        current: Lineup?,
        serverId: CanonicalId,
        userId: CanonicalId,
        standardOffsetMinutes: Int,
        snapshot: RuleSnapshot,
        collections: CollectionNames,
        nowMs: Long,
        boundaryMs: Long,
        catalog: StarterCatalogView = StarterCatalog,
        withoutCollections: Boolean = false,
        kept: List<LineupChannel> = emptyList(),
        useMyCollections: Boolean = true,
        movedNotices: List<MovedNotice> = emptyList(),
        snapshotGeneration: Long? = null,
        keptReasons: KeptReasonsMemo? = null,
    ): Lineup {
        if (current != null) {
            require(current.serverId == serverId && current.userId == userId) { "The lineup is another account's" }
            if (catalog.version < current.catalogVersion) return current
        }
        return if (current == null || !current.finalised) {
            // The flag and basis a first choice keeps: the unfinalised lineup's own, else the one given.
            val held =
                current ?: Lineup(
                    serverId,
                    userId,
                    catalog.version,
                    standardOffsetMinutes,
                    false,
                    emptyList(),
                    movedNotices = movedNotices,
                )
            val setting = if (current == null) held.copy(useMyCollections = useMyCollections) else held
            // The first choice applies the flag at once (`chosen` drops the basis), so it ranks under it for today too.
            val household = setting.useMyCollections
            val planning =
                Planning(
                    serverId,
                    standardOffsetMinutes,
                    snapshot,
                    collections,
                    catalog,
                    nowMs,
                    boundaryMs,
                    household,
                    household,
                )
            firstChoice(planning, userId, withoutCollections, kept, setting)
        } else {
            val offset = current.utcOffsetMinutes
            val household = current.householdFor(boundaryMs)
            val today = current.householdFor(nowMs)
            val planning =
                Planning(
                    serverId,
                    offset,
                    snapshot,
                    collections,
                    catalog,
                    nowMs,
                    boundaryMs,
                    household,
                    today,
                    snapshotGeneration,
                    keptReasons,
                )
            refresh(current, planning, withoutCollections)
        }
    }

    private fun firstChoice(
        p: Planning,
        userId: CanonicalId,
        withoutCollections: Boolean,
        stored: List<LineupChannel>,
        setting: Lineup,
    ): Lineup {
        // The viewer's own channels kept across a reset come in line with the band floors too (#1097).
        val migrated = FloorMigration.apply(stored, p.catalog, MovedNotice.dayOf(p.nowMs))
        val kept = migrated.channels
        val unfinalised =
            Lineup(
                p.serverId,
                userId,
                p.catalog.version,
                p.offset,
                false,
                ordered(kept),
                useMyCollections = setting.useMyCollections,
                curationBasis = setting.curationBasis,
                movedNotices =
                    MovedNotice.live(
                        setting.movedNotices + migrated.notices,
                        kept.mapTo(HashSet()) { it.id },
                        MovedNotice.dayOf(p.nowMs),
                    ),
            )
        // A snapshot with no items is a library not synced yet, not an empty one (#306): nothing is chosen from it.
        val ready = (p.snapshot.collectionsSynced || withoutCollections) && p.snapshot.items.isNotEmpty()
        return if (ready) chosen(p, unfinalised, kept) else unfinalised
    }

    // The first choice proper, made once the collection pass is in (or not waited for) and the library has items. It
    // finalises however few recipes qualify (#1246): the leftovers air the rest, and the selection of every later
    // refresh switches on a recipe that fills once the library grows.
    private fun chosen(
        p: Planning,
        unfinalised: Lineup,
        kept: List<LineupChannel>,
    ): Lineup {
        val keptIds = kept.mapTo(HashSet()) { it.id }
        // A kept channel with a catalog channel's ID (a starter whose recipe left, say) is the one in the lineup.
        val recipes = p.catalog.recipes.filter { LineupIds.starter(it.key) !in keptIds }
        val leftoversRecipes = p.catalog.leftovers.filter { LineupIds.leftovers(it.key) !in keptIds }
        val numbers = p.numbersAround(kept, recipes, leftoversRecipes)
        val rules = recipes.associate { it.key to p.resolve(it) }
        val leftovers =
            leftoversRecipes.map {
                val number = numbers.getValue(LineupIds.leftovers(it.key))
                p.leftoversChannel(it, number, if (number != null) ChannelState.On else ChannelState.Shelf)
            }
        // The planner's picks are capped; the channels kept around them and the leftovers sit on top.
        val choice = PlannerSelection.firstChoice(p, recipes, numbers, rules)
        val starters =
            recipes.map {
                val id = LineupIds.starter(it.key)
                val state = if (id in choice.on) ChannelState.On else ChannelState.Shelf
                val channel = p.starterChannel(it, numbers.getValue(id), state, rules.getValue(it.key))
                val reason = if (state == ChannelState.Shelf) choice.shelf[id] else null
                if (reason != null) channel.copy(shelfReason = reason) else channel
            }
        // The flag applies at once, as on a reset: nothing chosen has aired yet, so there is no day to keep.
        return unfinalised.copy(finalised = true, curationBasis = null, channels = ordered(kept + leftovers + starters))
    }

    private fun refresh(
        lineup: Lineup,
        p: Planning,
        withoutCollections: Boolean,
    ): Lineup {
        // A newer catalog waits for a full collection pass, so its hints resolve against every collection, unless the
        // caller has given up waiting for one. Hints missed that way resolve on the first synced refresh (rehinted).
        val newer = p.catalog.version > lineup.catalogVersion && (p.snapshot.collectionsSynced || withoutCollections)
        // The viewer's choices of a file before version 3 are inferred once, before the first selection (the catalog
        // swap), and before anything else of the newer catalog: from the lineup as the older one left it, under
        // today's rules (A7). A selection never runs with them unknown.
        val mode = PlannerSelection.modeOf(lineup, p, newer)
        val infer = !lineup.viewerChoicesKnown && mode == PlannerSelection.Mode.Select
        val current = if (infer) withInferredChoices(lineup, p) else lineup
        val keepers = previousKeepers(current.channels, protectedStarters(current, p), p, newer)
        // The numbers of a newer catalog first (catalog 8), so everything below sees a lineup on the new numbers; then
        // channels below their band's floor move up, once (#1097).
        val renumbered =
            if (newer) {
                CatalogRenumbering.apply(current.channels, lineup.catalogVersion, p.catalog)
            } else {
                current.channels
            }
        val today = MovedNotice.dayOf(p.nowMs)
        // A newer catalog that still waits renumbers later: those channels keep their numbers until it does (#1115).
        val waiting =
            if (p.catalog.version > lineup.catalogVersion && !newer) {
                CatalogRenumbering.pending(current.channels, lineup.catalogVersion, p.catalog)
            } else {
                emptySet()
            }
        val floored = FloorMigration.apply(renumbered, p.catalog, today, waiting)
        val numbered = floored.channels
        val refreshed = numbered.map { refreshed(backToBack(it), p, newer, it.id in keepers) }
        val withNew = if (newer) refreshed + added(refreshed, p) else refreshed
        val planned =
            when (mode) {
                PlannerSelection.Mode.Select -> PlannerSelection.refreshed(current, withNew, p)
                PlannerSelection.Mode.Hold -> withNew
            }
        val next =
            current.copy(
                catalogVersion = if (newer) p.catalog.version else current.catalogVersion,
                channels = ordered(planned),
                movedNotices =
                    MovedNotice.live(current.movedNotices, planned.mapTo(HashSet()) { it.id }, today) +
                        floored.notices,
            )
        // A change of the curated on-set starts at the boundary: the days before it keep the old one (D1).
        return current.withBasisFor(next, p.nowMs, p.boundaryMs, p.recipeKeys)
    }

    // Starters stored before the app wrote `alignToGrid: false` have no value, which the format reads as the grid. An
    // unedited one is set to back to back, once and whatever the catalog version (the refresh below keeps the stored
    // timing, so it would never get there otherwise). An edited or custom channel is never touched.
    private fun backToBack(channel: LineupChannel): LineupChannel {
        val source = channel.source as? ChannelSource.Starter
        if (source == null || source.edited || source.rules.timing.alignToGrid != null) return channel
        // At once and not at a boundary (F12): old files only. Previous rules, if any, keep the same timing.
        val fixed = source.mapRules { it.copy(timing = it.timing.copy(alignToGrid = false)) }
        return channel.copy(source = fixed)
    }

    // The rules a starter keeps as a custom channel when its recipe leaves the catalog. After Hours stays adult (#984).
    private fun customRulesOf(
        source: ChannelSource.Starter,
        nowMs: Long,
    ): ChannelRules {
        val rules = source.rulesFor(nowMs)
        return if (source.recipeKey == AdultMark.AFTER_HOURS_KEY) AdultMark.marked(rules) else rules
    }

    // A retired recipe's channel as a custom one, keeping the rules of today, so a change waiting for its boundary
    // is not applied to a channel that is frozen. It has no shelf reason. One the viewer never touched is not kept On:
    // it leaves at the boundary (a playing show is never cut, #562), keeps its number (retired), and the viewer can
    // switch it on from the shelf.
    private fun retiredToCustom(
        channel: LineupChannel,
        source: ChannelSource.Starter,
        p: Planning,
    ): LineupChannel {
        val unseen =
            channel.state == ChannelState.On &&
                !source.edited &&
                channel.viewerChoice == ViewerChoice.None &&
                source.recipeKey in p.catalog.retiredKeys
        return channel.copy(
            source = ChannelSource.Custom(customRulesOf(source, p.nowMs)),
            // A custom channel cannot hold the added mark (`canHoldAddedMark`).
            viewerChoice = minOf(channel.viewerChoice, ViewerChoice.Touched),
            leavesAtMs = if (unseen) channel.leavesAtMs ?: p.boundaryMs else null,
            shelfReason = null,
        )
    }

    // Catalog updates and the hint pass of every synced call. Edited, custom and unusable channels are never touched.
    // Only a [keeper] (see [previousKeepers]: the protected starters that hold previous rules come first) keeps
    // previous rules, so a protected starter's rules for today never change in the middle of a day.
    private fun refreshed(
        channel: LineupChannel,
        p: Planning,
        newer: Boolean,
        keeper: Boolean,
    ): LineupChannel =
        when (val source = channel.source) {
            is ChannelSource.Starter -> {
                val recipe = p.recipe(source.recipeKey)
                when {
                    recipe == null -> {
                        if (newer) retiredToCustom(channel, source, p) else channel
                    }

                    source.edited -> {
                        channel
                    }

                    !(newer || rehinted(channel, recipe, p)) -> {
                        // Not resolved again. Only a keeper keeps previous rules (see the known effects); with
                        // nothing to drop the channel is the same instance, so a quiet plan changes nothing.
                        // A protected starter that holds previous rules is a keeper (see [previousKeepers]).
                        if (keeper || source.previousRules == null) {
                            channel
                        } else {
                            channel.copy(source = source.withoutPrevious())
                        }
                    }

                    else -> {
                        val rules = p.reResolved(recipe, source)
                        // Only a keeper (see [previousKeepers]) keeps today's rules until the boundary; any other takes
                        // them at once and the file holds no second copy of it. A protected starter that is not a
                        // keeper exists only with more than KEEPER_COPIES (60) protected, which a day of heavy churn
                        // can still reach (see the known effects).
                        val next =
                            if (keeper) {
                                source.withNewRules(rules, p.nowMs, p.boundaryMs)
                            } else {
                                source.withRulesNow(rules)
                            }
                        channel.copy(source = next)
                    }
                }
            }

            is ChannelSource.Leftovers -> {
                // The catalog's ceiling wins on every call; the stored one counts only once the key has left it.
                // The state is never touched here, and the selection leaves a leftovers channel alone: one the old
                // rule stored on the shelf (`added` at the cap, with a number) is not moved back on. That needs a
                // leftovers recipe added by a newer catalog on a lineup already at the old cap; no such recipe is known
                // to have shipped, so it is not known to be reachable, and the viewer can switch it on.
                // An unchanged ceiling returns the same instance, so a quiet plan stays `===` to the stored channel.
                val recipe =
                    p.catalog.leftovers
                        .firstOrNull { it.key == source.recipeKey }
                        ?.takeIf { it.maxRating != source.maxRating }
                if (recipe != null) channel.copy(source = source.copy(maxRating = recipe.maxRating)) else channel
            }

            is ChannelSource.Custom, is ChannelSource.Unusable -> {
                channel
            }
        }

    // On a synced call an unedited starter that is on or on the shelf is resolved again, so collections that appeared
    // since reach it. Resolution is deterministic: unchanged collection names give equal rules. A hidden one is not,
    // except an opt-in one: what the leftovers withhold for it follows its rules, so they follow the recipe (from the
    // boundary, as a withholding keeper: spec 23, D1).
    private fun rehinted(
        channel: LineupChannel,
        recipe: Recipe,
        p: Planning,
    ): Boolean = p.snapshot.collectionsSynced && (channel.state != ChannelState.UserHidden || recipe.optIn)

    // Catalog channels the lineup does not have yet. A taken default number is left unset rather than shared.
    private fun added(
        channels: List<LineupChannel>,
        p: Planning,
    ): List<LineupChannel> {
        val ids = channels.mapTo(HashSet()) { it.id }
        val taken = channels.flatMapTo(HashSet()) { listOfNotNull(it.defaultNumber, it.numberOverride) }
        val leftovers =
            p.catalog.leftovers.filter { LineupIds.leftovers(it.key) !in ids }.map {
                val number = it.number.takeIf(taken::add)
                // A leftovers channel is always on, whatever else is (no seat of the planner's picks, no cap).
                val state = if (number != null) ChannelState.On else ChannelState.Shelf
                p.leftoversChannel(it, number, state)
            }
        val starters =
            p.catalog.recipes.filter { LineupIds.starter(it.key) !in ids }.map {
                p.starterChannel(it, it.number.takeIf(taken::add), ChannelState.Shelf, p.resolve(it))
            }
        return leftovers + starters
    }

    // Number order (channels without a number last), then ID, so the same lineup is always listed the same way.
    private fun ordered(channels: List<LineupChannel>): List<LineupChannel> =
        channels.sortedWith(compareBy<LineupChannel, Int?>(nullsLast()) { it.number }.thenBy { it.id.value })
}

/**
 * [lineup], read from a file before version 3, with the viewer's choices inferred (spec 23, A7, E7) and
 * [Lineup.viewerChoicesKnown] set. An unedited starter on the air is taken as the viewer's
 * ([ViewerChoice.Touched], never [ViewerChoice.Added]: owner decision, no migration inference, so an old file's
 * pins keep the seat rule they had) when it is opt-in (the planner never switches one on) or outside the top the
 * older catalog's planner would pick: [Planning.ranked] over the unedited, numbered, non-opt-in starters not
 * hidden, each with its rules for today (the older catalog's), on the snapshot this plan reads (the extras taken
 * out, E7), the first `room` of them, where `room` is [LineupDefaults.CAP] less every other channel on the air
 * (the leftovers, the viewer's own channels, edited starters, opt-in ones), as that planner counted it. Known
 * effect, accepted: a starter the older planner put on that no longer fills (or ranks lower now) reads as the
 * viewer's, and is pinned.
 */
private fun withInferredChoices(
    lineup: Lineup,
    p: Planning,
): Lineup {
    val candidates = lineup.channels.mapNotNull { oldTopCandidate(it, p) }
    val candidateIds = candidates.mapTo(HashSet()) { LineupIds.starter(it.first.key) }
    val others = lineup.channels.count { it.state == ChannelState.On && it.id !in candidateIds }
    val room = (LineupDefaults.CAP - others).coerceAtLeast(0)
    val top = p.ranked(candidates).take(room).mapTo(HashSet()) { LineupIds.starter(it.key) }
    val channels =
        lineup.channels.map { channel ->
            val unedited = (channel.source as? ChannelSource.Starter)?.edited == false
            val chosen = unedited && channel.state == ChannelState.On && channel.id !in top
            if (chosen && !channel.chosenByViewer) channel.copy(viewerChoice = ViewerChoice.Touched) else channel
        }
    return lineup.copy(channels = channels, viewerChoicesKnown = true)
}

// A starter the older catalog's planner ranked (see [withInferredChoices]), with its recipe and its rules for
// today; null for any other channel.
private fun oldTopCandidate(
    channel: LineupChannel,
    p: Planning,
): Pair<Recipe, ChannelRules>? {
    val source = channel.source as? ChannelSource.Starter
    val recipe = source?.let { p.recipe(it.recipeKey) }
    val ranks =
        source != null && recipe != null && !source.edited && !recipe.optIn && channel.number != null &&
            channel.state != ChannelState.UserHidden
    return if (ranks) checkNotNull(recipe) to checkNotNull(source).rulesFor(p.nowMs) else null
}

// The starters that may keep previous rules: first every [protected] starter (today's curation reads its rules for
// today, so they stay until the boundary, whether the starter is still on or not), then the switched-on starters, the
// two together at most [LineupDefaults.KEEPER_COPIES]; then, up to [keeperRoom] in all, the starters whose rules for
// today decide what the leftovers withhold today (spec 23, D1: an unedited hidden one, and an unedited opt-in one not
// on; `LineupDays` withholds their pools under their rules for the day), opt-in ones first. Every keeper's rules fit
// the per-copy budget. Each group by number, then recipe key. Only a keeper is ever given a previous copy: the bound
// on the file's previous copies rests on this. (Beyond the keeper bound, or the room, a holder can drop its copy and a
// starter takes new rules at once: the documented edges of more than [LineupDefaults.KEEPER_COPIES] on, and of more
// hidden starters than the room.) A starter that starts at the boundary (`onSinceMs` after now) airs nothing today, so
// it needs no copy and is never a keeper: it takes new rules at once. On the air today is the shared rule
// ([isOnAirOn]).
private fun previousKeepers(
    channels: List<LineupChannel>,
    protected: Set<ChannelId>,
    p: Planning,
    newer: Boolean,
): Set<ChannelId> {
    val byNumber =
        compareBy<LineupChannel> { it.number ?: Int.MAX_VALUE }
            .thenBy { (it.source as ChannelSource.Starter).recipeKey }
    // The opt-in ones first: the holdback the viewer's consent rests on keeps its copy before an ordinary hidden one.
    val optInFirst = compareBy<LineupChannel> { if (isOptIn(it, p)) 0 else 1 }.then(byNumber)
    val keepers = HashSet<ChannelId>()

    fun keep(
        room: Int,
        order: Comparator<LineupChannel>,
        group: (LineupChannel) -> Boolean,
    ) {
        channels
            // A copy above the per-copy budget would break the file bound the room rests on: such a starter keeps
            // none, whichever group it is in, and takes new rules at once (a known edge).
            .filter { it.source is ChannelSource.Starter && it.id !in keepers && group(it) && withinBudget(it) }
            .sortedWith(order)
            .take((room - keepers.size).coerceAtLeast(0))
            .mapTo(keepers) { it.id }
    }
    // Every protected starter first, whether or not it holds previous rules now: a re-resolve of one later today
    // (from a newer catalog, say, after the viewer switched it off) then keeps its rules for today too.
    keep(LineupDefaults.KEEPER_COPIES, byNumber) { it.id in protected }
    keep(LineupDefaults.KEEPER_COPIES, byNumber) { it.isOnAirOn(p.today) }
    keep(keeperRoom(channels, p, newer), optInFirst) { withholds(it, p) }
    return keepers
}

// Whether every copy [channel] can hold fits the per-copy budget (`RecipeResolver.STARTER_RULES_BUDGET_BYTES`): the
// larger of its current rules and the previous rules it holds now, whichever of the two a keeper ends up keeping.
private fun withinBudget(channel: LineupChannel): Boolean {
    val source = channel.starter()
    val previous = source.previousRules?.let { RecipeResolver.fileBytes(it) } ?: 0
    return maxOf(RecipeResolver.fileBytes(source.rules), previous) <= RecipeResolver.STARTER_RULES_BUDGET_BYTES
}

private fun isOptIn(
    channel: LineupChannel,
    p: Planning,
): Boolean = p.recipe(channel.starter().recipeKey)?.optIn == true

// Whether [channel]'s rules for today decide what the leftovers withhold today (spec 23, D1): an unedited starter the
// viewer hid, or an unedited opt-in one that is not on the air.
private fun withholds(
    channel: LineupChannel,
    p: Planning,
): Boolean {
    val source = channel.source as? ChannelSource.Starter
    if (source == null || source.edited) return false
    return channel.state == ChannelState.UserHidden || (isOptIn(channel, p) && channel.state != ChannelState.On)
}

/**
 * How many starters of [channels] may hold previous rules: the copies the lineup file is sized for
 * (`RecipeResolver.STARTER_RULES_BUDGET_BYTES`: [RecipeResolver.MAX_CATALOG_STARTERS] + [LineupDefaults.KEEPER_COPIES]
 * copies of a starter's rules in all) less the own rules of every starter the plan ends with (those of [channels], and
 * with a [newer] catalog every recipe of it, which `added` turns into a starter), one copy each; never fewer than
 * [LineupDefaults.KEEPER_COPIES]. With at most [RecipeResolver.MAX_CATALOG_STARTERS] starters the copies stay within
 * that bound. The protected and switched-on keepers stay within [LineupDefaults.KEEPER_COPIES]; the room above it is
 * for the withholding ones only.
 */
private fun keeperRoom(
    channels: List<LineupChannel>,
    p: Planning,
    newer: Boolean,
): Int {
    // The starters the plan ends with: a newer catalog adds its recipes the lineup lacks (each a starter with rules).
    val starters = channels.filter { it.source is ChannelSource.Starter }.mapTo(HashSet()) { it.id }
    if (newer) p.catalog.recipes.mapTo(starters) { LineupIds.starter(it.key) }
    val copies = RecipeResolver.MAX_CATALOG_STARTERS + LineupDefaults.KEEPER_COPIES
    return maxOf(LineupDefaults.KEEPER_COPIES, copies - starters.size)
}

private fun LineupChannel.starter(): ChannelSource.Starter = source as ChannelSource.Starter

// The starters today's curation reads (D1): every member of a pending basis's on-set, and today's curated on-set
// ([curatedOn]: the unedited starters on the air today, started, leaving or not, whose rules for today are programmed),
// the one the day build reads. The ones that hold previous rules are keepers first, so they never drop them before the
// boundary; a protected starter that is not a keeper (more than [LineupDefaults.KEEPER_COPIES] protected, which a day
// of heavy churn can still reach: the on-air ones, those of a pending basis and those that left today) takes new rules
// at once (a known effect).
private fun protectedStarters(
    lineup: Lineup,
    p: Planning,
): Set<ChannelId> {
    val out = lineup.curatedOn(p.today, p.recipeKeys).toHashSet()
    val basis = lineup.curationBasis
    if (basis != null && basis.fromMs > p.nowMs) out.addAll(basis.on)
    return out
}

/** What one call of [LineupPlanner.plan] works with. Internal only so LineupPlannerTest can call `ranked`. */
@Suppress("LongParameterList") // What one call reads, one for one.
internal class Planning(
    val serverId: CanonicalId,
    val offset: Int,
    val snapshot: RuleSnapshot,
    val collections: CollectionNames,
    val catalog: StarterCatalogView,
    val nowMs: Long,
    val boundaryMs: Long,
    // The "Use my collections" flag in force for the days the ranking decides (`Lineup.householdFor`).
    val household: Boolean = true,
    // The flag in force today: a starter switched on airs from now, so it must fill today as well (`withRulesNow`).
    val householdToday: Boolean = household,
    // The content generation [snapshot] was read at, and the memo of the kept starters' reasons (`KeptReasonsMemo`).
    val snapshotGeneration: Long? = null,
    val keptReasons: KeptReasonsMemo? = null,
) {
    private val recipes = catalog.recipes.associateBy { it.key }

    /** The catalog's recipe keys, for the shared day predicates ([isCuratedOn]). */
    val recipeKeys: Set<String> get() = recipes.keys

    /** Today: the lineup's day that ends at [boundaryMs] ([LineupDay.endingAt]). */
    val today: LineupDay = LineupDay.endingAt(boundaryMs)
    private val names by lazy { LibraryNames(snapshot, collections) }

    // Each recipe is resolved once per plan, whichever step asks first. Read by key only, never iterated.
    private val resolved = HashMap<String, ChannelRules>()

    // The pools evaluated in this plan, by channel: the rules and policy each was evaluated with. Read by key only.
    private val pools = HashMap<ChannelId, MutableList<EvaluatedPool>>()

    private class EvaluatedPool(
        val rules: ChannelRules,
        val policy: PoolPolicy,
        val items: List<ScheduleItem>,
    )

    /**
     * The pool of [rules] under [policy] for channel [id]: evaluated on the first call with these rules and policy,
     * the same list on every later one (a household flag that leaves the rules unchanged evaluates nothing again).
     */
    fun poolOf(
        id: ChannelId,
        rules: ChannelRules,
        policy: PoolPolicy,
    ): List<ScheduleItem> {
        val held = pools.getOrPut(id) { ArrayList(2) }
        for (pool in held) if (pool.policy == policy && pool.rules == rules) return pool.items
        val items = PoolEvaluator.evaluate(rules, snapshot, policy).items
        held += EvaluatedPool(rules, policy, items)
        return items
    }

    fun recipe(key: String): Recipe? = recipes[key]

    /** The rules of [recipe], resolved on the first call for its key and the same rules on every later call. */
    fun resolve(recipe: Recipe): ChannelRules =
        resolved.getOrPut(recipe.key) { RecipeResolver.resolve(recipe, serverId, offset, collections, names) }

    /**
     * The number each catalog channel takes in a first choice around [kept]: its default, unless a kept channel holds
     * it (as a default or an override); then the first number that nothing holds and no catalog channel has as its
     * default, in catalog order: in its own band for a starter, and for a leftovers channel in its own band and then
     * the grown-up ones below the custom band. Null when there is none.
     */
    fun numbersAround(
        kept: List<LineupChannel>,
        recipes: List<Recipe>,
        leftovers: List<LeftoversRecipe>,
    ): Map<ChannelId, Int?> {
        val held = kept.flatMapTo(HashSet()) { listOfNotNull(it.defaultNumber, it.numberOverride) }
        val defaults =
            recipes.map { Triple(LineupIds.starter(it.key), it.number, listOf(it.band.numbers)) } +
                leftovers.map { Triple(LineupIds.leftovers(it.key), it.number, leftoversRanges(it.number)) }
        val reserved = HashSet(held)
        reserved += defaults.map { it.second }
        reserved += catalog.retiredNumbers
        return defaults.associate { (id, number, ranges) ->
            val free = ranges.asSequence().flatMap { it.asSequence() }.firstOrNull { it !in reserved }
            id to if (number !in held) number else free?.also(reserved::add)
        }
    }

    // Where a leftovers channel whose default is held may go: its band, and (not the kids one) the grown-up bands.
    private fun leftoversRanges(number: Int): List<IntRange> {
        val own = Band.of(number)?.numbers ?: return emptyList()
        val grownUp = Band.General.numbers.first..Band.Premium.numbers.last
        return if (own == Band.Kids.numbers) listOf(own) else listOf(own, grownUp)
    }

    /** The [candidates] that fill, by airable runtime (most first), ties by key. Each pool is evaluated once. */
    fun ranked(candidates: List<Pair<Recipe, ChannelRules>>): List<Recipe> =
        candidates
            .mapNotNull { (recipe, rules) ->
                // With the household's collections off, a starter ranks on the pool it will air; none left ranks empty.
                val runtime = airableUnder(recipe, rules, household)
                // One switched on airs from now, so it must also fill under the flag of today, when that differs (and
                // the flag changes its rules).
                val same = householdToday == household || HouseholdSources.without(rules, snapshot) === rules
                val today = if (same) runtime else airableUnder(recipe, rules, householdToday)
                val least = LineupDefaults.MIN_AIRABLE_RUNTIME_MS
                if (runtime >= least && today >= least) {
                    recipe to runtime
                } else {
                    null
                }
            }.sortedWith(compareByDescending<Pair<Recipe, Long>> { it.second }.thenBy { it.first.key })
            .map { it.first }

    // The airable runtime of [rules]' pool with the household flag [on]; zero when no source is left.
    private fun airableUnder(
        recipe: Recipe,
        rules: ChannelRules,
        on: Boolean,
    ): Long {
        val aired = (if (on) rules else HouseholdSources.without(rules, snapshot)) ?: return 0L
        val pool = PoolEvaluator.evaluate(aired, snapshot, KidStatus.policyOf(recipe))
        return airableRuntimeMs(pool.items, aired.toSchedulerSettings())
    }

    fun starterChannel(
        recipe: Recipe,
        number: Int?,
        state: ChannelState,
        rules: ChannelRules,
    ) = LineupChannel(
        id = LineupIds.starter(recipe.key),
        defaultNumber = number,
        numberOverride = null,
        nameOverride = null,
        state = state,
        source = ChannelSource.Starter(recipe.key, edited = false, rules = rules),
        onSinceMs = nowMs,
    )

    fun leftoversChannel(
        recipe: LeftoversRecipe,
        number: Int?,
        state: ChannelState,
    ) = LineupChannel(
        id = LineupIds.leftovers(recipe.key),
        defaultNumber = number,
        numberOverride = null,
        nameOverride = null,
        state = state,
        source = ChannelSource.Leftovers(recipe.key, recipe.maxRating),
        onSinceMs = nowMs,
    )
}
