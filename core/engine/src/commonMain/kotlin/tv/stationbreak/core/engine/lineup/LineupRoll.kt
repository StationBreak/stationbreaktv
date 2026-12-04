// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.movedToFormat6

// The day-boundary machinery (spec 23, D1, F2): what the planner and the edits change for an unedited starter, for the
// curated on-set and for "Use my collections" starts at the next broadcast-day start, never in the middle of a day.

/**
 * The rules for the broadcast day that starts at [dayStartMs]: the previous rules before
 * [ChannelSource.Starter.rulesFromMs], else the current ones.
 */
fun ChannelSource.Starter.rulesFor(dayStartMs: Long): ChannelRules {
    val from = rulesFromMs
    val previous = previousRules
    return if (from != null && previous != null && dayStartMs < from) previous else rules
}

/**
 * [rules] of a channel the planner never re-resolves (a custom channel, an edited starter) as it airs on the day that
 * starts at [dayStartMs] (ADR-0034, the move marker): at format 6 for a day that starts after [Lineup.moveMarkerMs]
 * when they pass the move test, else as they are. A pure function of the stored rules, the marker and the day; no
 * marker moves nothing.
 */
fun Lineup.movedFor(
    rules: ChannelRules,
    dayStartMs: Long,
): ChannelRules {
    val marker = moveMarkerMs
    return if (marker != null && dayStartMs > marker) rules.movedToFormat6() else rules
}

/**
 * The rules [source] airs on the day that starts at [dayStartMs]: a starter's for that day (`rulesFor`; an edited one
 * is also moved, [movedFor]), a custom channel's own (moved), none for a leftovers or unusable channel.
 */
fun Lineup.rulesAt(
    source: ChannelSource,
    dayStartMs: Long,
): ChannelRules? =
    when (source) {
        is ChannelSource.Starter -> source.rulesFor(dayStartMs).let { if (source.edited) movedFor(it, dayStartMs) else it }
        is ChannelSource.Custom -> movedFor(source.rules, dayStartMs)
        is ChannelSource.Leftovers, is ChannelSource.Unusable -> null
    }

/**
 * The "Use my collections" flag in force for the broadcast day that starts at [dayStartMs]: the flag before the
 * basis's boundary was [CurationBasis.household], from it on [Lineup.useMyCollections].
 */
fun Lineup.householdFor(dayStartMs: Long): Boolean {
    val basis = curationBasis
    return if (basis != null && dayStartMs < basis.fromMs) basis.household else useMyCollections
}

/**
 * The lineup with what is past at [nowMs] taken off, and [this] when nothing is: an untouched starter that was to
 * leave ([LineupChannel.leavesAtMs] at or before [nowMs]) goes to the shelf, previous rules whose boundary has passed
 * are dropped, and a basis whose boundary has passed is cleared. A starter the viewer hid leaves its hidden state at
 * its boundary (`leavesAtMs`, set by the switch-off): that clears the time, and a hidden channel marked
 * [ViewerChoice.Added] (the viewer switched a leaving starter off, which holds Added only to make the same-day
 * switch-on an undo) is lowered to [ViewerChoice.Touched]: after the boundary a switch-on is an addition again by the
 * edit rules, and the lineup file no longer needs the version that holds the mark. This does not depend on a curation
 * basis. Pure and idempotent.
 *
 * Dropping a starter's previous rules changes its day key once (they sit inside its source, which feeds every day
 * key), so its days rebuild. That is accepted and deterministic: the rules for every day after the boundary are the
 * same before and after.
 *
 * [nowMs] is the device clock. A clock that jumps forward (set wrong, then put right) rolls what is pending early:
 * the new rules, the leaving starters and the new on-set and flag then apply from that moment instead of at their
 * boundary. That is accepted: it is deterministic (the same lineup and time give the same result on every TV) and
 * recoverable (nothing is lost; the next plan works from what the lineup holds then).
 */
fun Lineup.rolled(nowMs: Long): Lineup {
    val basis = curationBasis
    val basisPast = basis != null && basis.fromMs <= nowMs
    // Checked first, so a lineup with nothing past (nearly always) allocates nothing.
    if (!basisPast && channels.none { it.isPast(nowMs, moveMarkerMs) }) return this
    return copy(
        channels = channels.map { it.rolled(nowMs, moveMarkerMs) },
        curationBasis = if (basisPast) null else basis,
    )
}

private fun LineupChannel.isPast(
    nowMs: Long,
    marker: Long?,
): Boolean {
    val source = source
    return leavesAtMs.let { it != null && it <= nowMs } ||
        (source is ChannelSource.Starter && source.rulesFromMs.let { it != null && it <= nowMs }) ||
        movesAt(nowMs, marker)
}

// The format 6 move (ADR-0034): a custom channel, or an edited starter, at 1 to 5 that passes the move test, once the
// day it is on has started after the marker. The day is the channel's own (its rules' timing).
private fun LineupChannel.movesAt(
    nowMs: Long,
    marker: Long?,
): Boolean = marker != null && movedAt(nowMs, marker) !== source

private fun LineupChannel.movedAt(
    nowMs: Long,
    marker: Long,
): ChannelSource {
    val source = source
    val rules =
        when (source) {
            is ChannelSource.Custom -> source.rules
            is ChannelSource.Starter -> source.rules.takeIf { source.edited }
            is ChannelSource.Leftovers, is ChannelSource.Unusable -> null
        }
    val started = rules?.let { dayStartOrNull(it, nowMs) }
    if (rules == null || started == null || started <= marker) return source
    val moved = rules.movedToFormat6()
    return when {
        moved === rules -> source
        source is ChannelSource.Starter -> source.copy(rules = moved)
        else -> ChannelSource.Custom(moved)
    }
}

// The start of the day of [rules] that holds [nowMs], or null for settings the scheduler refuses.
private fun dayStartOrNull(
    rules: ChannelRules,
    nowMs: Long,
): Long? =
    try {
        val settings = rules.toSchedulerSettings()
        nowMs - (nowMs + settings.offsetMs - settings.startMs).mod(settings.epochMs)
    } catch (_: IllegalArgumentException) {
        null
    }

// A hidden channel's Added, once the boundary it was hidden at has passed (its leave time, which a switch-off of an
// on-air starter sets): the viewer's mark goes down to Touched.
private fun LineupChannel.lowered(): LineupChannel =
    if (state == ChannelState.UserHidden && viewerChoice == ViewerChoice.Added) {
        copy(viewerChoice = ViewerChoice.Touched)
    } else {
        this
    }

private fun LineupChannel.rolled(
    nowMs: Long,
    marker: Long?,
): LineupChannel {
    val leaves = leavesAtMs.let { it != null && it <= nowMs }
    val lowered = if (leaves) lowered() else this
    val source = source
    val dropsPrevious = source is ChannelSource.Starter && source.rulesFromMs.let { it != null && it <= nowMs }
    val moved = marker?.let { movedAt(nowMs, it) }?.takeIf { it !== source }
    if (!leaves && !dropsPrevious && moved == null) return lowered
    var next = lowered
    if (moved != null) next = next.copy(source = moved)
    if (leaves) {
        next = next.copy(state = if (state == ChannelState.On) ChannelState.Shelf else state, leavesAtMs = null)
    }
    if (dropsPrevious) next = next.copy(source = (next.source as ChannelSource.Starter).withoutPrevious())
    return next
}

/**
 * This starter with [rules] as its rules, starting at [boundaryMs], for a starter that is on the air: nothing of one
 * that is not on today (a shelved starter being switched on) needs protecting, so that one takes new rules at once
 * ([ChannelSource.Starter.withRulesNow]). [boundaryMs] must be after [nowMs] and a broadcast-day start of the
 * starter's own timing. [rules] must keep the current timing (a timing
 * change is not a re-resolve) and the starter must be unedited. Equal to the current rules: unchanged. While a
 * boundary is pending ([ChannelSource.Starter.rulesFromMs] after [nowMs]) the previous rules stay and the rules are
 * replaced, so a second change before the boundary does not show today a third version; a change back to the previous
 * rules drops them. Otherwise the current rules become the previous ones until [boundaryMs].
 */
internal fun ChannelSource.Starter.withNewRules(
    rules: ChannelRules,
    nowMs: Long,
    boundaryMs: Long,
): ChannelSource.Starter {
    require(!edited) { "Only an unedited starter follows new rules" }
    require(rules.timing == this.rules.timing) { "New rules keep the current timing" }
    if (rules == this.rules) return this
    // Checked only for a change: no change needs a boundary.
    require(boundaryMs > nowMs) { "The boundary is after now" }
    require(isDayStart(this.rules, boundaryMs)) { "The boundary is a broadcast-day start" }
    val pending = rulesFromMs.let { it != null && it > nowMs }
    return when {
        pending && rules == previousRules -> copy(rules = rules).withoutPrevious()
        pending -> copy(rules = rules)
        else -> copy(rules = rules).withPrevious(this.rules, boundaryMs)
    }
}

/**
 * Whether [t] is the start of a broadcast day of [rules]' timing, by the epoch arithmetic of docs/rules-format.md
 * ("Timing"): a day starts where (t + offset - start) is a whole epoch. The offset is the fixed one the rules hold, so
 * a daylight-saving change moves nothing. Public so `core:domain`, which sees the scheduler's `Epochs`, can check it
 * against `Epochs.epochStart`; the engine itself does not depend on the scheduler.
 */
fun isDayStart(
    rules: ChannelRules,
    t: Long,
): Boolean {
    val settings = rules.toSchedulerSettings()
    return (t + settings.offsetMs - settings.startMs).mod(settings.epochMs) == 0L
}

/**
 * [change], a lineup made from [this] at [nowMs], with the basis that keeps the days before [boundaryMs] as they were
 * when its curated on-set or "Use my collections" differs from [this]'s. The on-sets are the shared ones
 * ([curatedOn], with [recipeKeys], the catalog's recipe keys): [this]'s of today (the day that ends at [boundaryMs])
 * and [change]'s of the day that starts at [boundaryMs], so a starter that starts at the boundary is only in the second
 * and one that leaves at it only in the first. A basis still pending is kept (the days before its boundary are already
 * those of the oldest on-set), and so is [change] when neither differs.
 */
internal fun Lineup.withBasisFor(
    change: Lineup,
    nowMs: Long,
    boundaryMs: Long,
    recipeKeys: Set<String>,
): Lineup {
    val pending = curationBasis.let { it != null && it.fromMs > nowMs }
    // Worked out only when no basis is pending (nearly every edit and plan of a day after its first change).
    val before = if (pending) null else curatedOn(LineupDay.endingAt(boundaryMs), recipeKeys)
    val differs =
        before != null &&
            (
                before != change.curatedOn(LineupDay.startingAt(boundaryMs), recipeKeys) ||
                    useMyCollections != change.useMyCollections
            )
    val basis = if (differs) CurationBasis(boundaryMs, checkNotNull(before), useMyCollections) else null
    return if (basis != null) change.copy(curationBasis = basis) else change
}

/**
 * For the debug rebuild command only (#812); nothing else may call it: it applies today what the normal rules hold
 * back until the next boundary.
 *
 * The lineup with the changes waiting for the next boundary ([boundaryMs]) brought forward to [dayStartMs], the start
 * of today, so that planning and rolling as of that moment applies them now, as if today's boundary had just run:
 * - an unedited starter's new rules at the boundary (`rulesFromMs`, which then drop their previous rules when rolled);
 * - a starter on the air that the planner leaves out (on, with a shelf reason, leaving at the boundary);
 * - a channel the planner switched on at the boundary (no viewer mark, on since the boundary);
 * - the curation basis for the boundary, dropped so the plan makes the new one for today. A basis is not told apart
 *   by who made it: one a viewer's switch-on, switch-off or "Use my collections" made today goes too, so those pending
 *   choices of the viewer also take effect today. The edits themselves are stored as they were (a switch-off stays
 *   hidden with its own leaving time, a viewer mark stays); only the day they start from moves.
 *
 * [this] when nothing is pending for [boundaryMs]. Pure.
 */
fun Lineup.withPendingBroughtForward(
    boundaryMs: Long,
    dayStartMs: Long,
): Lineup {
    val dropsBasis = curationBasis?.fromMs == boundaryMs
    val moved = channels.map { it.broughtForward(boundaryMs, dayStartMs) }
    if (!dropsBasis && moved.indices.all { moved[it] === channels[it] }) return this
    return copy(channels = moved, curationBasis = if (dropsBasis) null else curationBasis)
}

private fun LineupChannel.broughtForward(
    boundaryMs: Long,
    dayStartMs: Long,
): LineupChannel {
    var next = this
    val starter = source as? ChannelSource.Starter
    if (starter != null && starter.rulesFromMs == boundaryMs) {
        next = next.copy(source = starter.copy(rulesFromMs = dayStartMs))
    }
    if (state == ChannelState.On && shelfReason != null && leavesAtMs == boundaryMs) {
        next = next.copy(leavesAtMs = dayStartMs)
    }
    if (state == ChannelState.On && viewerChoice == ViewerChoice.None && onSinceMs == boundaryMs) {
        next = next.copy(onSinceMs = dayStartMs)
    }
    return next
}
