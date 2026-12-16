// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.engine.lineup.Band
import tv.stationbreak.core.engine.lineup.CatchAll
import tv.stationbreak.core.engine.lineup.CurationTables
import tv.stationbreak.core.engine.lineup.LeftoversWalk
import tv.stationbreak.core.engine.lineup.Recipe
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.SchedulerSettings
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import tv.stationbreak.core.rules.ChannelRules

/**
 * One channel the curation reads: its recipe, whether it is a kid channel, its resolved [rules] (household sources
 * already applied), its [settings], and its [pool], evaluated under its kid or grown-up policy. The curation only ever
 * takes items out of [pool]; it never adds one.
 */
@Suppress("LongParameterList") // A plain carrier: one field per fact the curation reads.
class CurationChannel(
    val id: ChannelId,
    val number: Int,
    val recipe: Recipe,
    val kid: Boolean,
    val rules: ChannelRules,
    val settings: SchedulerSettings,
    val pool: List<ScheduleItem>,
)

/** Whether the channel is in a young band (1-99): its number, as the recipe's, decides. */
internal val CurationChannel.inYoungBand: Boolean get() = Band.of(number)?.young == true

/**
 * A channel's pool after curation. [items] are its members' airable items in canonical-ID order; [claimed] is the
 * same list (trimming is the scheduler's, from [keeps], so a trimmed item is still claimed). [keeps] holds the share
 * cap in ms of every member series over it.
 */
data class CuratedPool(
    val items: List<ScheduleItem>,
    val claimed: List<ScheduleItem>,
    val weights: TitleWeights,
    val keeps: TitleKeeps,
)

/** What a channel holds after homing: its titles, their hours whole and under the share cap, and its anchors. */
data class ChannelStats(
    val titles: Int,
    val totalMs: Long,
    val cappedMs: Long,
    val anchors: Int,
    val qualifies: Boolean,
)

/**
 * Where every title lives, and what each channel holds when homed. The stats are those of the homing, before the
 * evidence catch-up (#1440): a title it released still has its home and its hours here, so the channels that qualified
 * and the picked 48 do not move with it.
 */
class Homes internal constructor(
    private val titleIndex: Map<CanonicalId, Int>,
    private val homeOfTitle: Array<ChannelId?>,
    private val statsOf: Map<ChannelId, ChannelStats>,
    private val candidatesOf: Map<ChannelId, Int>,
    private val released: Set<CanonicalId> = emptySet(),
) {
    internal fun releasing(ids: Set<CanonicalId>): Homes = Homes(titleIndex, homeOfTitle, statsOf, candidatesOf, ids)

    /**
     * Whether the evidence catch-up released [title] (#1440): it airs on no 100+ channel, and the catch-all leftovers
     * take it. It keeps its home; a channel switched on later must not air it as a guest ([lateOnPool]).
     */
    fun isReleased(title: CanonicalId): Boolean = title in released

    /** The home channel of [title], or null when no channel has it as a candidate. */
    fun homeOf(title: CanonicalId): ChannelId? {
        val index = titleIndex[title] ?: return null
        return homeOfTitle[index]
    }

    /** The stats of [channel], which must be one of the channels the homes were worked out over. */
    fun stats(channel: ChannelId): ChannelStats {
        val stats = statsOf[channel]
        return requireNotNull(stats) { "The channel was not one of the curated channels" }
    }

    /**
     * How many titles [channel] has as candidates: the titles of its airable pool that the anime rule admits. Zero
     * means nothing fits the channel at all; it does not depend on which other channels were curated with it.
     */
    fun candidates(channel: ChannelId): Int {
        val count = candidatesOf[channel]
        return requireNotNull(count) { "The channel was not one of the curated channels" }
    }
}

/**
 * The cross-channel curation step (spec 23, `curation-3`): one home per title by an integer fit score; guests on
 * grown-up channels, under a 30 % share except on guest-only (decade) channels, which are built from guests; the 25 %
 * share cap as per-series keeps; and weights 3/2/1. Title facts come from the snapshot, so the channels passed do not
 * change them. Integer arithmetic only, and every result is in channel-number or canonical-ID order, so any input
 * order gives the same answer.
 */
object Curation {
    const val VERSION_NAME: String = CurationTables.VERSION_NAME

    /**
     * Homes every candidate title onto [channels] (the picked channels: kid-signal and TV-Y-rated titles prefer a
     * 1-99 home) and gives each channel's stats.
     */
    fun homes(
        snapshot: RuleSnapshot,
        channels: List<CurationChannel>,
    ): Homes = CurationHoming(snapshot, channels).homes(null, afterPick = true)

    /** A homing over [channels] that works out their lanes once and homes any subset of them. */
    internal fun homing(
        snapshot: RuleSnapshot,
        channels: List<CurationChannel>,
    ): Homing = CurationHoming(snapshot, channels)

    /**
     * The pool [channel] airs when it is switched on after the basis [homes] were taken, until the next boundary (see
     * [LateOnPool]): its own titles, and the basis's homed titles as guests.
     */
    fun lateOn(
        snapshot: RuleSnapshot,
        channel: CurationChannel,
        homes: Homes?,
    ): LateOnPool = lateOnPool(snapshot, channel, homes)

    /** The curated pools of the switched-on channels [on]: homes over [on], then guests, keeps and weights. */
    fun pools(
        snapshot: RuleSnapshot,
        on: List<CurationChannel>,
        leftovers: LeftoversWalk = LeftoversWalk.NONE,
    ): Map<ChannelId, CuratedPool> = curate(snapshot, on, leftovers).pools

    /**
     * [pools] and the [homes] over [on] they were made from, in one run: the day build reads both (a channel switched
     * on in the middle of a day airs what the basis channels do not home as its own and the rest as guests, [lateOn]).
     * [leftovers] is the claim walk of the leftovers channels, which decides what the evidence catch-up may release
     * (#1440).
     *
     * The channels' stats ([Homes.stats], so which channels qualify) are worked out before the catch-up: a 100+ channel
     * whose titles are mostly released can qualify on them and then air less. The pick is not changed for it (#1440).
     */
    fun curate(
        snapshot: RuleSnapshot,
        on: List<CurationChannel>,
        leftovers: LeftoversWalk = LeftoversWalk.NONE,
    ): Curated {
        val run = CurationRun(LaneBuilder(snapshot, sortedChannels(on)), afterPick = true, leftovers)
        // The homes first: the guests and their cap, which pools() places, never move a home. The stats are worked out
        // here too, before the evidence catch-up, as the picking reads them.
        val homes = run.homes()
        val pools = run.pools()
        return Curated(pools, homes.releasing(run.released()))
    }
}

/** The result of [Curation.curate]: each channel's curated pool, and where every candidate title lives. */
class Curated(
    val pools: Map<ChannelId, CuratedPool>,
    val homes: Homes,
)

/**
 * Homes a subset of the channels it was built over. A channel's lane (candidates, hours, anchors, scores) depends only
 * on the channel and the snapshot, never on the other channels, so the lanes are built once and a subset re-runs only
 * the homing and the stats.
 */
internal interface Homing {
    /**
     * The homes over [channels], or over every channel when null. Channels it was not built over are ignored.
     * [afterPick] is for the homes of the picked channels: kid-signal and TV-Y-rated titles prefer a 1-99 home (#1302,
     * #1440), unless tagged adult animation. The picking
     * itself (scoring, choosing the 48) leaves it off.
     */
    fun homes(
        channels: Set<ChannelId>?,
        afterPick: Boolean = false,
    ): Homes
}

private class CurationHoming(
    snapshot: RuleSnapshot,
    channels: List<CurationChannel>,
) : Homing {
    private val built = LaneBuilder(snapshot, sortedChannels(channels))

    override fun homes(
        channels: Set<ChannelId>?,
        afterPick: Boolean,
    ): Homes {
        val lanes =
            if (channels == null) built.lanes else built.lanes.filter { it.channel.id in channels }.toTypedArray()
        return CurationRun(built, afterPick, lanes = lanes).homes()
    }
}

// A guest's packed sort key keeps its index in the low bits: far more than any channel's candidates.
private const val GUEST_BITS = 24
private const val GUEST_MASK = (1L shl GUEST_BITS) - 1

// An anchor homes a title only where its channel holds at least 1 / ANCHOR_SHARE_DEN of the title's airable hours.
private const val ANCHOR_SHARE_DEN = 4

// A channel is a title's home only where it can air at least HOME_SHARE_MIN_PERCENT per cent of the title's airable
// hours (#1462), so a few short episodes of a long-episode series do not give a runtime-capped channel the series.
// One constant, so it can be tuned.
internal const val HOME_SHARE_MIN_PERCENT = 50

private const val PERCENT = 100

internal val CHANNEL_ORDER =
    Comparator<CurationChannel> { a, b ->
        val byNumber = a.number.compareTo(b.number)
        if (byNumber != 0) byNumber else a.id.value.compareTo(b.id.value)
    }

private fun sortedChannels(channels: List<CurationChannel>): List<CurationChannel> {
    val sorted = channels.sortedWith(CHANNEL_ORDER)
    val seen = HashSet<ChannelId>()
    for (c in sorted) require(seen.add(c.id)) { "A channel is curated once" }
    return sorted
}

/** One run of the curation over a fixed channel list: everything is worked out once, in plain loops. */
@Suppress("TooManyFunctions") // The steps of one run, each small, over the same marks.
private class CurationRun(
    private val built: LaneBuilder,
    private val afterPick: Boolean,
    private val leftovers: LeftoversWalk? = null,
    private val lanes: Array<Lane> = built.lanes,
) {
    private val titles = built.titles

    // The run's marks, parallel to each lane's candidates.
    private val home = Array(lanes.size) { BooleanArray(lanes[it].cand.size) }
    private val guest = Array(lanes.size) { BooleanArray(lanes[it].cand.size) }

    // Candidate channels by title: entries titleStart[t] until titleStart[t + 1] give (lane, candidate position), in
    // lane order, which is channel order.
    private val titleStart = IntArray(titles.size + 1)
    private val entryLane: IntArray
    private val entryPos: IntArray
    private val entryScore: LongArray
    private val homeLane = IntArray(titles.size)

    init {
        for (lane in lanes) for (t in lane.cand) titleStart[t + 1]++
        for (t in titles.indices) titleStart[t + 1] += titleStart[t]
        entryLane = IntArray(titleStart[titles.size])
        entryPos = IntArray(entryLane.size)
        entryScore = LongArray(entryLane.size)
        val fill = titleStart.copyOf()
        for (l in lanes.indices) {
            val cand = lanes[l].cand
            for (p in cand.indices) {
                val e = fill[cand[p]]++
                entryLane[e] = l
                entryPos[e] = p
                entryScore[e] = lanes[l].score[p]
            }
        }
        for (t in titles.indices) placeHome(t)
    }

    // The best fit among the title's candidate channels, guest-only ones left out while any other fits, and so are
    // anchors that cannot air a quarter of the title (#1153): they stay guest candidates. After the pick a title with
    // a kid signal or a TV-Y, TV-Y7 or TV-Y7-FV rating, and no adult animation tag (#1440), first looks for the best
    // fit among the young-band channels (1-99, #1302). With no one left, the rule
    // before #1153 stands. Ties go to the lower number: lanes are in number order and only a strictly higher score
    // replaces the best so far.
    private fun placeHome(t: Int) {
        val anyRegular = anyRegular(t)
        val young = if (afterPick && titles[t].youngHoming) bestHome(t, anyRegular, true, band = true) else -1
        val fit = bestHome(t, anyRegular, true).takeIf { it >= 0 } ?: bestHome(t, anyRegular, false)
        val best = withEnoughShare(t, young.takeIf { it >= 0 } ?: fit)
        homeLane[t] = if (best < 0) -1 else entryLane[best]
        if (best >= 0) home[entryLane[best]][entryPos[best]] = true
    }

    // The home rule of #1462, inside the band the choice already made: when [chosen] airs under
    // HOME_SHARE_MIN_PERCENT of the title's hours, the best-fitting channel of the same band (1-99 or 100+) that
    // airs at least that share and is otherwise eligible takes the title instead. With none, [chosen] stands, so a
    // title never changes band here: family-band routing (#1302, #1440) is as it was.
    private fun withEnoughShare(
        t: Int,
        chosen: Int,
    ): Int {
        if (chosen < 0 || hasEnoughShare(t, chosen)) return chosen
        val band = lanes[entryLane[chosen]].channel.inYoungBand
        return bestHome(t, anyRegular(t), true, band = band, enoughShare = true).takeIf { it >= 0 } ?: chosen
    }

    private fun anyRegular(t: Int): Boolean {
        for (e in titleStart[t] until titleStart[t + 1]) if (!lanes[entryLane[e]].guestOnly) return true
        return false
    }

    private fun hasEnoughShare(
        t: Int,
        e: Int,
    ): Boolean = lanes[entryLane[e]].ms[entryPos[e]] * PERCENT >= built.titleMs[t] * HOME_SHARE_MIN_PERCENT

    // [band]: only the channels of that band (true: 1-99), or any when null. [enoughShare]: only those airing at least
    // HOME_SHARE_MIN_PERCENT of the title.
    private fun bestHome(
        t: Int,
        anyRegular: Boolean,
        shareRule: Boolean,
        band: Boolean? = null,
        enoughShare: Boolean = false,
    ): Int {
        var best = -1
        for (e in titleStart[t] until titleStart[t + 1]) {
            val eligible =
                canHome(t, e, anyRegular, shareRule) &&
                    (band == null || lanes[entryLane[e]].channel.inYoungBand == band) &&
                    (!enoughShare || hasEnoughShare(t, e))
            if (eligible && (best < 0 || entryScore[e] > entryScore[best])) best = e
        }
        return best
    }

    // Guest-only channels are left out while any other fits, and so are anchors that cannot air a quarter of the title.
    private fun canHome(
        t: Int,
        e: Int,
        anyRegular: Boolean,
        shareRule: Boolean,
    ): Boolean {
        val lane = lanes[entryLane[e]]
        val short = shareRule && lane.anchor[entryPos[e]] && lane.ms[entryPos[e]] * ANCHOR_SHARE_DEN < built.titleMs[t]
        return (!anyRegular || !lane.guestOnly) && !short
    }

    // A member airs here: every candidate of a kid channel, the homes and guests of a grown-up one.
    private fun isMember(
        l: Int,
        p: Int,
    ): Boolean = lanes[l].kid || home[l][p] || guest[l][p]

    fun homes(): Homes {
        val homeIds = arrayOfNulls<ChannelId>(titles.size)
        for (t in titles.indices) if (homeLane[t] >= 0) homeIds[t] = lanes[homeLane[t]].channel.id
        val stats = LinkedHashMap<ChannelId, ChannelStats>(lanes.size * 2)
        val candidates = HashMap<ChannelId, Int>(lanes.size * 2)
        for (l in lanes.indices) {
            stats[lanes[l].channel.id] = statsOf(l)
            candidates[lanes[l].channel.id] = lanes[l].cand.size
        }
        return Homes(built.titleIndex, homeIds, stats, candidates)
    }

    // members = the whole candidate list on a kid or guest-only channel (what it can air), the homes on any other.
    private fun statsOf(l: Int): ChannelStats {
        val lane = lanes[l]
        val all = lane.kid || lane.guestOnly
        var count = 0
        var total = 0L
        var anchors = 0
        for (p in lane.cand.indices) {
            if (!all && !home[l][p]) continue
            count++
            total += lane.ms[p]
            if (lane.anchor[p]) anchors++
        }
        val cap = CurationDefaults.shareCapMs(total)
        var capped = 0L
        for (p in lane.cand.indices) if (all || home[l][p]) capped += minOf(lane.ms[p], cap)
        val minTitles = if (lane.kid) CurationDefaults.MIN_TITLES_KIDS else lane.bar.titles
        val qualifies = capped >= lane.bar.usableMs && count >= minTitles
        return ChannelStats(count, total, capped, anchors, qualifies)
    }

    fun pools(): Map<ChannelId, CuratedPool> {
        placeGuests()
        capAllGuests()
        if (catchUp()) capAllGuests()
        val out = LinkedHashMap<ChannelId, CuratedPool>(lanes.size * 2)
        for (l in lanes.indices) out[lanes[l].channel.id] = poolOf(l)
        return out
    }

    private fun capAllGuests() {
        for (l in lanes.indices) if (!lanes[l].kid && !lanes[l].guestOnly) capGuests(l)
    }

    // #1440 (c), evidence catch-up: a title with kid or teen evidence whose items are all family-legal (the highest
    // item tier is one a catch-all takes) and that airs on 100+ channels only, not on any 1-99 channel, as home or
    // guest, leaves them: it is a member nowhere, so no 100+ channel claims it and the catch-all that takes it does.
    // That is a move, not a copy, and only when the leftovers walk really airs every item the title has on a 100+
    // channel ([LeftoversWalk]): none withheld (an opt-in or hidden channel's pool), none dropped by the walk's
    // policies, ceilings or evidence tests, none taken first by a leftovers channel that is off or hidden. Else the
    // title stays, as it did before. Returns whether any title moved.
    private fun catchUp(): Boolean {
        val release = releasable() ?: return false
        for (t in titles.indices) {
            if (!release[t]) continue
            clearMarks(t)
            releasedIds.add(titles[t].title.id)
        }
        return releasedIds.isNotEmpty()
    }

    // The titles the catch-up may release: those that move by evidence, minus any whose member item the leftovers walk
    // does not air. Null when none moves by evidence.
    private fun releasable(): BooleanArray? {
        val walk = leftovers ?: return null
        val release = BooleanArray(titles.size) { movesToCatchAll(it) }
        for (l in lanes.indices) {
            val lane = lanes[l]
            for (i in lane.pool.indices) {
                val pos = lane.itemPos[i]
                val t = if (pos >= 0 && isMember(l, pos)) lane.cand[pos] else -1
                if (t >= 0 && release[t] && !built.airsOnLeftovers(lane.pool[i], t, walk)) release[t] = false
            }
        }
        return release.takeIf { r -> r.any { it } }
    }

    private val releasedIds = HashSet<CanonicalId>()

    /** The titles the evidence catch-up released: members of no 100+ channel any more (after [pools]). */
    fun released(): Set<CanonicalId> = releasedIds

    // The cheap tests first: the highest tier of a title is only worked out for one that has evidence.
    private fun movesToCatchAll(t: Int): Boolean {
        val title = titles[t]
        val evidenced = title.kidEvidence || title.teenEvidence
        return evidenced && airsWhere(t, young = false) && !airsWhere(t, young = true) &&
            CatchAll.destinationOf(built.maxTierOf(t), title.kidEvidence, title.teenEvidence) != null
    }

    private fun airsWhere(
        t: Int,
        young: Boolean,
    ): Boolean {
        for (e in titleStart[t] until titleStart[t + 1]) {
            val l = entryLane[e]
            if (lanes[l].channel.inYoungBand == young && isMember(l, entryPos[e])) return true
        }
        return false
    }

    private fun clearMarks(t: Int) {
        for (e in titleStart[t] until titleStart[t + 1]) {
            home[entryLane[e]][entryPos[e]] = false
            guest[entryLane[e]][entryPos[e]] = false
        }
    }

    // Any title that is not made for kids (design §5) guests on at most MAX_GUESTS other grown-up channels where its
    // tone fits, best fit first, ties to the lower number; its home may be a kid channel. See [fitsTone].
    private fun placeGuests() {
        val homeTone = Array(lanes.size) { LongArray(TONES) }
        val homeSum = LongArray(lanes.size)
        for (l in lanes.indices) {
            val lane = lanes[l]
            for (p in lane.cand.indices) {
                if (!home[l][p]) continue
                homeTone[l][titles[lane.cand[p]].tone] += lane.ms[p]
                homeSum[l] += lane.ms[p]
            }
        }
        val slots = IntArray(CurationDefaults.MAX_GUESTS)
        for (t in titles.indices) {
            if (homeLane[t] >= 0 && !titles[t].title.madeForKids) placeGuestsOf(t, slots, homeTone, homeSum)
        }
    }

    private fun placeGuestsOf(
        t: Int,
        slots: IntArray,
        homeTone: Array<LongArray>,
        homeSum: LongArray,
    ) {
        val h = homeLane[t]
        val tone = titles[t].tone
        slots.fill(-1)
        for (e in titleStart[t] until titleStart[t + 1]) {
            val l = entryLane[e]
            if (l != h && !lanes[l].kid && fitsTone(l, tone, homeTone[l], homeSum[l])) offer(slots, e, entryScore)
        }
        for (e in slots) if (e >= 0) guest[entryLane[e]][entryPos[e]] = true
    }

    // A guest-only channel is built from guests: the tone is a quarter or more of its candidate hours. Any other
    // grown-up channel needs homes, and the tone a quarter or more of its home hours; with no homes it takes no guest,
    // so it does not use up a title's guest spot.
    private fun fitsTone(
        l: Int,
        tone: Int,
        homeTone: LongArray,
        homeSum: Long,
    ): Boolean {
        val lane = lanes[l]
        return if (lane.guestOnly) {
            CurationDefaults.GUEST_TONE_DIVISOR * lane.candTone[tone] >= lane.candMs
        } else {
            homeSum > 0 && CurationDefaults.GUEST_TONE_DIVISOR * homeTone[tone] >= homeSum
        }
    }

    // While guests take more than 3/7 of the home hours (over 30 % of the airtime), drop the weakest guest: the lowest
    // score, and among equal scores the later title ID. Guest-only channels are exempt.
    private fun capGuests(l: Int) {
        val lane = lanes[l]
        var homeMs = 0L
        var guestMs = 0L
        var guests = 0
        for (p in lane.cand.indices) {
            if (home[l][p]) homeMs += lane.ms[p]
            if (guest[l][p]) {
                guestMs += lane.ms[p]
                guests++
            }
        }
        if (guestMs * CurationDefaults.GUEST_DEN <= homeMs * CurationDefaults.GUEST_NUM) return
        check(guests <= GUEST_MASK) { "Too many guests to order" }
        val positions = IntArray(guests)
        val keys = LongArray(guests)
        var g = 0
        for (p in lane.cand.indices) {
            if (!guest[l][p]) continue
            positions[g] = p
            // Ascending keys: the lower score first; among equal scores a later position (a later title ID) first.
            keys[g] = (lane.score[p] shl GUEST_BITS) + (GUEST_MASK - g)
            g++
        }
        keys.sort()
        var k = 0
        while (guestMs * CurationDefaults.GUEST_DEN > homeMs * CurationDefaults.GUEST_NUM) {
            val p = positions[(GUEST_MASK - (keys[k++] and GUEST_MASK)).toInt()]
            guest[l][p] = false
            guestMs -= lane.ms[p]
        }
    }

    // items = claimed = the members' airable items in canonical-ID order. keeps: every member series over the share
    // cap of the members' hours keeps the cap (films never). weights: anchor 3, home 2, otherwise 1 (left out).
    private fun poolOf(l: Int): CuratedPool {
        val lane = lanes[l]
        val items = ArrayList<ScheduleItem>()
        for (i in lane.pool.indices) {
            val pos = lane.itemPos[i]
            if (pos >= 0 && isMember(l, pos)) items.add(lane.pool[i])
        }
        var total = 0L
        for (p in lane.cand.indices) if (isMember(l, p)) total += lane.ms[p]
        val cap = CurationDefaults.shareCapMs(total)
        val keeps = HashMap<CanonicalId, Long>()
        val weights = HashMap<CanonicalId, Int>()
        for (p in lane.cand.indices) {
            if (!isMember(l, p)) continue
            val title = titles[lane.cand[p]].title
            if (title.isSeries && lane.ms[p] > cap) keeps[title.id] = cap
            val weight = weightOf(lane.anchor[p], home[l][p])
            if (weight != CurationDefaults.WEIGHT_GUEST) weights[title.id] = weight
        }
        return CuratedPool(items, items, TitleWeights.of(weights), TitleKeeps.of(keeps))
    }
}

// Puts entry [e] into the best-first [slots] when it beats one: strictly, so the earlier (lower number) keeps a tie.
private fun offer(
    slots: IntArray,
    e: Int,
    entryScore: LongArray,
) {
    var i = 0
    while (i < slots.size && slots[i] >= 0 && entryScore[e] <= entryScore[slots[i]]) i++
    if (i == slots.size) return
    for (j in slots.size - 1 downTo i + 1) slots[j] = slots[j - 1]
    slots[i] = e
}

private fun weightOf(
    anchor: Boolean,
    home: Boolean,
): Int =
    when {
        anchor -> CurationDefaults.WEIGHT_ANCHOR
        home -> CurationDefaults.WEIGHT_HOME
        else -> CurationDefaults.WEIGHT_GUEST
    }
