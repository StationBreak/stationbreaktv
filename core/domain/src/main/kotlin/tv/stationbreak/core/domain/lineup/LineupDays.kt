// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.filler.FillerPlan
import tv.stationbreak.core.domain.filler.FillerPool
import tv.stationbreak.core.domain.lineup.repair.ChannelRepair
import tv.stationbreak.core.domain.lineup.repair.Composed
import tv.stationbreak.core.domain.watched.WatchedView
import tv.stationbreak.core.engine.GroupCollections
import tv.stationbreak.core.engine.GrownUpHold
import tv.stationbreak.core.engine.Pool
import tv.stationbreak.core.engine.PoolCounts
import tv.stationbreak.core.engine.PoolEvaluator
import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.lineup.CatchAll
import tv.stationbreak.core.engine.lineup.ChannelCeilings
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.HouseholdSources
import tv.stationbreak.core.engine.lineup.KidStatus.basePolicyOf
import tv.stationbreak.core.engine.lineup.KidStatus.policyAcrossDaysOf
import tv.stationbreak.core.engine.lineup.KidStatus.policyOf
import tv.stationbreak.core.engine.lineup.Leftovers
import tv.stationbreak.core.engine.lineup.LeftoversRecipe
import tv.stationbreak.core.engine.lineup.LeftoversStep
import tv.stationbreak.core.engine.lineup.LeftoversWalk
import tv.stationbreak.core.engine.lineup.LibraryNames
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.LineupDay
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.engine.lineup.Recipe
import tv.stationbreak.core.engine.lineup.RecipeResolver
import tv.stationbreak.core.engine.lineup.StarterCatalogView
import tv.stationbreak.core.engine.lineup.curation.CuratedPool
import tv.stationbreak.core.engine.lineup.curation.Curation
import tv.stationbreak.core.engine.lineup.curation.CurationChannel
import tv.stationbreak.core.engine.lineup.curation.Homes
import tv.stationbreak.core.engine.lineup.householdFor
import tv.stationbreak.core.engine.lineup.isCuratedOn
import tv.stationbreak.core.engine.lineup.leavesBy
import tv.stationbreak.core.engine.lineup.rulesFor
import tv.stationbreak.core.engine.lineup.startsAfter
import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.CollectionNames
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.FilmCollections
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.SchedulerSettings
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filters
import tv.stationbreak.core.rules.RatingLadder
import tv.stationbreak.core.rules.Source
import tv.stationbreak.core.scheduler.Day
import tv.stationbreak.core.scheduler.EpochPool
import tv.stationbreak.core.scheduler.Epochs
import tv.stationbreak.core.scheduler.buildWindowedDay
import tv.stationbreak.core.scheduler.composedDay
import kotlin.time.TimeSource
import tv.stationbreak.core.engine.lineup.rulesAt as dayRulesAt

/**
 * A switched-on channel's broadcast day: its [settings], the epoch [n] and that day's [pool] (`EpochPool.build` and
 * then the trim window, `EpochPool.dayPool`), in canonical-ID order, its [films] (empty unless the channel's ordering
 * reads collections) and its [weights] (a curated day's, spec 23; else none). With
 * `buildWindowedDay(settings, pool, n, films, weights, keeps)` it is the input of the day's schedule (the pool is
 * windowed already, so [keeps] only feed the period of a rules format 6 curated day); [pool], [films], [weights] and
 * [keeps] are what is kept on disk. [hidden] is
 * why the day is empty, or null. [ceilingRank] is the tier of the ceiling the channel is scheduled under, or null for
 * none.
 *
 * Those are the day as built from the library: the **unrepaired build**, the one thing ever written to disk. The
 * per-TV repair record of the day ([record], spec 26) is laid over it when the day is read: [day] is the record's
 * composed day (`RepairedDay.compose`), [hiddenAt] its empty reason, [dayPool] its day pool and [fixRemainders] the
 * unnamed rests of its fixes. With no record they are the build's, unchanged. A repaired day whose cut-off was not read
 * has no build at all ([built] false: [pool], [films] and [weights] are empty and [hidden] null), and is never written.
 */
@Suppress("LongParameterList") // The day's fixed facts, one for one.
internal class ChannelDay private constructor(
    val channel: LineupChannel,
    val name: String,
    val settings: SchedulerSettings,
    val n: Long,
    val pool: List<ScheduleItem>,
    val films: FilmCollections,
    val weights: TitleWeights,
    /**
     * The keeps the day's pool was windowed with (not applied again: [pool] is windowed already). Only the period of a
     * rules format 6 curated day reads them, in the layout and in a repair's tail, so both agree (`buildWindowedDay`).
     * Kept on disk with the day, so a restored day has them ([DaySnapshotCodec]). An [unbuilt] day has none, and a
     * day that plays passes is never unbuilt ([cutsAndUnbuilt]).
     */
    val keeps: TitleKeeps,
    val hidden: HiddenReason?,
    val ceilingRank: Int?,
    // The built schedule of the day, worked out on first use and kept (the days are cached, so it is built once).
    private val layout: Lazy<Day>,
    /** Whether [pool], [films], [weights] and [hidden] are a build's (false: a repaired day made from its record). */
    val built: Boolean = true,
    // The day's record laid over the build, and the composed day, worked out on first use.
    private val recorded: Recorded? = null,
    /**
     * The titles (a show's ID, a film's ID) of the day pool whose home is this channel, as the build's curation placed
     * them; kept on disk with the day ([DaySnapshotCodec], format 8). The empty set is a fact: the channel is home to
     * none (a custom channel, the leftovers, a day with nothing to air). Null means unknown: the day was read back
     * from a file of format 7 or older, or it is [unbuilt] (a repaired day made from its record, with no build). Only
     * [ChannelHoldings] reads it, and for null it lists no
     * homes at all rather than guess them from the weights, which cannot tell a home from a guest anchor.
     */
    val homed: Set<CanonicalId>?,
    /** Whether the rules in force on this day ask for filler: what the scheduler laid, not the stored rules. */
    val fillerOn: Boolean,
    // The filler laid on the tail of a repaired day. A day with no build has the plan without filler items: its
    // snapshot is not read, so it lays the station-ID gap and nothing else (#1862).
    private val filler: FillerPlan?,
) {
    companion object {
        /**
         * A day made now: [pool] is the pool of the epoch ([EpochPool.build]) and must not be windowed already, and the
         * day's pool is that with the trim window of [keeps] applied, worked out here once (no layout is built): the
         * one place the window is applied to a day of a lineup. A day restored from disk is made with [windowed]: what
         * was kept is the windowed pool already, so it is not windowed again, and its [keeps] are the ones it was
         * windowed with.
         */
        @Suppress("LongParameterList") // The day's fixed facts, one for one.
        fun of(
            channel: LineupChannel,
            name: String,
            settings: SchedulerSettings,
            n: Long,
            pool: List<ScheduleItem>,
            films: FilmCollections,
            hidden: HiddenReason?,
            ceilingRank: Int?,
            keeps: TitleKeeps,
            homed: Set<CanonicalId>?,
            weights: TitleWeights = TitleWeights.NONE,
            laidOut: (n: Long, ms: Long) -> Unit = { _, _ -> },
            windowed: Boolean = false,
            filler: FillerPlan? = null,
        ): ChannelDay {
            val dayPool = if (windowed) pool else EpochPool.dayPool(pool, n, keeps)
            // The weights of the titles the windowed day holds only: what the days file is checked against on read.
            val dayWeights = weightsIn(weights, dayPool)
            // And the home set of the titles the day holds only, null staying null: a file never names a title the day
            // does not air.
            val dayHomed = homed?.let { homedIn(it, dayPool) }
            val layout = layoutOf(settings, dayPool, n, films, dayWeights, keeps, laidOut, filler)
            return ChannelDay(
                channel,
                name,
                settings,
                n,
                dayPool,
                films,
                dayWeights,
                keeps,
                hidden,
                ceilingRank,
                layout,
                homed = dayHomed,
                fillerOn = filler != null,
                filler = filler,
            )
        }
    }

    // A record and the day it composes, shared by every copy of this day that shows the same record.
    private class Recorded(
        val record: DayRecord,
        val composed: Lazy<Composed>,
        val day: Lazy<Day>,
    )

    /** When the day starts, in milliseconds since 1970. */
    val epochStartMs: Long get() = Epochs.epochStart(settings, n)

    /** When the day ends: the next one's start. */
    val epochEndMs: Long get() = epochStartMs + settings.epochMs

    /** The day's repair record (its repair and fixes), or null when nothing is recorded for it. */
    val record: DayRecord? get() = recorded?.record

    /** The day's schedule: the build's layout, or with a [record] the day it composes. */
    val day: Day get() = recorded?.day?.value ?: layout.value

    /** Whether the layout of the day has been worked out (reading [day] before then does that work). */
    val isLaidOut: Boolean get() = recorded?.day?.isInitialized() ?: layout.isInitialized()

    /** The starts of the blocks of [day] that are the unnamed rest of a recorded fix: never filled again. */
    val fixRemainders: Set<Long> get() =
        recorded
            ?.composed
            ?.value
            ?.fixRemainders
            .orEmpty()

    /**
     * Why the day is hidden at [atMs]: the build's [hidden], or on a repaired day nothing while its kept window airs
     * and the recorded tail's reason ([ChannelRepair.tailHidden]) from the pin's end, read from the record alone.
     */
    fun hiddenAt(atMs: Long): HiddenReason? {
        val repair = record?.repair ?: return hidden
        return if (atMs >= repair.pinEndMs) repair.tailHidden else null
    }

    /**
     * The day pool (the shared vocabulary's, defined once): [pool] for a day with no repair, and for a repaired day
     * the tail pool, the distinct items of the recorded tail, resolved by id by [read] once (`scheduleItemsOf` at
     * the day's cut-off) and kept with the record. It is what the naming fill and the stand-ins pick from.
     */
    suspend fun dayPool(read: TailRead): List<ScheduleItem> {
        val record = record?.takeIf { it.repair != null } ?: return pool
        return record.tailPool { read(it, Epochs.cutoff(settings, n)) }
    }

    /**
     * This day as [channel] of a later lineup shows it, at its number and under its [name]: the pool and the layout
     * (worked out or not) are this day's own, so nothing is built again. Only for a lineup whose days have the same
     * inputs ([LineupDays.inputsOf]).
     */
    fun shownAs(
        channel: LineupChannel,
        name: String,
    ): ChannelDay = copy(channel, name, recorded)

    private fun copy(
        channel: LineupChannel,
        name: String,
        recorded: Recorded?,
    ) = ChannelDay(
        channel,
        name,
        settings,
        n,
        pool,
        films,
        weights,
        keeps,
        hidden,
        ceilingRank,
        layout,
        built,
        recorded,
        homed,
        fillerOn,
        filler,
    )

    /** This day with [next] laid over its build instead of its record; this very day when the record is the same. */
    fun withRecord(next: DayRecord?): ChannelDay {
        if (next?.digest == record?.digest) return this
        val recorded =
            next?.let { r ->
                val start = epochStartMs
                val end = epochEndMs
                val tailFiller = filler?.forTail(end)
                val composed = lazy { r.compose(start, end, tailFiller) { layout.value.blocks } }
                Recorded(r, composed, lazy { composedDay(n, start, end, composed.value.blocks, pool) })
            }
        return copy(channel, name, recorded)
    }

    /** This day with nothing of a build: a repaired day made from its record, whose cut-off was not read. */
    fun unbuilt(): ChannelDay {
        val none = emptyList<ScheduleItem>()
        val built = false
        return ChannelDay(
            channel,
            name,
            settings,
            n,
            none,
            NO_FILMS,
            NO_WEIGHTS,
            TitleKeeps.NONE,
            null,
            ceilingRank,
            layout,
            built,
            homed = null,
            fillerOn = fillerOn,
            filler = filler?.withoutPool(),
        )
    }
}

@Suppress("LongParameterList") // buildDay's inputs and the timing hook.
private fun layoutOf(
    settings: SchedulerSettings,
    pool: List<ScheduleItem>,
    n: Long,
    films: FilmCollections,
    weights: TitleWeights,
    keeps: TitleKeeps,
    laidOut: (n: Long, ms: Long) -> Unit,
    filler: FillerPlan?,
): Lazy<Day> =
    lazy {
        val began = TimeSource.Monotonic.markNow()
        // The pool is already the day's pool (windowed when the day was made), so the layout does not window it again;
        // the keeps are for the period of a version 6 curated day only.
        val built =
            buildWindowedDay(settings, pool, n, films, weights, keeps).also {
                laidOut(n, began.elapsedNow().inWholeMilliseconds)
            }
        // Filler (ADR-0037) goes on the built blocks, so the guide and the player, which both read this day, agree.
        filler?.let { composedDay(n, built.startMs, built.endMs, it.applyTo(built.blocks, built.endMs), pool) } ?: built
    }

/** No film is in a collection: a leftovers channel's side map, and a channel whose ordering does not read one. */
internal val NO_FILMS: FilmCollections = FilmCollections.of(emptyMap())

/**
 * A snapshot a day is built from: the cut-off it is read at, and whether the extras filter was applied to it. Two days
 * of one cut-off can differ in the second (the filter starts at a day start, and days of other timing start elsewhere),
 * and then they are two snapshots. [dayStartMs] is when the day starts: the rules of a starter and the "Use my
 * collections" flag are those of that day, so what the leftovers withhold is worked out per day start. The snapshot
 * itself is read by [cutoffMs] and [extras] alone.
 */
internal data class Cut(
    val cutoffMs: Long,
    val extras: Boolean,
    val dayStartMs: Long,
) : Comparable<Cut> {
    override fun compareTo(other: Cut): Int = compareValuesBy(this, other, Cut::cutoffMs, Cut::extras, Cut::dayStartMs)
}

/**
 * The curation a day reads (spec 23): the curated on-set [on] (channel IDs, ascending) and the "Use my collections"
 * flag in force that day, [basis] when both are the lineup's basis (the day starts before `CurationBasis.fromMs`).
 * A value: with the snapshot of the day's cut it decides every curated pool, keep and weight of the day, so the day
 * build works the curation out once per cut and [DayCuration].
 */
internal data class DayCuration(
    val on: List<ChannelId>,
    val household: Boolean,
    val basis: Boolean,
) {
    /** This value as text, for the days' key. */
    fun text(): String = "on=${on.joinToString(",") { it.value }} household=$household basis=$basis"
}

/**
 * A switched-on channel that can be scheduled, with the day that holds the moment asked about. [extras] is whether the
 * extras filter applies to the day (its start is at or after the lineup's boundary, [LineupDays.scheduled]).
 * [curation] is the curation of the day for a curated starter (what it airs is cut from it) and for a leftovers
 * channel (what it claims from it), and null for any other channel: it travels with the day, and the days' key on
 * disk hashes it (`PersistedDays.keyOf`). [starting] is a channel switched on for a later boundary
 * (`LineupChannel.onSinceMs` after the moment asked about): its day is empty, and a leftovers channel that starts
 * later claims nothing either, as `leavesAtMs` in reverse.
 */
@Suppress("LongParameterList") // One scheduled day: the channel, its settings, its day and what it was built under.
internal class Scheduled(
    val channel: LineupChannel,
    val settings: SchedulerSettings,
    val n: Long,
    val extras: Boolean = false,
    val curation: DayCuration? = null,
    val starting: Boolean = false,
    /** The account's move marker the day was worked out under (ADR-0034); null: none known. */
    val moveMarkerMs: Long?,
    /** The viewer's filler choices the day was worked out under (#1821). */
    val fillers: FillerChoices = FillerChoices.NONE,
    /** What the viewer has watched, as the day was worked out under it (#95). */
    val watched: WatchedView = WatchedView.NONE,
) {
    /** The day's cut-off (`S - G`): the library snapshot the day is built from is read at it. */
    val cutoffMs: Long get() = Epochs.cutoff(settings, n)

    /** When the day starts, in milliseconds since 1970. */
    val dayStartMs: Long get() = Epochs.epochStart(settings, n)

    /** The snapshot the day is built from. */
    val cut: Cut get() = Cut(cutoffMs, extras, dayStartMs)
}

/**
 * Works out a lineup's broadcast days at one moment (spec 12) from one library snapshot per distinct cut-off, read by
 * the caller (#275: never `scheduleItems`).
 *
 * A channel is scheduled when it is on, has a number and has usable rules or is a leftovers channel. A rules channel's
 * day pool is its pool (`PoolEvaluator`) for the day (`EpochPool.build`). A curated starter's (spec 23: an unedited
 * starter whose rules for the day are programmed) is its pool as `Curation.curate` cuts it over the day's on-set (the
 * basis's before its boundary, else the curated starters scheduled that day), worked out once per cut-off and on-set,
 * with the trim window of its keeps and its weights; one switched on after the basis was taken airs its pool: the
 * titles no basis channel homes as its own (weight 2) and the rest as guests (weight 1, [Curation.lateOn]). The
 * curation only ever takes items out of pools the holds already narrowed. A leftovers channel airs what is left after
 * claiming, against its own snapshot:
 * - every item in the epoch pool of every switched-on channel that is neither curated nor a leftovers channel, and
 *   every item the day's curation claims: the basis on-set's before its boundary, scheduled today or not, and the
 *   scheduled curated starters' from it (A5, F5), so a switch in the middle of a day leaves the leftovers' day alone;
 * - every item of the pool of every opt-in catalog recipe, on or not, as the lineup's channel holds it for the day
 *   (`rulesFor`), and, unless that channel is an unedited starter of the recipe, also as the catalog resolves it;
 * - every item of the pool of every channel the user hid, under its rules for the day;
 * - the pools of the leftovers channels before it, ceilinged ones first (so the grown-up leftovers leaves out what the
 *   kids' leftovers airs, or would air if the user hid it).
 *
 * The rating ceiling a channel is scheduled under never comes from the stored lineup alone ([Ceilings.of]): a leftovers
 * channel whose key is in the catalog takes the catalog's, an unedited starter of a kid-safe recipe takes the recipe's,
 * an edited one keeps its own but never above PG, and any channel numbered in the Kids band is held to PG at most.
 *
 * A kid channel ([KidStatus.isKidChannel]: numbered in the Kids band, or a key that was ever kid-safe) is also held to
 * made-for-kids content (spec 18): every pool it gets, ruled, leftovers and withheld, is evaluated with the hold, and
 * its cache key carries the policy. A hidden or opt-in kid channel withholds only what it would air if shown, so what
 * the hold keeps off it is not offered to the grown-up channels either.
 *
 * Any other starter, edited or not, and the grown-up leftovers are grown-up (ADR-0020, grown-up-hold-4): they drop
 * what a kid channel could take ([GrownUpHold.dropsFromGrownUp]), with their own cache key. A custom channel is open,
 * and so is the grown-up leftovers while no kid leftovers channel is on. What the kid hold refuses stays on the
 * grown-up side. [KidStatus.policyOf] decides all of this.
 *
 * Known edge, accepted: an unusable channel has no pool, so if the user hid one its content can reach the leftovers.
 */
@Suppress("TooManyFunctions") // A lineup's days: worked out, restored, keyed and rebound together.
internal class LineupDays(
    private val catalog: StarterCatalogView,
    // Whether the viewer's filler choices apply (#1836): Pro is on. Off, a day is built as if none were stored. Not
    // defaulted: a caller that forgot it would apply the choices without Pro.
    private val fillersOn: () -> Boolean,
    private val laidOut: (n: Long, ms: Long) -> Unit = { _, _ -> },
    // Told when a leftovers channel's day is not its curated starters' day (never with the shipped timings).
    private val claimsMismatch: () -> Unit = {},
    // Told when one scheduled list holds two move markers (never from one `scheduled` call).
    private val markersMismatch: () -> Unit = {},
) {
    private val ceilings = Ceilings(catalog)
    private val recipes: Map<String, Recipe> by lazy { catalog.recipes.associateBy { it.key } }

    /**
     * The channels of [lineup] that are scheduled at [atMs], in number order. Reads nothing. A day is filtered of
     * extras when its start is at or after [extrasFromMs] (the account's `RefreshMeta.extrasFromMs`; null is never).
     * Whether a channel is on the air on that day is the engine's shared rule, decided by the day and never by the
     * moment asked about, so every lookup of one day agrees: a channel that leaves the lineup by the day's start
     * ([leavesBy]) is not scheduled; one that starts on a later day ([startsAfter], a planner switch-on for the
     * boundary) is [Scheduled.starting], with an empty day (`HiddenReason.EmptyToday`, so the guide leaves it out until
     * it starts); which starters are curated is [isCuratedOn], as the planner reads it. A starter's settings are those
     * of the rules for the day that holds [atMs] (`rulesFor`), not today's newest.
     */
    @Suppress("LongParameterList") // The viewer's account choices ride along, one each.
    fun scheduled(
        lineup: Lineup,
        atMs: Long,
        extrasFromMs: Long?,
        moveMarkerMs: Long?,
        fillers: FillerChoices = FillerChoices.NONE,
        watched: WatchedView = WatchedView.NONE,
    ): List<Scheduled> {
        val ruled = ruledAt(lineup, atMs, moveMarkerMs)
        // The curated starters on the air on each day start: the on-set of that day, unless the basis holds it.
        // A starter the planner switched on for a later boundary is not on the air on this day: it has a day with
        // nothing in it, and takes no part in that day's curation.
        val curatedOn = HashMap<Long, MutableList<ChannelId>>()
        for ((channel, settings) in ruled) {
            val day = lineupDayOf(settings, atMs)
            if (!channel.startsAfter(day) && isCurated(channel, day.startMs)) {
                curatedOn.getOrPut(day.startMs) { ArrayList() }.add(channel.id)
            }
        }
        val curations = HashMap<Long, DayCuration>()
        return ruled.map { (channel, settings) ->
            val n = Epochs.epochNumber(settings, atMs)
            val day = lineupDayOf(settings, atMs)
            val start = day.startMs
            val starting = channel.startsAfter(day)
            val reads = !starting && (channel.source is ChannelSource.Leftovers || isCurated(channel, start))
            val curation =
                if (reads) curations.getOrPut(start) { curationOf(lineup, start, curatedOn[start].orEmpty()) } else null
            val extras = extrasFromMs != null && start >= extrasFromMs
            Scheduled(channel, settings, n, extras, curation, starting, moveMarkerMs, fillersApplied(fillers), watched)
        }
    }

    // The channels of [lineup] on, numbered, with settings, and not gone by the day of each that holds [atMs]
    // ([leavesBy]), in number order, each with its settings.
    private fun ruledAt(
        lineup: Lineup,
        atMs: Long,
        moveMarkerMs: Long?,
    ): List<Pair<LineupChannel, SchedulerSettings>> {
        val ruled = ArrayList<Pair<LineupChannel, SchedulerSettings>>()
        for (channel in lineup.channels.sortedWith(CHANNEL_ORDER)) {
            val numberedOn = channel.state == ChannelState.On && channel.number != null
            val settings = if (numberedOn) settingsOf(channel, lineup, moveMarkerMs, atMs) else null
            if (settings != null && !channel.leavesBy(lineupDayOf(settings, atMs))) ruled += channel to settings
        }
        return ruled
    }

    // The move marker the days of [scheduled] were worked out under (one `scheduled` call has one); none for no days.
    // One marker per scheduled list (ADR-0034): checked, not implied. Two are reported and the first is used, so the
    // build goes on rather than throwing in the lineup path.
    private fun markerOf(scheduled: List<Scheduled>): Long? {
        val marker = scheduled.firstOrNull()?.moveMarkerMs
        if (!scheduled.all { it.moveMarkerMs == marker }) markersMismatch()
        return marker
    }

    // [channel] curated on the day that starts at [dayStartMs]: the engine's shared rule with this catalog's recipes.
    private fun isCurated(
        channel: LineupChannel,
        dayStartMs: Long,
    ): Boolean = channel.isCuratedOn(dayStartMs, recipes.keys)

    // The curation of the day that starts at [dayStartMs]: the basis's on-set and flag before its boundary (A5),
    // else the curated starters scheduled that day ([scheduledOn]) and the flag in force.
    private fun curationOf(
        lineup: Lineup,
        dayStartMs: Long,
        scheduledOn: List<ChannelId>,
    ): DayCuration {
        val basis = lineup.curationBasis
        return if (basis != null && dayStartMs < basis.fromMs) {
            DayCuration(basis.on.sortedBy { it.value }, basis.household, basis = true)
        } else {
            DayCuration(scheduledOn.sortedBy { it.value }, lineup.householdFor(dayStartMs), basis = false)
        }
    }

    /**
     * Everything of [lineup] that a day's pool and empty reason depend on, as a SHA-256 (hex), so that two lineups
     * whose days are the same give the same digest whatever their numbers and names. With the library snapshots, the
     * catalog and the moment (which day of each channel) it is the whole input of [days]:
     * - the server and the UTC offset, which every starter and leftovers channel's settings derive from;
     * - every channel, by ID: its state (on, hidden or on the shelf: which pools are aired, withheld or ignored), its
     *   source as stored but for the name in its rules (the rules, the edited flag, the leftovers key and ceiling, an
     *   unusable channel's JSON), the ceiling it is scheduled under ([Ceilings.of]) and its pool policy
     *   ([KidStatus.policyOf]). The last two are where a number counts: the Kids band holds a channel to PG and to
     *   made-for-kids content, so a move into or out of 1-99 that changes either changes the digest;
     * - the order the leftovers channels claim in ([claimOrder]: ceilinged first, then by number), the one other place
     *   numbers count;
     * - [extrasFromMs], when the extras filter starts to apply (the account's `RefreshMeta.extrasFromMs`; every caller
     *   passes the account's value): it decides, with the day's start, which days are filtered;
     * - the day-boundary inputs (spec 23): "Use my collections" (`household`), the curation basis (`basis`), each
     *   channel's `leavesAt`, and a starter's previous rules and their boundary (inside its source). Not
     *   `viewerChoice`, `shelfReason` or `viewerChoicesKnown`: no day depends on them;
     * - the catalog's version (`catalog`: a curated day reads its recipes) and the curation's (`curation`,
     *   `Curation.VERSION_NAME`). Which starters a day curates, and their rules and flag, follow from the channels, the
     *   basis and the day; the curation reads a starter's recipe number, never the channel's, for its ties.
     *
     * Numbers and names that change neither are left out: a renumber or a swap on one side of the Kids band keeps every
     * built day. The day's channel and name are read from the current lineup ([rebound]).
     */
    fun inputsOf(
        lineup: Lineup,
        extrasFromMs: Long?,
        moveMarkerMs: Long?,
        fillers: FillerChoices = FillerChoices.NONE,
        watched: WatchedView = WatchedView.NONE,
    ): String {
        val json = inputsJsonOf(lineup, extrasFromMs, moveMarkerMs, fillers, watched)
        return sha256Hex(json.toString().encodeToByteArray())
    }

    /** The filler [choices] a day is built with: none while the viewer's Pro is off (#1836), stored all the same. */
    fun fillersApplied(choices: FillerChoices): FillerChoices = if (fillersOn()) choices else FillerChoices.NONE

    /** What [inputsOf] hashes. */
    fun inputsJsonOf(
        lineup: Lineup,
        extrasFromMs: Long?,
        moveMarkerMs: Long?,
        fillers: FillerChoices = FillerChoices.NONE,
        watched: WatchedView = WatchedView.NONE,
    ): JsonObject {
        val channels =
            lineup.channels.sortedBy { it.id.value }.map {
                channelInputs(it, policyAcrossDaysOf(it, lineup), householdInputs(it, lineup))
            }
        val claims = claimOrder(lineup).map { JsonPrimitive(it.id.value) }
        return JsonObject(
            linkedMapOf(
                "server" to JsonPrimitive(lineup.serverId.value),
                "offset" to JsonPrimitive(lineup.utcOffsetMinutes),
                "channels" to JsonArray(channels),
                "claims" to JsonArray(claims),
                "extrasFrom" to JsonPrimitive(extrasFromMs),
                "household" to JsonPrimitive(lineup.useMyCollections),
                "basis" to basisInputs(lineup),
                "catalog" to JsonPrimitive(catalog.version),
                "curation" to JsonPrimitive(Curation.VERSION_NAME),
                // The move marker (ADR-0034): custom channels read as format 6 for the days after it.
                "moveMarker" to JsonPrimitive(moveMarkerMs),
            ).also {
                // The viewer's filler choices (#1821): left out when there are none, so a day keys as before.
                val applied = fillersApplied(fillers)
                if (!applied.isEmpty) it["fillers"] = JsonPrimitive(applied.text())
                // The viewer's watched policy and played list (#95): left out when no policy is set.
                if (!watched.choices.isEmpty) it["watched"] = JsonPrimitive(watched.keyText())
            },
        )
    }

    // The curation basis in [inputsOf]: what the days before its boundary were worked out from.
    private fun basisInputs(lineup: Lineup): JsonElement {
        val basis = lineup.curationBasis ?: return JsonNull
        return JsonObject(
            linkedMapOf(
                "fromMs" to JsonPrimitive(basis.fromMs),
                "household" to JsonPrimitive(basis.household),
                "on" to
                    JsonArray(
                        basis.on
                            .map { it.value }
                            .sorted()
                            .map { JsonPrimitive(it) },
                    ),
            ),
        )
    }

    // What one channel contributes to [inputsOf] and to its play key: the one definition of "its days would change".
    // [household] is an unedited starter's "Use my collections" part (its days follow the flag), null for any other.
    // [starting] is null for [inputsOf], which covers every day: the channel's leave time and when it started. For a
    // play key, which covers the one day played, it is whether the channel starts on a later day ([startsAfter]):
    // neither the leave time nor the moment of a switch-on changes that day (a leave at the boundary, or a switch off
    // and on again, moves no key until the boundary).
    private fun channelInputs(
        channel: LineupChannel,
        policy: PoolPolicy,
        household: JsonElement?,
        starting: Boolean? = null,
    ): JsonObject {
        val fields =
            linkedMapOf<String, JsonElement>(
                "id" to JsonPrimitive(channel.id.value),
                "state" to JsonPrimitive(channel.state.name),
                "ceiling" to JsonPrimitive(ceilings.of(channel)),
                "policy" to JsonPrimitive(nameOf(policy)),
            )
        if (starting == null) fields["leavesAt"] = JsonPrimitive(channel.leavesAtMs)
        fields["source"] = LineupCodec.sourceOf(unnamed(channel.source))
        // When a channel on the air started, or starts (a later boundary): its days before then are empty.
        if (channel.state == ChannelState.On) {
            fields[if (starting == null) "onSince" else "starting"] =
                if (starting == null) JsonPrimitive(channel.onSinceMs) else JsonPrimitive(starting)
        }
        if (household != null) fields["household"] = household
        return JsonObject(fields)
    }

    // An unedited starter's household part of [inputsOf]: the flag, and the flag before the basis's boundary.
    private fun householdInputs(
        channel: LineupChannel,
        lineup: Lineup,
    ): JsonElement? {
        if (!channel.isUneditedStarter()) return null
        val basis = lineup.curationBasis
        return JsonObject(
            linkedMapOf(
                "use" to JsonPrimitive(lineup.useMyCollections),
                "basisFromMs" to JsonPrimitive(basis?.fromMs),
                "basisHousehold" to JsonPrimitive(basis?.household),
            ),
        )
    }

    /**
     * [channel]'s play key in [lineup] for the day being played at [atMs], as a digest: it changes whenever this
     * channel's own inputs to that day change (a new play order, a reshuffle, other sources or filters, its pool policy
     * in [lineup]; never a name or a number that changes no pool). It holds only what changes that day: a starter's
     * rules in force that day (`rulesFor`), so new rules waiting for the boundary move it at the boundary; whether the
     * channel starts on a later day, never its leave time (a starter leaving at the boundary keeps its key until
     * then) or the moment it was switched on. An unedited starter's key holds the "Use my collections" flag in force
     * that day, never the flag set for later days; a curated starter's also holds the curation in force that day (F8):
     * the basis's on-set and flag while its boundary is ahead, else the curated on-set, with each member's rules for
     * the day. So a switch, a leave or a flag change in the middle of a day, which waits for the boundary, moves no
     * key until then; at the boundary the background roll writes a new revision and the keys are worked out for the
     * new day. A leftovers channel's days also depend on what the other channels claim, so the guide compares the
     * whole list of keys.
     */
    fun playKeyOf(
        channel: LineupChannel,
        lineup: Lineup,
        atMs: Long,
        moveMarkerMs: Long?,
    ): PlayKey = PlayKeys(lineup, atMs, moveMarkerMs).of(channel)

    /**
     * [playKeyOf] of every channel of [lineup] at [atMs], with what they share worked out once. At a boundary the keys
     * follow the days when the lineup does: the background roll writes a new revision (the basis and past previous
     * rules cleared), and a reader caches keys per revision and day.
     */
    fun playKeysOf(
        lineup: Lineup,
        atMs: Long,
        moveMarkerMs: Long?,
    ): Map<ChannelId, PlayKey> {
        val keys = PlayKeys(lineup, atMs, moveMarkerMs)
        return lineup.channels.associate { it.id to keys.of(it) }
    }

    // The play keys of one lineup at one moment: the scheduled channels and each day's curation part, once.
    private inner class PlayKeys(
        private val lineup: Lineup,
        private val atMs: Long,
        private val moveMarkerMs: Long?,
    ) {
        private val scheduled by lazy { scheduled(lineup, atMs, null, moveMarkerMs) }
        private val curations = HashMap<Long, String>()

        fun of(channel: LineupChannel): PlayKey {
            val day = dayOf(channel)
            val start = day?.first?.takeIf { channel.isUneditedStarter() }
            // The flag in force today only: a toggle waits for the boundary, where the roll's new revision moves the
            // key; never the basis's boundary itself, which a switch elsewhere sets.
            val household = start?.let { JsonObject(linkedMapOf("today" to JsonPrimitive(lineup.householdFor(it)))) }
            // A starter's rules as in force on the day played: a change waiting for the boundary moves no key today.
            val source = channel.source
            val forDay =
                when {
                    day != null && source is ChannelSource.Starter -> {
                        val rules = checkNotNull(dayRulesAt(moveMarkerMs, source, day.first))
                        channel.copy(source = source.withRulesNow(rules))
                    }

                    // A custom channel moved by the marker changes its key at the boundary (ADR-0034).
                    day != null && source is ChannelSource.Custom -> {
                        val rules = checkNotNull(dayRulesAt(moveMarkerMs, source, day.first))
                        channel.copy(source = ChannelSource.Custom(rules))
                    }

                    else -> {
                        channel
                    }
                }
            // The policy of the day played: a kids leftovers channel that starts later or has left is off for it
            // (#623). The day-less fallback is only for a refused channel and is the stricter (kid-safe) direction.
            val policy =
                lineupDayFor(channel)?.let { policyOf(channel, lineup, it) } ?: policyAcrossDaysOf(channel, lineup)
            val inputs = channelInputs(forDay, policy, household, day?.second ?: false)
            val curated = day != null && !day.second && isCurated(channel, day.first)
            val fields = if (curated) JsonObject(inputs + ("curation" to curationPart(checkNotNull(start)))) else inputs
            return PlayKey(sha256Hex(fields.toString().encodeToByteArray()))
        }

        // The start of the day of [channel] that holds [atMs], and whether it starts on a later day; null when its
        // settings are refused.
        private fun dayOf(channel: LineupChannel): Pair<Long, Boolean>? {
            val day = lineupDayFor(channel) ?: return null
            return day.startMs to channel.startsAfter(day)
        }

        // The broadcast day of [channel]'s own settings that holds [atMs]; null when its settings are refused.
        private fun lineupDayFor(channel: LineupChannel): LineupDay? {
            val settings = settingsOf(channel, lineup, moveMarkerMs, atMs) ?: return null
            return lineupDayOf(settings, atMs)
        }

        // A member of the day's on-set in the curation part: its ID, its rules for the day, and (as [channelInputs])
        // the ceiling and pool policy it is curated under; a member no longer in the lineup by its ID alone.
        private fun memberPart(
            id: ChannelId,
            channel: LineupChannel?,
            start: Long,
        ): JsonObject {
            val source = channel?.source as? ChannelSource.Starter
            val fields = linkedMapOf<String, JsonElement>("id" to JsonPrimitive(id.value))
            if (channel != null && source != null) {
                fields["rules"] = LineupCodec.sourceOf(unnamed(source.withRulesNow(source.rulesFor(start))))
                fields["ceiling"] = JsonPrimitive(ceilings.of(channel))
                fields["policy"] = JsonPrimitive(nameOf(basePolicyOf(channel)))
            }
            return JsonObject(fields)
        }

        // The curated starters scheduled on the day that starts at [start].
        private fun curatedOn(start: Long): List<ChannelId> =
            scheduled.filter { it.dayStartMs == start && !it.starting && isCurated(it.channel, start) }.map {
                it.channel.id
            }

        // The curation in force on the day that starts at [start]: its on-set, each member's rules for the day (a
        // member no longer in the lineup by its ID alone), and the flag. One digest per day start.
        private fun curationPart(start: Long): JsonPrimitive {
            val digest =
                curations.getOrPut(start) {
                    val curation = curationOf(lineup, start, curatedOn(start))
                    val byId = lineup.channels.associateBy { it.id }
                    val members = curation.on.map { id -> memberPart(id, byId[id], start) }
                    val part =
                        JsonObject(
                            linkedMapOf(
                                "on" to JsonArray(members),
                                "household" to JsonPrimitive(curation.household),
                                "version" to JsonPrimitive(Curation.VERSION_NAME),
                            ),
                        )
                    sha256Hex(part.toString().encodeToByteArray())
                }
            return JsonPrimitive(digest)
        }
    }

    /**
     * Everything that decides one scheduled channel's built day, besides the library snapshot of its cut-off (#589).
     * Two equal inputs, built from the same library state, give the same [ChannelDay] (name and number apart: they are
     * [rebound]). It is deliberately finer than [inputsOf], which covers every day of the lineup: it holds what the
     * channel's own day reads on the day played, so a lineup change that moves nothing today (a catalog swap's rules
     * waiting for the boundary, a channel starting later) leaves it equal. When in doubt it holds more, never less:
     * an unequal input only costs a build.
     * - [key] is the channel's play key for the day ([playKeyOf]): its rules in force that day, state, ceiling and
     *   pool policy, the household flag of that day, and for a curated starter the curation in force (every member's
     *   rules, ceiling and policy). [server] and [offset] are what every starter's and leftovers' settings derive from.
     * - [settings], [n], [cut], [starting] and [curation] are the day's [Scheduled] itself.
     * - [recipes] are the recipes of a curated starter's or leftovers channel's curation members (the curation reads
     *   a recipe's number, theme and kid flag), the channel's own first.
     * - [claims] is a leftovers channel's, and a curated starter's (its curation reads the leftovers walk, #1440): what
     *   its day reads of the other channels (see [claimsOf]).
     * - [record] is the digest of what the per-TV repair record holds for the day (`TodayRepairs.digestFor`, spec 26),
     *   empty when nothing: the record keeps the lineup's revision, so a change of it changes exactly this input.
     */
    internal data class DayInput(
        val key: PlayKey,
        val server: CanonicalId,
        val offset: Int,
        val settings: SchedulerSettings,
        val n: Long,
        val cut: Cut,
        val starting: Boolean,
        val curation: DayCuration?,
        val recipes: List<Recipe?>,
        val claims: ClaimsInput?,
        val record: String = "",
        /** What the day reads of what the viewer has watched ([WatchedView.inputOf]); empty when nothing. */
        val watched: String = "",
    )

    /**
     * What a leftovers channel's day reads of the rest of the lineup: [channels] (see [ClaimedChannel]), the order the
     * leftovers claim in ([claimOrder]), the household flag of the day (the opt-in recipes read it), and the catalog's
     * opt-in recipes ([optIn]: those not followed as an unedited starter are resolved from the catalog).
     */
    internal data class ClaimsInput(
        val channels: List<ClaimedChannel>,
        val claimOrder: List<ChannelId>,
        val household: Boolean,
        val optIn: List<Recipe>,
    )

    /** One channel as a leftovers day reads it: its play key, its rules for the day, and its scheduled day if any. */
    internal data class ClaimedChannel(
        val id: ChannelId,
        val key: PlayKey,
        val rules: ChannelRules?,
        val settings: SchedulerSettings?,
        val n: Long?,
        val cut: Cut?,
        val starting: Boolean?,
        val curation: DayCuration?,
    )

    /**
     * The [DayInput] of every channel of [scheduled], for [lineup] at [atMs] (the moment [scheduled] is for), with
     * [records] the digests of the days' repair records by channel (none when absent).
     */
    fun dayInputsOf(
        lineup: Lineup,
        scheduled: List<Scheduled>,
        atMs: Long,
        moveMarkerMs: Long?,
        records: Map<ChannelId, String> = emptyMap(),
    ): Map<ChannelId, DayInput> {
        val keys = PlayKeys(lineup, atMs, moveMarkerMs)
        val keyOf = HashMap<ChannelId, PlayKey>()
        val key = { channel: LineupChannel -> keyOf.getOrPut(channel.id) { keys.of(channel) } }
        val byId = lineup.channels.associateBy { it.id }
        val onAir = scheduled.associateBy { it.channel.id }
        val optIn = catalog.recipes.filter { it.optIn }
        val optInIds = optIn.mapTo(HashSet()) { LineupIds.starter(it.key) }
        val claiming = claimOrder(lineup).mapTo(HashSet()) { it.id }
        val out = LinkedHashMap<ChannelId, DayInput>()
        for (s in scheduled) {
            val members = s.curation?.on.orEmpty()
            val recipes =
                if (s.curation == null) emptyList() else (listOf(s.channel.id) + members).map { recipeOf(byId[it]) }
            val leftoversDay = s.channel.source is ChannelSource.Leftovers
            val claims =
                if (!leftoversDay && !s.isCuratedDay()) {
                    null
                } else {
                    // What a leftovers day reads of a channel: one that airs, one the user hid, an opt-in recipe's,
                    // and every leftovers channel in the claim order (one that starts later claims nothing today,
                    // which its [ClaimedChannel.starting] says). Not one that is off, on the shelf, or starting later
                    // and none of those. A curated starter's curation releases a title only when the leftovers walk
                    // airs it (#1440): it reads all of those but the channels that merely air. Its own members' rules
                    // are already in the day's key.
                    val relevant =
                        lineup.channels.filter {
                            val on = onAir[it.id]
                            (leftoversDay && on != null && !on.starting) || it.state == ChannelState.UserHidden ||
                                it.id in optInIds || it.id in claiming
                        }
                    claimsOf(lineup, s, relevant.sortedBy { it.id.value }, onAir, key, optIn)
                }
            out[s.channel.id] =
                DayInput(
                    key(s.channel),
                    lineup.serverId,
                    lineup.utcOffsetMinutes,
                    s.settings,
                    s.n,
                    s.cut,
                    s.starting,
                    s.curation,
                    recipes,
                    claims,
                    records[s.channel.id].orEmpty(),
                    s.watched.inputOf(s.channel.id, s.dayStartMs),
                )
        }
        return out
    }

    // A leftovers day's reads of the rest of the lineup, as values ([ClaimsInput]).
    @Suppress("LongParameterList") // What the leftovers day reads, one for one.
    private fun claimsOf(
        lineup: Lineup,
        s: Scheduled,
        relevant: List<LineupChannel>,
        onAir: Map<ChannelId, Scheduled>,
        key: (LineupChannel) -> PlayKey,
        optIn: List<Recipe>,
    ): ClaimsInput {
        val channels =
            relevant.map {
                val on = onAir[it.id]
                val rules = dayRulesAt(s.moveMarkerMs, it.source, s.dayStartMs)?.copy(name = null)
                ClaimedChannel(
                    it.id,
                    key(it),
                    rules,
                    on?.settings,
                    on?.n,
                    on?.cut,
                    on?.starting,
                    on?.curation,
                )
            }
        return ClaimsInput(channels, claimOrder(lineup).map { it.id }, lineup.householdFor(s.dayStartMs), optIn)
    }

    private fun recipeOf(channel: LineupChannel?): Recipe? {
        val starter = channel?.source as? ChannelSource.Starter
        return starter?.let { recipes[it.recipeKey] }
    }

    /** Whether [built] are already [scheduled]'s days as its lineup shows them: its very channels, in its order. */
    fun isShownAs(
        built: List<ChannelDay>,
        scheduled: List<Scheduled>,
    ): Boolean = built.size == scheduled.size && built.indices.all { built[it].channel === scheduled[it].channel }

    /**
     * [built], the days of a lineup with the same [inputsOf] as [scheduled]'s, as [scheduled] shows them: in its
     * order, each with its channel (so its number) and its name. [built] itself when it already is.
     */
    fun rebound(
        built: List<ChannelDay>,
        scheduled: List<Scheduled>,
    ): List<ChannelDay> {
        if (isShownAs(built, scheduled)) return built
        val byId = built.associateBy { it.channel.id }
        return scheduled.map { s ->
            val day = checkNotNull(byId[s.channel.id]) { "Days of the same inputs are of the same channels" }
            if (day.channel === s.channel) day else day.shownAs(s.channel, s.channel.displayName(catalog))
        }
    }

    /**
     * The days of [scheduled] (from [scheduled] for [lineup]), each from `snapshots[cutoffMs]`, or from
     * `filteredSnapshots[cutoffMs]` (the same snapshot with the extras taken out) for a day with [Scheduled.extras].
     * [beforeChannel] is called before each channel's day is worked out; a caller that has stopped needing the days
     * throws from it. [finished] is told each day that was built (not a reused one) as soon as it is.
     * [evaluated] is called once per `PoolEvaluator.evaluate` run, to count them. A channel in
     * [reused] is given that day, as the channel [scheduled] shows it, and nothing of it is worked out: the caller
     * vouches that its [DayInput] and the library are those the day was built from (#589). A snapshot is needed only
     * for the cut of a day that is built, and for every cut when a leftovers channel's day is (its claims read them).
     * A channel in [unbuilt] (a repaired day whose cut-off is not read, spec 26) gets a day with no build
     * ([ChannelDay.unbuilt]) and claims nothing: the caller passes one only when no leftovers day is built. With
     * [libraries] (the libraries the days read) a day whose every library source is outside them is
     * [HiddenReason.LibraryNotChosen]; without them that reason is never given.
     */
    @Suppress("LongParameterList") // The lineup, its days, both kinds of snapshot and the two hooks.
    fun days(
        lineup: Lineup,
        scheduled: List<Scheduled>,
        snapshots: Map<Long, RuleSnapshot>,
        filteredSnapshots: Map<Long, RuleSnapshot> = emptyMap(),
        beforeChannel: () -> Unit = {},
        reused: Map<ChannelId, ChannelDay> = emptyMap(),
        finished: (ChannelDay) -> Unit = {},
        unbuilt: Set<ChannelId> = emptySet(),
        libraries: Set<ItemId>? = null,
        evaluated: () -> Unit = {},
    ): List<ChannelDay> {
        val build = Build(lineup, markerOf(scheduled), snapshots, filteredSnapshots, evaluated, libraries)
        return build.days(scheduled, beforeChannel, reused, finished, unbuilt)
    }

    /**
     * Where the build homes the titles of [snapshot] on [day]'s frozen curation ([Scheduled.curation], the on-set and
     * flag of that day, never worked out again): the build's own homing, through its own curation channels (their
     * rules for the day, ceiling, hold and recipe number), over another snapshot. Null for a day with no curation. A
     * repair (spec 26) gives a title the selection adds only to its home here (ADR-0023 §3). Reads nothing. The
     * repair itself reads [Admitted.homes] (the same value, from the build that made the days, curated once); this
     * works it out afresh, which the reference repair of the tests keeps as its independent oracle.
     */
    internal fun homesFor(
        lineup: Lineup,
        day: Scheduled,
        snapshot: RuleSnapshot,
    ): Homes? {
        val curation = day.curation ?: return null
        val snapshots = mapOf(day.cutoffMs to snapshot)
        return Build(lineup, day.moveMarkerMs, snapshots, snapshots).curated(day.cut, curation).homes
    }

    /**
     * What each channel of [scheduled] admits from [snapshots] (and [filteredSnapshots], as [days] reads them) of
     * [libraries]: the days the build makes from them, each with its epoch pool before the trim window, so under its
     * rules for the day, its ceiling and its kid or grown-up hold, and for a leftovers channel under the build's own
     * claims. A repair (spec 26) reads it over a selection it does not build from. Reads nothing.
     */
    internal fun admitted(
        lineup: Lineup,
        scheduled: List<Scheduled>,
        snapshots: Map<Long, RuleSnapshot>,
        filteredSnapshots: Map<Long, RuleSnapshot>,
        libraries: Set<ItemId>,
    ): Admitted {
        val build = Build(lineup, markerOf(scheduled), snapshots, filteredSnapshots, libraries = libraries)
        val days = build.days(scheduled)
        val pools = scheduled.associate { it.channel.id to build.epochPoolOf(it) }
        return Admitted(days.associateBy { it.channel.id }, pools) { s ->
            s.curation?.let { build.curated(s.cut, it).homes }
        }
    }

    /**
     * What the rules of each channel of [scheduled] let it air from [snapshots] (and [filteredSnapshots], as [days]
     * reads them), whatever its curation or the leftovers' claims make of it ([Allowed]). A channel is worked out when
     * it is first asked about. Reads nothing.
     */
    internal fun allowed(
        lineup: Lineup,
        scheduled: List<Scheduled>,
        snapshots: Map<Long, RuleSnapshot>,
        filteredSnapshots: Map<Long, RuleSnapshot>,
    ): Allowed {
        val build = Build(lineup, markerOf(scheduled), snapshots, filteredSnapshots)
        return Allowed(scheduled.associate { it.channel.id to lazy { build.rulingOf(it) } })
    }

    /**
     * A repaired day's tail pool (spec 26) for [day]: [base] without what the new selection no longer holds (an item
     * not in [present]), then what the channel takes of [added] (its admitted items of the libraries the change adds,
     * [Admitted.pool]): a curated starter only the titles [homes] gives it a home (its home alone, never a guest spot
     * in the middle of a day), a starter switched on after the basis only titles homed nowhere (no guest spot added in
     * the middle of a day either), and any other channel
     * all of them (a custom channel or an edited starter never loses a title). A title already in one of today's day
     * pools ([today]) is never homed again: a curated starter or a leftovers channel takes its new items only when the
     * title is in its own day pool today ([own]). The leftovers' [added] is already what the build's claims leave
     * them. In canonical-ID order. [relisted] are the items of [added] a rebuild of the rest of today (#1634) takes
     * from the household's list: for those alone a title airing elsewhere today is no bar, only its home (ADR-0025).
     */
    @Suppress("LongParameterList") // The day, its two halves and the facts that decide the second.
    internal fun tailPoolOf(
        day: Scheduled,
        base: List<ScheduleItem>,
        present: Set<CanonicalId>,
        added: List<ScheduleItem>,
        homes: Homes?,
        today: Set<CanonicalId>,
        own: Set<CanonicalId>,
        relisted: Set<CanonicalId> = emptySet(),
    ): List<ScheduleItem> {
        val id = day.channel.id
        val curation = day.curation

        // A title on the air today stays where it is; a new one goes where [homed] puts it.
        fun takes(
            item: ScheduleItem,
            homed: (CanonicalId) -> Boolean,
        ): Boolean = if (item.groupId in today && item.id !in relisted) item.groupId in own else homed(item.groupId)
        val taken =
            when {
                day.isCuratedDay() && curation != null -> {
                    // A title the evidence catch-up released airs on no 100+ channel (#1440): never repaired onto one.
                    val homed = { title: CanonicalId ->
                        homes?.isReleased(title) != true &&
                            (homes?.homeOf(title)?.let { it == id } ?: (id !in curation.on))
                    }
                    added.filter { takes(it, homed) }
                }

                day.channel.source is ChannelSource.Leftovers -> {
                    added.filter { item -> takes(item) { true } }
                }

                else -> {
                    added
                }
            }
        val out = LinkedHashMap<CanonicalId, ScheduleItem>()
        for (item in base) if (item.id in present) out[item.id] = item
        for (item in taken) out.putIfAbsent(item.id, item)
        return out.values.sortedBy { it.id.value }
    }

    /**
     * The day of [s] as a day kept on disk ([PersistedDays]) is made back into: [pool] is the day pool as it was kept
     * (already windowed: the window is never applied twice), [films] is its film-to-collection map, [hidden] its empty
     * reason, [weights] its curated weights and [keeps] the keeps it was windowed with. Everything else of the day
     * comes from [s] and the catalog. [homed] is the day's home set as the file kept it: null from a file of an older
     * format, which did not keep it ([ChannelDay.homed]).
     */
    @Suppress("LongParameterList") // The day's kept facts, one for one.
    fun restore(
        s: Scheduled,
        pool: List<ScheduleItem>,
        films: FilmCollections,
        hidden: HiddenReason?,
        weights: TitleWeights,
        homed: Set<CanonicalId>?,
        keeps: TitleKeeps,
    ): ChannelDay = dayOf(s, pool, films, hidden, keeps, weights, homed, windowed = true)

    // The day of [s] from the pool of its epoch: the day pool is that with the window of [keeps] applied, once.
    @Suppress("LongParameterList") // The day's facts, one for one.
    private fun dayOf(
        s: Scheduled,
        pool: List<ScheduleItem>,
        films: FilmCollections,
        hidden: HiddenReason?,
        keeps: TitleKeeps,
        weights: TitleWeights,
        homed: Set<CanonicalId>?,
        windowed: Boolean = false,
        filler: FillerPlan? = null,
    ): ChannelDay {
        val ceilingRank = RatingLadder.rankOf(ceilings.of(s.channel))
        val name = s.channel.displayName(catalog)
        return ChannelDay.of(
            s.channel,
            name,
            s.settings,
            s.n,
            pool,
            films,
            hidden,
            ceilingRank,
            keeps,
            homed,
            weights,
            laidOut,
            windowed,
            filler,
        )
    }

    /**
     * How many items of the snapshots are eligible for a day of a switched-on channel and yet air nowhere: in no
     * channel's epoch pool (before the trim window), and not held back on purpose (opt-in recipes, hidden channels, and
     * until the basis's boundary what the basis on-set claims: a curated starter switched off today airs again
     * tomorrow).
     * Not counted here: titles a grown-up pool drops ([turnedAwayByBothHolds]), which are counted apart. Zero for
     * everything else while the leftovers channels are on, and normally zero for those too.
     */
    fun airingNowhere(
        lineup: Lineup,
        scheduled: List<Scheduled>,
        snapshots: Map<Long, RuleSnapshot>,
        filteredSnapshots: Map<Long, RuleSnapshot> = emptyMap(),
    ): Int = unaired(lineup, scheduled, snapshots, filteredSnapshots).first

    /**
     * How many of the items [airingNowhere] would count that a grown-up pool drops ([GrownUpHold.dropsFromGrownUp]):
     * made for kids and takeable by a kid channel, or Explicit (#1078, After Hours alone airs it), and aired nowhere.
     * Under `grown-up-hold-4` (ADR-0020, option C) a grown-up pool drops only what a kid channel could take, and the
     * grown-up leftovers keeps everything while no kid leftovers is on, so the kids part is normally zero; it remains
     * as a guard (it is not zero when, say, the grown-up leftovers is off and no kid channel takes the title). A
     * separate count, not part of [airingNowhere].
     */
    fun turnedAwayByBothHolds(
        lineup: Lineup,
        scheduled: List<Scheduled>,
        snapshots: Map<Long, RuleSnapshot>,
        filteredSnapshots: Map<Long, RuleSnapshot> = emptyMap(),
    ): Int = unaired(lineup, scheduled, snapshots, filteredSnapshots).second

    // The items that air nowhere, split: (kept by grown-up pools, dropped by them).
    private fun unaired(
        lineup: Lineup,
        scheduled: List<Scheduled>,
        snapshots: Map<Long, RuleSnapshot>,
        filteredSnapshots: Map<Long, RuleSnapshot>,
    ): Pair<Int, Int> {
        val build = Build(lineup, markerOf(scheduled), snapshots, filteredSnapshots)
        // Trimmed items stay claimed (plan Resolution 24): the count reads the epoch pools, not the windowed day pools.
        build.days(scheduled)
        val aired = scheduled.flatMapTo(HashSet()) { s -> build.epochPoolOf(s).map { it.id } }
        val nowhere = HashSet<CanonicalId>()
        val turnedAway = HashSet<CanonicalId>()
        for ((cut, group) in scheduled.groupBy { it.cut }) {
            val snapshot = build.snapshotOf(cut)
            val items = snapshot.items.map { it.item }
            val eligible =
                group.distinctBy { EpochPool.inputsOf(it.settings) }.flatMapTo(HashSet()) { s ->
                    EpochPool.build(s.settings, items, s.n).map { it.id }
                }
            val curations = group.mapNotNull { it.curation }.distinct()
            val curated = curations.flatMapTo(HashSet()) { build.curated(cut, it).claimed }
            val left = eligible - aired - build.withheld(cut) - build.hiddenLeftovers(cut) - curated
            for (entry in snapshot.items) {
                val id = entry.item.id
                if (id !in left) continue
                val seriesId = entry.item.seriesId
                val series = if (seriesId == null) null else snapshot.series[seriesId]
                if (GrownUpHold.dropsFromGrownUp(entry, series)) turnedAway += id else nowhere += id
            }
        }
        return nowhere.size to turnedAway.size
    }

    // A starter's settings are those of the rules for the day that holds [atMs]. Its rules and previous rules share one
    // timing, so the day is the same under either; the rules for it then decide the rest.
    private fun settingsOf(
        channel: LineupChannel,
        lineup: Lineup,
        moveMarkerMs: Long?,
        atMs: Long,
    ): SchedulerSettings? =
        try {
            when (val source = channel.source) {
                is ChannelSource.Starter -> starterSettings(moveMarkerMs, source, atMs)
                is ChannelSource.Custom -> customSettings(moveMarkerMs, source, atMs)
                is ChannelSource.Leftovers -> leftoversSettings(source, lineup)
                is ChannelSource.Unusable -> null
            }
        } catch (_: IllegalArgumentException) {
            // Settings the scheduler refuses: the channel is not scheduled rather than the whole lineup failing.
            null
        }

    // The broadcast day of [settings] that holds [atMs], for the engine's shared day predicates.
    private fun lineupDayOf(
        settings: SchedulerSettings,
        atMs: Long,
    ): LineupDay {
        val n = Epochs.epochNumber(settings, atMs)
        return LineupDay(Epochs.epochStart(settings, n), Epochs.epochStart(settings, n + 1))
    }

    private fun starterSettings(
        moveMarkerMs: Long?,
        source: ChannelSource.Starter,
        atMs: Long,
    ): SchedulerSettings {
        val current = source.rules.toSchedulerSettings()
        val start = Epochs.epochStart(current, Epochs.epochNumber(current, atMs))
        return checkNotNull(dayRulesAt(moveMarkerMs, source, start)).toSchedulerSettings()
    }

    // A custom channel's own rules, at format 6 for a day after the move marker (ADR-0034). The move changes no timing,
    // so the day is that of the stored rules.
    private fun customSettings(
        moveMarkerMs: Long?,
        source: ChannelSource.Custom,
        atMs: Long,
    ): SchedulerSettings {
        val current = source.rules.toSchedulerSettings()
        val start = Epochs.epochStart(current, Epochs.epochNumber(current, atMs))
        return checkNotNull(dayRulesAt(moveMarkerMs, source, start)).toSchedulerSettings()
    }

    // The catalog's recipe while the key is in it. A retired key keeps the same settings: they depend only on the
    // key, the server and the lineup's offset, so a stand-in recipe with that key gives them.
    private fun leftoversSettings(
        source: ChannelSource.Leftovers,
        lineup: Lineup,
    ): SchedulerSettings {
        val recipe =
            catalog.leftovers.firstOrNull { it.key == source.recipeKey }
                ?: LeftoversRecipe(source.recipeKey, source.recipeKey, "", RETIRED_NUMBER, null)
        return RecipeResolver.leftoversSettings(recipe, lineup.serverId, lineup.utcOffsetMinutes)
    }

    /**
     * One computation over one lineup and its snapshots. Pools are worked out once each.
     *
     * Any new read of the lineup here (a field of a channel or of the lineup, or a new place a number or a name counts)
     * must be added to [inputsOf] AND to [DayInput] (or [ClaimsInput]) too, or two lineups that build different days
     * would share the kept ones, and a stale day taken over from an earlier build would be written to disk under the
     * new lineup's key. `DayInputsDifferentialTest` checks [inputsOf] over every edit; `DayInputReuseTest` checks
     * [DayInput] and drops each of its fields in turn to show a test fails for it.
     */
    private inner class Build(
        private val lineup: Lineup,
        private val moveMarkerMs: Long?,
        private val snapshots: Map<Long, RuleSnapshot>,
        private val filteredSnapshots: Map<Long, RuleSnapshot>,
        private val evaluated: () -> Unit = {},
        libraries: Set<ItemId>? = null,
    ) {
        private val withheldBy = HashMap<Cut, Set<CanonicalId>>()

        // The libraries the days read, as IDs; null when the caller did not say (no day is LibraryNotChosen then).
        private val chosen: Set<CanonicalId>? = libraries?.mapNotNullTo(HashSet()) { CanonicalId.parseOrNull(it.value) }

        // Whether [rules] name libraries and every one is outside [chosen] (HiddenReason.LibraryNotChosen).
        private fun notChosen(rules: ChannelRules): Boolean {
            val chosen = chosen ?: return false
            val named = rules.sources.filterIsInstance<Source.Library>()
            return named.isNotEmpty() && named.none { it.id in chosen }
        }

        // The day of [s] from [pool] (the outer [dayOf]), with the filler its rules ask for laid on first use.
        @Suppress("LongParameterList") // The day's facts, one for one.
        private fun dayOf(
            s: Scheduled,
            pool: List<ScheduleItem>,
            films: FilmCollections,
            hidden: HiddenReason?,
            keeps: TitleKeeps,
            weights: TitleWeights,
            homed: Set<CanonicalId>?,
        ): ChannelDay =
            this@LineupDays.dayOf(
                s,
                s.watched.poolOf(s.channel.id, s.dayStartMs, pool),
                films,
                hidden,
                keeps,
                weights,
                homed,
                filler = fillerPlanOf(s),
            )

        // The filler of [s]'s day: its rules' mode and source as in force that day, null when it airs none. The pool is
        // read from the day's snapshot on first use.
        private fun fillerPlanOf(s: Scheduled): FillerPlan? {
            val rules = s.dayRules()
            val aired = s.filler()
            val number = s.channel.number
            if (rules == null || aired == null || number == null) return null
            val filler = aired.filler
            return FillerPlan(
                filler.mode,
                filler.every,
                rules.seed.value,
                number,
                lazy { FillerPool.of(rules, filler, snapshotOf(s.cut)) },
                aired.content.stationIds,
            )
        }

        // The pool of each scheduled channel's epoch, before the trim window: what a channel claims.
        private val epochPools = HashMap<Scheduled, List<ScheduleItem>>()

        fun epochPoolOf(s: Scheduled): List<ScheduleItem> = epochPools.getValue(s)

        /** The snapshot of [cut]: with the extras taken out for a filtered day. */
        fun snapshotOf(cut: Cut): RuleSnapshot =
            if (cut.extras) filteredSnapshots.getValue(cut.cutoffMs) else snapshots.getValue(cut.cutoffMs)

        // A pool depends on the snapshot (its cut-off, and whether the extras are out of it), the sources, the
        // exclusions, the filters, the ceiling, the policy and the studio fold of the format version
        // (`PoolEvaluator`, "What a pool depends on"), so rules that agree on all of those (a recipe as resolved and as
        // the lineup has it, a hidden channel that is an unedited starter) are evaluated once.
        private val evaluations = HashMap<EvaluationKey, Pool>()

        private fun evaluate(
            rules: ChannelRules,
            cut: Cut,
            policy: PoolPolicy,
        ): Pool {
            // Not the day start: two days of one cut-off with the same rules share a pool.
            val key =
                EvaluationKey(
                    cut.cutoffMs,
                    cut.extras,
                    rules.sources,
                    rules.effectiveExclusions,
                    rules.filters,
                    rules.maxRating,
                    policy,
                    rules.matchesStudiosByFold2,
                )
            evaluations[key]?.let { return it }
            evaluated()
            return PoolEvaluator.evaluate(rules, snapshotOf(cut), policy).also { evaluations[key] = it }
        }

        private val leftovers = claimOrder(lineup)

        // A day kept from an earlier build, as [s]'s channel shows it. Its pool stands for its epoch pool, which the
        // claims below read of a day that is not curated (no window is applied to it); a curated one claims through
        // its curation.
        private fun reuse(
            s: Scheduled,
            day: ChannelDay,
        ): ChannelDay {
            epochPools[s] = day.pool
            return if (day.channel === s.channel) day else day.shownAs(s.channel, s.channel.displayName(catalog))
        }

        private fun builtDay(s: Scheduled): ChannelDay = if (s.starting) startingDay(s) else ruledDay(s)

        // A day with no build claims nothing, so no leftovers day may be built beside it (its claims would miss).
        private fun requireNoLeftoversBeside(
            unbuilt: Set<ChannelId>,
            scheduled: List<Scheduled>,
            reused: Set<ChannelId>,
        ) {
            if (unbuilt.isEmpty()) return
            val built = scheduled.filter { it.channel.id !in unbuilt && it.channel.id !in reused }
            require(built.none { it.channel.source is ChannelSource.Leftovers }) {
                "A leftovers day is built beside a day with no build"
            }
        }

        // A repaired day whose cut-off is not read: no build, and it claims nothing (no leftovers day is built then).
        private fun unbuiltDay(s: Scheduled): ChannelDay {
            // A day that plays passes needs its keeps for its period, which only a build gives ([cutsAndUnbuilt]).
            require(!s.settings.curatedPolicy.playsPasses) { "A day that plays passes is built" }
            epochPools[s] = emptyList()
            return dayOf(s, emptyList(), NO_FILMS, null, TitleKeeps.NONE, NO_WEIGHTS, null).unbuilt()
        }

        fun days(
            scheduled: List<Scheduled>,
            beforeChannel: () -> Unit = {},
            reused: Map<ChannelId, ChannelDay> = emptyMap(),
            finished: (ChannelDay) -> Unit = {},
            unbuilt: Set<ChannelId> = emptySet(),
        ): List<ChannelDay> {
            requireNoLeftoversBeside(unbuilt, scheduled, reused.keys)

            // A day taken over, one with no build (a repaired day whose cut-off is not read), or one built now.
            fun dayFor(
                s: Scheduled,
                build: () -> ChannelDay,
            ): ChannelDay =
                reused[s.channel.id]?.let { reuse(s, it) }
                    ?: if (s.channel.id in unbuilt) unbuiltDay(s) else build().also(finished)
            val ruled = HashMap<Scheduled, ChannelDay>()
            for (s in scheduled.filter { it.channel.source !is ChannelSource.Leftovers }) {
                beforeChannel()
                ruled[s] = dayFor(s) { builtDay(s) }
            }
            // The leftovers claim exactly (F5): the epoch pool of every channel that is on and not curated, and per
            // cut the curated claims of the day's curation ([ClaimChain]). Trimmed items stay claimed (plan Resolution
            // 24): a channel claims its whole epoch pool, and a curated one all its members, not its windowed day pool,
            // so the leftovers never air what the window set aside, whatever the day. The claim chain below does the
            // same. Days restored from disk claim nothing (the leftovers' stored pools already left these items out);
            // only a build from the snapshots, here, makes claims.
            val claimedByOn = HashSet<CanonicalId>()
            for (s in ruled.keys) if (!s.isCuratedDay()) epochPoolOf(s).mapTo(claimedByOn) { it.id }
            val byId = scheduled.associateBy { it.channel.id }
            // The leftovers channels claim in turn, so each one's day is worked out in claim order: the chain of
            // claims is walked once per cut-off, not again from the start for every channel. The days go back in the
            // order of [scheduled].
            val claimOrder = leftovers.withIndex().associate { (index, channel) -> channel.id to index }
            val chains = HashMap<Pair<Cut, DayCuration?>, ClaimChain>()
            val leftoversDays = HashMap<Scheduled, ChannelDay>()
            val inClaimOrder =
                scheduled
                    .filter { it.channel.source is ChannelSource.Leftovers }
                    .sortedBy { claimOrder[it.channel.id] ?: leftovers.size }
            val curatedCuts = curatedCutsOf(ruled.keys)
            for (s in inClaimOrder) {
                beforeChannel()
                leftoversDays[s] =
                    dayFor(s) {
                        if (s.starting) {
                            // Starts at a later boundary: empty today, and no place in the chain (#620).
                            startingDay(s)
                        } else {
                            val claims = claimsFor(s, curatedCuts)
                            val chain =
                                chains.getOrPut(s.cut to claims?.second) { ClaimChain(s.cut, claims, claimedByOn) }
                            leftoversDay(s, chain, claimOrder[s.channel.id] ?: leftovers.size, byId)
                        }
                    }
            }
            return scheduled.map { checkNotNull(ruled[it] ?: leftoversDays[it]) }
        }

        // The curation each cut's curated starters read: a leftovers channel of that cut claims from the same one.
        private fun curatedCutsOf(ruled: Collection<Scheduled>): Map<Cut, DayCuration> {
            val cuts = HashMap<Cut, DayCuration>()
            for (s in ruled) {
                val curation = s.curation
                if (curation != null && s.isCuratedDay()) cuts[s.cut] = curation
            }
            return cuts
        }

        // The cut and curation a leftovers channel claims from: the curated starters' own. Its day is theirs with every
        // shipped timing (a test holds it); should it ever not be, that is reported and it claims from theirs (the one
        // of the same day start, else the earliest), never failing the build.
        private fun claimsFor(
            s: Scheduled,
            curatedCuts: Map<Cut, DayCuration>,
        ): Pair<Cut, DayCuration>? {
            val curation = s.curation
            val same = curatedCuts[s.cut]
            return when {
                curatedCuts.isEmpty() -> {
                    curation?.let { s.cut to it }
                }

                same != null && same == curation -> {
                    s.cut to same
                }

                else -> {
                    claimsMismatch()
                    val cut = curatedCuts.keys.firstOrNull { it.dayStartMs == s.dayStartMs } ?: curatedCuts.keys.min()
                    cut to curatedCuts.getValue(cut)
                }
            }
        }

        /**
         * What the leftovers channels walked so far have claimed from one cut-off's snapshot, and how far that is. It
         * starts from [claimedByOn], what the day's curation ([claims]: its cut and curation) claims (before the
         * basis's boundary the basis on-set's claims, scheduled today or not; from it the scheduled curated channels':
         * A5, F5) and what is withheld.
         */
        private inner class ClaimChain(
            val cut: Cut,
            claims: Pair<Cut, DayCuration>?,
            claimedByOn: Set<CanonicalId>,
        ) {
            val claimed: MutableSet<CanonicalId> =
                HashSet(claimedByOn).apply {
                    if (claims != null) addAll(curated(claims.first, claims.second).claimed)
                    addAll(withheld(cut))
                }
            var next = 0
        }

        // The rules a channel airs on the day that starts at [dayStartMs]: a starter's rules for that day, and for an
        // unedited one, without the household collections when the flag in force that day is off (null: nothing is
        // left, a day with no source). A custom channel's rules are its own. A collection the snapshot lacks counts
        // as household-only (`HouseholdSources.without`), so on a snapshot without a full collection pass a partial
        // drop is silent; such collections resolve to nothing anyway, and a day with no source left says so.
        private fun rulesAt(
            channel: LineupChannel,
            dayStartMs: Long,
            snapshot: RuleSnapshot,
        ): ChannelRules? =
            when (val source = channel.source) {
                is ChannelSource.Starter -> {
                    val rules = checkNotNull(dayRulesAt(moveMarkerMs, source, dayStartMs))
                    if (source.edited || lineup.householdFor(dayStartMs)) {
                        rules
                    } else {
                        HouseholdSources.without(rules, snapshot)
                    }
                }

                is ChannelSource.Custom -> {
                    dayRulesAt(moveMarkerMs, source, dayStartMs)
                }

                is ChannelSource.Leftovers, is ChannelSource.Unusable -> {
                    null
                }
            }

        /** What [s]'s rules of the day, ceiling and hold say of its snapshot; null when no rules are in force. */
        fun rulingOf(s: Scheduled): Allowed.Ruling? {
            val snapshot = snapshotOf(s.cut)
            val pool =
                if (s.channel.source is ChannelSource.Leftovers) {
                    leftoversPool(s.channel, snapshot, emptySet(), s.cut)
                } else {
                    rulesAt(s.channel, s.dayStartMs, snapshot)?.let { rules ->
                        val (ruled, policy) = ceilings.policyRules(rules, s.channel)
                        evaluate(ruled, s.cut, policy)
                    }
                }
            return pool?.let { allowed ->
                val known = snapshot.items.mapTo(HashSet()) { it.item.id }
                Allowed.Ruling(known, allowed.items.mapTo(HashSet()) { it.id })
            }
        }

        private fun ruledDay(s: Scheduled): ChannelDay {
            val snapshot = snapshotOf(s.cut)
            val rules =
                rulesAt(s.channel, s.dayStartMs, snapshot) ?: return householdOffDay(s, snapshot)
            val curation = s.curation
            return if (curation != null && s.isCuratedDay()) {
                curatedDay(s, curation, rules, snapshot)
            } else {
                plainDay(s, rules, snapshot)
            }
        }

        // A day that is not curated: the channel's pool for the epoch, as its rules give it.
        private fun plainDay(
            s: Scheduled,
            rules: ChannelRules,
            snapshot: RuleSnapshot,
        ): ChannelDay {
            val ruled =
                ruledDayOf(ceilings, rules, s.channel, snapshot, s.settings, s.n) { r, policy ->
                    evaluate(r, s.cut, policy)
                }
            epochPools[s] = ruled.day
            val hidden = hiddenReason(ruled.pool, ruled.day, notChosen(rules))
            return dayOf(s, ruled.day, ruled.films, hidden, TitleKeeps.NONE, NO_WEIGHTS, emptySet())
        }

        /**
         * A curated starter's day (spec 23): its pool as the day's [curation] cuts it, the trim window of its keeps
         * (applied once, when the day is made) and its weights; the films map of the curated order (every box set).
         * A starter switched on after the basis's on-set was taken is not in it: until the boundary it airs its pool,
         * uncapped: the titles no basis channel homes as its own, each at weight 2, and the titles a basis channel
         * homes as guests, each at weight 1 ([Curation.lateOn]).
         */
        private fun curatedDay(
            s: Scheduled,
            curation: DayCuration,
            rules: ChannelRules,
            snapshot: RuleSnapshot,
        ): ChannelDay {
            val (ruled, policy) = ceilings.policyRules(rules, s.channel)
            val pool = evaluate(ruled, s.cut, policy)
            val day = curated(s.cut, curation)
            val own = day.pools[s.channel.id]
            val epoch: List<ScheduleItem>
            val keeps: TitleKeeps
            val weights: TitleWeights
            val homed: Set<CanonicalId>
            if (own != null) {
                epoch = EpochPool.build(s.settings, own.items, s.n)
                keeps = own.keeps
                weights = own.weights
                // Of the titles the epoch pool holds, which is every title of the day: the window keeps them all.
                homed = homedHere(epoch, day.homes, s.channel.id)
            } else {
                // The basis is frozen: the channel is its own home for the titles no basis channel homes and a guest
                // on the rest, until the boundary (the curation's guest tests need homes it has not got).
                // A curated day is a starter's, so the channel has a recipe.
                val source = s.channel.source as ChannelSource.Starter
                val recipe = checkNotNull(recipes[source.recipeKey]) { "A curated starter has a recipe" }
                val channel = curationChannelFor(s.channel, recipe, ruled, policy, s.settings, pool.items)
                val late = Curation.lateOn(snapshot, channel, day.homes)
                epoch = EpochPool.build(s.settings, late.items, s.n)
                keeps = TitleKeeps.NONE
                weights = weightsIn(late.weights, epoch)
                homed = homedIn(late.homed, epoch)
            }
            // What the leftovers and the airing-nowhere count read: the epoch pool, before the window (H3).
            epochPools[s] = epoch
            val films = GroupCollections.of(ruled, snapshot, epoch)
            // The window keeps at least one episode of each series, so emptiness (and its reason) is unchanged by it.
            val hidden = hiddenReason(pool, epoch, notChosen(rules))
            return dayOf(s, epoch, films, hidden, keeps, weights, homed)
        }

        // The titles of [items] the curation gave their home to [channel]; a guest spot is not a home.
        private fun homedHere(
            items: List<ScheduleItem>,
            homes: Homes?,
            channel: ChannelId,
        ): Set<CanonicalId> {
            val out = HashSet<CanonicalId>()
            for (item in items) if (homes?.homeOf(item.groupId) == channel) out.add(item.groupId)
            return out
        }

        // A starter switched on for a later boundary: nothing airs before it starts, and it claims nothing.
        private fun startingDay(s: Scheduled): ChannelDay {
            epochPools[s] = emptyList()
            // TODO(design partner): a reason of its own ("Starts at 6 AM") for a channel that starts at the boundary.
            return dayOf(s, emptyList(), NO_FILMS, HiddenReason.EmptyToday, TitleKeeps.NONE, NO_WEIGHTS, emptySet())
        }

        // An unedited starter whose sources are all household collections, on a day the flag is off: nothing to air.
        private fun householdOffDay(
            s: Scheduled,
            snapshot: RuleSnapshot,
        ): ChannelDay {
            epochPools[s] = emptyList()
            // Without a full collection pass the names are not known yet, so the emptiness may be only that.
            val synced = snapshot.collectionsSynced
            val reason = if (synced) HiddenReason.HouseholdCollectionsOff else HiddenReason.CollectionsNotSynced
            return dayOf(s, emptyList(), NO_FILMS, reason, TitleKeeps.NONE, NO_WEIGHTS, emptySet())
        }

        private fun leftoversDay(
            s: Scheduled,
            chain: ClaimChain,
            position: Int,
            byId: Map<ChannelId, Scheduled>,
        ): ChannelDay {
            val snapshot = snapshotOf(chain.cut)
            // The channels before this one claim in turn, each against what the ones before it took.
            while (chain.next < position) {
                val before = leftovers[chain.next++]
                val on = byId[before.id]
                // A channel that starts at a later boundary airs nothing today, so it claims nothing (#620).
                if (on?.starting == true) continue
                val pool = leftoversPool(before, snapshot, chain.claimed, chain.cut)
                val items =
                    if (on != null) {
                        EpochPool.build(on.settings, pool.items, on.n)
                    } else {
                        pool.items
                    }
                items.mapTo(chain.claimed) { it.id }
            }
            val pool = leftoversPool(s.channel, snapshot, chain.claimed, chain.cut)
            val day = EpochPool.build(s.settings, pool.items, s.n)
            epochPools[s] = day
            // A leftovers channel is never curated: no keeps, no weights.
            val hidden = hiddenReason(pool, day, strictCatchAll = isStrictCatchAll(s.channel, chain.cut))
            return dayOf(s, day, NO_FILMS, hidden, TitleKeeps.NONE, NO_WEIGHTS, emptySet())
        }

        // The curated days' cache: one curation per cut and [DayCuration], however many channels read it.
        private val curations = HashMap<Pair<Cut, DayCuration>, DayCurated>()
        private val channelsById = lineup.channels.associateBy { it.id }

        /**
         * The curation of [cut]'s snapshot over [curation]'s on-set: `Curation.curate` once per cut and curation (the
         * basis choice), for every channel that reads it. A member that is not curated that day, or has no rules left
         * (household), takes no part.
         */
        fun curated(
            cut: Cut,
            curation: DayCuration,
        ): DayCurated =
            curations.getOrPut(cut to curation) {
                val snapshot = snapshotOf(cut)
                val on = ArrayList<CurationChannel>(curation.on.size)
                for (id in curation.on) {
                    val channel = channelsById[id] ?: continue
                    curationChannel(channel, cut, snapshot)?.let { on.add(it) }
                }
                if (on.isEmpty()) {
                    DayCurated(emptyMap(), null, emptySet())
                } else {
                    val result = Curation.curate(snapshot, on, leftoversWalk(cut))
                    val claimed = HashSet<CanonicalId>()
                    for (pool in result.pools.values) for (item in pool.claimed) claimed.add(item.id)
                    DayCurated(result.pools, result.homes, claimed)
                }
            }

        // The leftovers channels as the claim walk takes them on [cut]'s day, and what is withheld from all of them:
        // what the curation asks before it releases a title to the catch-alls (#1440), so none is released to air
        // nowhere. A channel that starts on a later day is no step (it claims nothing today); a hidden one is, and does
        // not air.
        private fun leftoversWalk(cut: Cut): LeftoversWalk {
            val day = LineupDay.startingAt(cut.dayStartMs)
            val steps =
                leftovers
                    .filterNot { it.state == ChannelState.On && it.startsAfter(day) }
                    .map { LeftoversStep(policyOf(it, lineup, day), ceilings.of(it), it.state == ChannelState.On) }
            return LeftoversWalk(steps, withheld(cut))
        }

        // The curation's view of [channel] on [cut]'s day: its rules for the day (household applied) under its
        // scheduled ceiling and policy, its pool from the evaluation cache, and its recipe's number for the ties (a
        // renumber moves no home). Null when it is not curated that day or nothing of its rules is left.
        private fun curationChannel(
            channel: LineupChannel,
            cut: Cut,
            snapshot: RuleSnapshot,
        ): CurationChannel? {
            val source = channel.source as? ChannelSource.Starter
            val recipe = source?.let { recipes[it.recipeKey] }
            val curated = recipe != null && isCurated(channel, cut.dayStartMs)
            val rules = if (curated) rulesAt(channel, cut.dayStartMs, snapshot) else null
            return rules?.let { curationChannelOf(channel, checkNotNull(recipe), it, cut) }
        }

        private fun curationChannelOf(
            channel: LineupChannel,
            recipe: Recipe,
            rules: ChannelRules,
            cut: Cut,
        ): CurationChannel? {
            val (ruled, policy) = ceilings.policyRules(rules, channel)
            val settings = settingsOrNull(ruled) ?: return null
            val pool = evaluate(ruled, cut, policy).items
            return curationChannelFor(channel, recipe, ruled, policy, settings, pool)
        }

        // The curation's view of a starter: the one place that decides its kid flag and its number for the ties.
        @Suppress("LongParameterList") // The channel, its recipe, its rules under policy and settings, and its pool.
        private fun curationChannelFor(
            channel: LineupChannel,
            recipe: Recipe,
            ruled: ChannelRules,
            policy: PoolPolicy,
            settings: SchedulerSettings,
            pool: List<ScheduleItem>,
        ): CurationChannel {
            val kid = policy == PoolPolicy.KidsOnly
            return CurationChannel(channel.id, recipe.number, recipe, kid, ruled, settings, pool)
        }

        /** What no leftovers channel may air from the [cut]'s snapshot: opt-in and hidden channels' pools. */
        fun withheld(cut: Cut): Set<CanonicalId> =
            withheldBy.getOrPut(cut) {
                val rules = optInRules(cut) + hiddenRules(cut)
                rules.flatMapTo(HashSet()) { (r, policy) -> evaluate(r, cut, policy).items.map { it.id } }
            }

        /** What the hidden leftovers channels would air from the [cut]'s snapshot: held back on purpose too. */
        fun hiddenLeftovers(cut: Cut): Set<CanonicalId> {
            val snapshot = snapshotOf(cut)
            val claimed = withheld(cut)
            return leftovers.filter { it.state == ChannelState.UserHidden }.flatMapTo(HashSet()) { channel ->
                leftoversPool(channel, snapshot, claimed, cut).items.map { it.id }
            }
        }

        // The pool under the policy of the day of [cut]: a kids leftovers channel that starts later or has left is off
        // (#623). The day is the default 24-hour leftovers grid, as [RecipeResolver.leftoversSettings] makes it.
        private fun leftoversPool(
            channel: LineupChannel,
            snapshot: RuleSnapshot,
            claimed: Set<CanonicalId>,
            cut: Cut,
        ): Pool =
            Leftovers.pool(
                snapshot,
                claimed,
                ceilings.of(channel),
                policyOf(channel, lineup, LineupDay.startingAt(cut.dayStartMs)),
            )

        // Whether the leftovers [channel] is a strict catch-all on [cut]'s day (#1440), as [leftoversPool] reads it.
        private fun isStrictCatchAll(
            channel: LineupChannel,
            cut: Cut,
        ): Boolean =
            CatchAll
                .of(policyOf(channel, lineup, LineupDay.startingAt(cut.dayStartMs)), ceilings.of(channel))
                ?.strict == true

        // Every opt-in recipe of the catalog, as the lineup holds it on the day (its rules for that day: the rules in
        // force, so a catalog swap or a re-resolve waiting for the boundary withholds today what it withheld before,
        // D1). One the lineup holds as an unedited starter is that starter's rules, the recipe as the planner resolved
        // it. Any other (an edited starter, a custom channel from it, or none) also withholds the recipe as resolved
        // against the cut's snapshot (its collection names and library names, as the planner resolves them), from the
        // catalog as it is now. Each is evaluated under its policy: the resolved recipe by its recipe, the lineup's
        // channel by its channel. The ceiling is as today.
        private fun optInRules(cut: Cut): List<PolicyRules> {
            val snapshot = snapshotOf(cut)
            val collections by lazy { collectionNamesOf(snapshot) }
            val names by lazy { LibraryNames(snapshot, collections) }
            return catalog.recipes.filter { it.optIn }.flatMap { recipe ->
                val inLineup = lineup.channels.firstOrNull { it.id == LineupIds.starter(recipe.key) }
                val followsRecipe = (inLineup?.source as? ChannelSource.Starter)?.edited == false
                // The flag in force on the day counts here too: an opt-in channel withholds what it would air.
                val household = lineup.householdFor(cut.dayStartMs)
                val resolvedForDay =
                    if (followsRecipe) {
                        null
                    } else {
                        val offset = lineup.utcOffsetMinutes
                        val resolved = RecipeResolver.resolve(recipe, lineup.serverId, offset, collections, names)
                        if (household) resolved else HouseholdSources.without(resolved, snapshot)
                    }
                listOfNotNull(
                    resolvedForDay?.let { PolicyRules(it, policyOf(recipe)) },
                    inLineup?.let { rulesAt(it, cut.dayStartMs, snapshot) }?.let {
                        PolicyRules(it, basePolicyOf(inLineup))
                    },
                )
            }
        }

        // A hidden channel is evaluated as it would air if shown: under its scheduled ceiling and its own policy.
        private fun hiddenRules(cut: Cut): List<PolicyRules> {
            val snapshot = snapshotOf(cut)
            return lineup.channels.filter { it.state == ChannelState.UserHidden }.mapNotNull { channel ->
                rulesAt(channel, cut.dayStartMs, snapshot)?.let { ceilings.policyRules(it, channel) }
            }
        }
    }

    /**
     * What a pool depends on, besides the snapshot of [cut] (its cut-off, and whether the extras are out of it, so a
     * filtered and an unfiltered day of one cut-off never share a pool): the rules' sources, exclusions, filters and
     * ceiling, and its policy, so channels under different policies with the same rules never share a pool.
     */
    private data class EvaluationKey(
        val cutoffMs: Long,
        val extras: Boolean,
        val sources: List<Source>,
        val exclusions: List<Source>,
        val filters: Filters?,
        val maxRating: String?,
        val policy: PoolPolicy,
        val studioFold2: Boolean,
    )

    /**
     * One day's curation (spec 23): each member's curated pool, where every candidate title is homed (null with no
     * member), and every item the members claim (their whole curated pools: trimmed items stay claimed).
     */
    internal class DayCurated(
        val pools: Map<ChannelId, CuratedPool>,
        val homes: Homes?,
        val claimed: Set<CanonicalId>,
    )

    // The settings of [rules], or null for settings the scheduler refuses.
    private fun settingsOrNull(rules: ChannelRules): SchedulerSettings? =
        try {
            rules.toSchedulerSettings()
        } catch (_: IllegalArgumentException) {
            null
        }

    // Whether this day is a curated starter's (its own curation), not a leftovers channel's.
    private fun Scheduled.isCuratedDay(): Boolean = curation != null && channel.source is ChannelSource.Starter

    // Leftovers channels that claim in turn: ceilinged first, then by number and ID. Shelved ones claim nothing.
    private fun claimOrder(lineup: Lineup): List<LineupChannel> = ChannelCeilings.claimOrder(lineup.channels, catalog)

    private companion object {
        /** A grown-up leftovers number, for the stand-in recipe of a retired leftovers key. */
        const val RETIRED_NUMBER = 199
    }
}

// A policy's name in the days' key; a new policy fails the build here rather than sharing a name.
private fun nameOf(policy: PoolPolicy): String =
    when (policy) {
        PoolPolicy.Open -> "open"
        PoolPolicy.Custom -> "custom"
        PoolPolicy.KidsOnly -> "kidsOnly"
        PoolPolicy.GrownUp -> "grownUp"
        PoolPolicy.ExplicitOnly -> "explicitOnly"
    }

// [source] without the name its rules may carry: a name never reaches a pool.
private fun unnamed(source: ChannelSource): ChannelSource =
    when (source) {
        is ChannelSource.Starter -> source.mapRules { it.copy(name = null) }
        is ChannelSource.Custom -> source.copy(rules = source.rules.copy(name = null))
        is ChannelSource.Leftovers, is ChannelSource.Unusable -> source
    }

/**
 * What each channel of a lineup admits from one library state ([LineupDays.admitted]): its [days] as the build makes
 * them, and each one's epoch pool before the trim window ([pool]).
 */
internal class Admitted(
    val days: Map<ChannelId, ChannelDay>,
    private val pools: Map<ChannelId, List<ScheduleItem>>,
    private val homesOf: (Scheduled) -> Homes?,
) {
    /**
     * Where the build homes the titles on [day]'s frozen curation: the curation the days were made with, over the
     * snapshot [day] reads (a cut is curated once, however many days ask). Null for a day with no curation. Worked out
     * when first asked, so a repair that never asks pays nothing.
     */
    fun homes(day: Scheduled): Homes? = homesOf(day)

    /** What [channel] admits: its epoch pool, empty for a channel that is not scheduled. */
    fun pool(channel: ChannelId): List<ScheduleItem> = pools[channel].orEmpty()

    /**
     * Whether [channel] admits [candidate] today (spec 26): it is in the channel's pool (its rules for the day, its
     * ceiling, the kid and grown-up holds) and airable under its settings ([SchedulerSettings.isAirable]).
     */
    fun admits(
        channel: ChannelId,
        candidate: CanonicalId,
    ): Boolean {
        val day = days[channel] ?: return false
        val item = pool(channel).firstOrNull { it.id == candidate }
        return item != null && day.settings.isAirable(item.runtimeMs, item.kind)
    }
}

/**
 * What each channel's rules let it air today ([LineupDays.allowed]): its sources, filters, ceiling and the kid and
 * grown-up holds, and not where the curation homes a title or what another channel claims ([Admitted] answers that).
 * So a title is refused only when it is not suited to the channel, never because it has a better home.
 */
internal class Allowed(
    private val rulings: Map<ChannelId, Lazy<Ruling?>>,
) {
    /** One channel's answer: every item of the snapshot its day reads ([known]) and those its rules let in. */
    class Ruling(
        val known: Set<CanonicalId>,
        val allowed: Set<CanonicalId>,
    )

    /** Whether [channel]'s rules let [item] in. */
    fun allows(
        channel: ChannelId,
        item: CanonicalId,
    ): Boolean = rulings[channel]?.value?.let { item in it.allowed } == true

    /**
     * Whether [channel]'s rules keep [item] out. False for an item they cannot judge: one that is not in the snapshot,
     * such as the pinned programme of a library that is no longer chosen (ADR-0025).
     */
    fun refuses(
        channel: ChannelId,
        item: CanonicalId,
    ): Boolean = rulings[channel]?.value?.let { item in it.known && item !in it.allowed } == true
}

/**
 * This day's day pool ([ChannelDay.dayPool]) without what the household has hidden since the day was built
 * ([LibraryRepository.visibleItems]): what a fill or a stand-in may pick from. The pool itself stays as built.
 */
internal suspend fun ChannelDay.visiblePool(
    library: LibraryRepository,
    account: LibraryAccount,
): List<ScheduleItem> {
    val pool = dayPool { ids, cutoffMs -> library.scheduleItemsOf(account, ids, cutoffMs) }
    return library.visibleItems(account, pool)
}

/** No title has a weight: a day that is not curated. */
internal val NO_WEIGHTS: TitleWeights = TitleWeights.NONE

// [weights] of the titles [pool] (the windowed day pool) holds only: a title none of whose items is in the day weighs
// nothing in it, and the days file then holds no weight a reader would refuse.
private fun weightsIn(
    weights: TitleWeights,
    pool: List<ScheduleItem>,
): TitleWeights {
    if (weights.isEmpty) return weights
    val titles = HashSet<CanonicalId>(pool.size * 2)
    for (item in pool) titles.add(item.groupId)
    val kept = HashMap<CanonicalId, Int>()
    for ((title, weight) in weights.entries) if (title in titles) kept[title] = weight
    return TitleWeights.of(kept)
}

// [homed] of the titles [pool] (the windowed day pool) holds only, as [weightsIn] does for the weights.
private fun homedIn(
    homed: Set<CanonicalId>,
    pool: List<ScheduleItem>,
): Set<CanonicalId> {
    if (homed.isEmpty()) return homed
    val titles = HashSet<CanonicalId>(pool.size * 2)
    for (item in pool) titles.add(item.groupId)
    return homed.filterTo(HashSet()) { it in titles }
}

private fun LineupChannel.isUneditedStarter(): Boolean {
    val source = source
    return source is ChannelSource.Starter && !source.edited
}

/**
 * Why a day is empty, in [HiddenReason]'s precedence; null when [day] has something. [notChosen] is whether every
 * library the channel names is outside the libraries the day reads.
 */
internal fun hiddenReason(
    pool: Pool,
    day: List<ScheduleItem>,
    notChosen: Boolean = false,
    strictCatchAll: Boolean = false,
): HiddenReason? {
    val counts = pool.counts
    val unresolved = counts.unresolvedSources.isNotEmpty() || counts.unresolvedExclusions.isNotEmpty()
    val matched =
        pool.items.size + counts.excluded + counts.heldOut + counts.madeForKidsOut + counts.filteredOut +
            counts.blockedByCeiling
    return when {
        day.isNotEmpty() -> null
        !counts.collectionsSynced && unresolved -> HiddenReason.CollectionsNotSynced
        notChosen -> HiddenReason.LibraryNotChosen
        matched == 0 -> HiddenReason.NoMatches
        pool.items.isEmpty() -> emptyPoolReason(counts, strictCatchAll)
        else -> HiddenReason.EmptyToday
    }
}

// Why a pool that matched something has nothing airable: the ceiling wins, then the holds, then the filters, then the
// exclusions. `heldOut` is the kid hold's, except for a strict catch-all leftovers channel (#1440), whose pool never
// applies the kid hold: there it counts only the items its evidence test dropped, which is NoTitleSaysWhoItIsFor.
private fun emptyPoolReason(
    counts: PoolCounts,
    strictCatchAll: Boolean,
): HiddenReason =
    when {
        counts.blockedByCeiling > 0 -> HiddenReason.AllBlockedByCeiling
        counts.heldOut > 0 && strictCatchAll -> HiddenReason.NoTitleSaysWhoItIsFor
        counts.heldOut > 0 -> HiddenReason.NothingMadeForKids
        counts.madeForKidsOut > 0 -> HiddenReason.ChildrensRatingsOnly
        counts.filteredOut > 0 -> HiddenReason.AllFilteredOut
        else -> HiddenReason.AllExcluded
    }

/**
 * The names of the collections [snapshot] holds, by ID, as of the snapshot's cut-off: what a themed recipe's collection
 * anchors and a recipe's hints are matched against, so a day build resolves them as the planner does. A collection with
 * no name has none here.
 */
internal fun collectionNamesOf(snapshot: RuleSnapshot): CollectionNames {
    val names = HashMap<CanonicalId, String>()
    for ((id, collection) in snapshot.collections) collection.name?.let { names[id] = it }
    return CollectionNames(names)
}
