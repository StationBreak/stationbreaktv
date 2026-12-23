// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

// A guest's packed sort key keeps its index in the low bits: far more than any channel's candidates.
private const val GUEST_BITS = 24
private const val GUEST_MASK = (1L shl GUEST_BITS) - 1

/**
 * The guests of a curation run: where grown-up channels take a title as a guest, and the cap that drops the weakest.
 * It marks the run's [marks]; the [homeLane] of each title is the lane that homes it, or -1.
 */
internal class GuestPlacer(
    private val lanes: Array<Lane>,
    private val titles: Array<FoldedTitle>,
    private val entries: EntryIndex,
    private val marks: Marks,
    private val homeLane: IntArray,
) {
    // Any title that is not made for kids (design §5) guests on at most MAX_GUESTS other grown-up channels where its
    // tone fits, best fit first, ties to the lower number; its home may be a kid channel. See [fitsTone].
    fun place() {
        val homeTone = Array(lanes.size) { LongArray(TONES) }
        val homeSum = LongArray(lanes.size)
        for (l in lanes.indices) {
            val lane = lanes[l]
            for (p in lane.cand.indices) {
                if (!marks.home[l][p]) continue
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
        for (e in entries.start[t] until entries.start[t + 1]) {
            val l = entries.lane[e]
            if (l != h && !lanes[l].kid && fitsTone(l, tone, homeTone[l], homeSum[l])) offer(slots, e, entries.score)
        }
        for (e in slots) if (e >= 0) marks.guest[entries.lane[e]][entries.pos[e]] = true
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
            if (marks.home[l][p]) homeMs += lane.ms[p]
            if (marks.guest[l][p]) {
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
            if (!marks.guest[l][p]) continue
            positions[g] = p
            // Ascending keys: the lower score first; among equal scores a later position (a later title ID) first.
            keys[g] = (lane.score[p] shl GUEST_BITS) + (GUEST_MASK - g)
            g++
        }
        keys.sort()
        var k = 0
        while (guestMs * CurationDefaults.GUEST_DEN > homeMs * CurationDefaults.GUEST_NUM) {
            val p = positions[(GUEST_MASK - (keys[k++] and GUEST_MASK)).toInt()]
            marks.guest[l][p] = false
            guestMs -= lane.ms[p]
        }
    }

    fun capAll() {
        for (l in lanes.indices) if (!lanes[l].kid && !lanes[l].guestOnly) capGuests(l)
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
