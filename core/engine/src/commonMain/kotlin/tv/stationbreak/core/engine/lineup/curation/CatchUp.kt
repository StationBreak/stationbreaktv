// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.engine.lineup.CatchAll
import tv.stationbreak.core.engine.lineup.LeftoversWalk
import tv.stationbreak.core.model.CanonicalId

/**
 * The candidate channels of every title over a fixed set of [lanes]: entries `start[t]` until `start[t + 1]` give
 * (lane, candidate position, score), in lane order, which is channel order.
 */
internal class EntryIndex(
    lanes: Array<Lane>,
    titleCount: Int,
) {
    val start = IntArray(titleCount + 1)
    val lane: IntArray
    val pos: IntArray
    val score: LongArray

    init {
        for (l in lanes) for (t in l.cand) start[t + 1]++
        for (t in 0 until titleCount) start[t + 1] += start[t]
        lane = IntArray(start[titleCount])
        pos = IntArray(lane.size)
        score = LongArray(lane.size)
        val fill = start.copyOf()
        for (l in lanes.indices) {
            val cand = lanes[l].cand
            for (p in cand.indices) {
                val e = fill[cand[p]]++
                lane[e] = l
                pos[e] = p
                score[e] = lanes[l].score[p]
            }
        }
    }
}

/** The run's marks, parallel to each lane's candidates: which titles a channel homes, and which it has as guests. */
internal class Marks(
    private val lanes: Array<Lane>,
) {
    val home = Array(lanes.size) { BooleanArray(lanes[it].cand.size) }
    val guest = Array(lanes.size) { BooleanArray(lanes[it].cand.size) }

    // A member airs here: every candidate of a kid channel, the homes and guests of a grown-up one.
    fun isMember(
        l: Int,
        p: Int,
    ): Boolean = lanes[l].kid || home[l][p] || guest[l][p]
}

/**
 * #1440 (c), the evidence catch-up: a title with kid or teen evidence whose items are all family-legal (the highest
 * item tier is one a catch-all takes) and that airs on 100+ channels only, not on any 1-99 channel, as home or
 * guest, leaves them: it is a member nowhere, so no 100+ channel claims it and the catch-all that takes it does.
 * That is a move, not a copy, and only when the leftovers [walk] really airs every item the title has on a 100+
 * channel ([LeftoversWalk]): none withheld (an opt-in or hidden channel's pool), none dropped by the walk's
 * policies, ceilings or evidence tests, none taken first by a leftovers channel that is off or hidden. Else the
 * title stays, as it did before.
 */
internal class CatchUp(
    private val built: LaneBuilder,
    private val lanes: Array<Lane>,
    private val entries: EntryIndex,
    private val marks: Marks,
    private val walk: LeftoversWalk,
) {
    private val titles = built.titles
    private val releasedIds = HashSet<CanonicalId>()

    /** The titles the catch-up released: members of no 100+ channel any more. */
    val released: Set<CanonicalId> get() = releasedIds

    /** Moves the releasable titles out of their 100+ channels. Returns whether any title moved. */
    fun run(): Boolean {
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
        val release = BooleanArray(titles.size) { movesToCatchAll(it) }
        for (l in lanes.indices) {
            val lane = lanes[l]
            for (i in lane.pool.indices) {
                val pos = lane.itemPos[i]
                val t = if (pos >= 0 && marks.isMember(l, pos)) lane.cand[pos] else -1
                if (t >= 0 && release[t] && !built.airsOnLeftovers(lane.pool[i], t, walk)) release[t] = false
            }
        }
        return release.takeIf { r -> r.any { it } }
    }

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
        for (e in entries.start[t] until entries.start[t + 1]) {
            val l = entries.lane[e]
            if (lanes[l].channel.inYoungBand == young && marks.isMember(l, entries.pos[e])) return true
        }
        return false
    }

    private fun clearMarks(t: Int) {
        for (e in entries.start[t] until entries.start[t + 1]) {
            marks.home[entries.lane[e]][entries.pos[e]] = false
            marks.guest[entries.lane[e]][entries.pos[e]] = false
        }
    }
}
