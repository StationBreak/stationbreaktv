// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import kotlinx.serialization.json.JsonObject
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed

/**
 * The channel rules of format versions 1 to 9 (docs/rules-format.md). A reader builds this from a file and a writer
 * turns it back into the same file. A file holds only what its [formatVersion] allows: [requiredVersion] is the lowest
 * version that has every feature the rules use, and the version must not be below it. Version 4 has the fields of
 * version 3; it matches studios under studio fold 2 ([matchesStudiosByFold2], ADR-0026). Version 5 has the fields of
 * version 4 and spreads the day's leftover time as station breaks ([SpreadDayEnd]).
 *
 * A field with a default is `null` when the file did not write it, so a rewrite does not invent it. The `effective…`
 * properties give the value to use. Fields this version does not know are in the `extras` of the object that held them.
 * [seed] is a number here and is written back as the same canonical decimal string it was read from.
 */
data class ChannelRules(
    val formatVersion: Int,
    val name: String?,
    val seed: Seed,
    val sources: List<Source>,
    val exclusions: List<Source>?,
    val maxRating: String?,
    val ordering: Ordering?,
    val timing: Timing,
    val filler: Filler?,
    val filters: Filters? = null,
    val extras: JsonObject = NO_EXTRAS,
) {
    init {
        require(formatVersion in 1..RulesLimits.SUPPORTED_FORMAT_VERSION.toInt()) {
            "Only format versions 1 to 9 can be held"
        }
        require(formatVersion >= requiredVersion) { "The file version is below the lowest that has these features" }
        val bumperOnly = filler?.source == null && fillerMode != FillerMode.None
        require(!bumperOnly || formatVersion >= FillerScheduling.FORMAT_VERSION) {
            "A filler mode other than none needs a source before version 8"
        }
        name?.let { RulesVocabulary.requireText(it, RulesLimits.MAX_NAME_CODE_POINTS, "The name") }
        require(sources.size in 1..RulesLimits.MAX_LIST_ENTRIES) { "There are 1 to 256 sources" }
        require(effectiveExclusions.size <= RulesLimits.MAX_LIST_ENTRIES) { "There are at most 256 exclusions" }
        require(maxRating == null || maxRating in RulesVocabulary.RATINGS) { "The rating is not on the ladder" }
        require(effectiveCaps == null || timing.effectiveEpochHours >= RulesVocabulary.CAPS_EPOCH_HOURS) {
            "Caps need a 24-hour epoch"
        }
        RulesVocabulary.requireFreeExtras(extras, RulesVocabulary.topLevel(formatVersion))
        ordering?.let { RulesVocabulary.requireFreeExtras(it.extras, RulesVocabulary.ordering(formatVersion)) }
        filters?.let {
            RulesVocabulary.requireFreeExtras(it.extras, RulesVocabulary.filters(formatVersion))
            RulesVocabulary.requireFreeExtras(it.runtimeExtras, RulesVocabulary.filterRuntime(formatVersion))
        }
    }

    /** True when the rules hold a `studio` source, a `studio` exclusion or a `studios` filter: the studio features. */
    val usesStudios: Boolean
        get() =
            sources.any { it is Source.Studio } ||
                effectiveExclusions.any { it is Source.Studio } ||
                filters?.studios != null

    /**
     * True when studio names match under studio fold 2 (a file that says 4 or more, ADR-0026), false under studio
     * fold 1 (1 to 3).
     */
    val matchesStudiosByFold2: Boolean get() = formatVersion >= StudioFold2Gate.FORMAT_VERSION

    /**
     * True when a studio exclusion also matches an episode whose series is missing from the snapshot (a file that says
     * 9 or more, [StudioExclusionFailsClosed]), false when it uses the episode's own studios only (1 to 8).
     */
    val studioExclusionFailsClosed: Boolean get() = formatVersion >= StudioExclusionFailsClosed.FORMAT_VERSION

    /**
     * True when the time left at the end of a broadcast day is spread through the day as station breaks (a file that
     * says 5 or more, [SpreadDayEnd]), false when it is gathered at the end (1 to 4).
     */
    val spreadsDayEnd: Boolean get() = formatVersion >= SpreadDayEnd.FORMAT_VERSION

    /**
     * The version the app writes these rules at (ADR-0026, Versioning): [requiredVersion], except for rules that
     * [usesStudios]: 4 once the gate has passed, and before it never lower than the version they were read at, so a
     * file that says 4 is not written back as 3. A file that says 5 or more is written at the version it says.
     *
     * Version 5 is a behaviour version (the spread day end), not a feature version. `requiredVersion` never reports
     * it. `writeVersion` keeps a v5 file at 5, and callers must not normalise a v5 file down by any other path.
     *
     * Rules built at SUPPORTED_FORMAT_VERSION (new rules) must use writeVersion(previousVersion), never normalised():
     * this property reads the rules' own [formatVersion] as the previous one, so it would write them at the newest
     * version.
     */
    val writeVersion: Int get() = writeVersion(previousVersion = formatVersion)

    /** Whether these rules use the version 9 feature: a studio exclusion that fails closed ([previousVersion] as for [writeVersion]). */
    private fun failsClosed(previousVersion: Int?): Boolean =
        effectiveExclusions.any { it is Source.Studio } &&
            (previousVersion == null || previousVersion >= StudioExclusionFailsClosed.FORMAT_VERSION)

    private fun schedulesFiller(previousVersion: Int?): Boolean =
        fillerMode != FillerMode.None && (previousVersion == null || previousVersion >= FillerScheduling.FORMAT_VERSION)

    /**
     * [writeVersion] for rules made from a file that said [previousVersion] (null for new rules), with the gate as
     * [gatePassed]. `requiredVersion` is not changed by the gate: a studio file that says 3 stays valid. A file that
     * said 5 or more is written at that version, never lower, whatever the rules hold. That reads [previousVersion],
     * never these rules' own [formatVersion]: new rules are built at the newest version this app reads and must not be
     * written at it for that reason alone.
     *
     * Version 5 is a behaviour version (the spread day end), not a feature version. `requiredVersion` never reports
     * it. `writeVersion` keeps a v5 file at 5, and callers must not normalise a v5 file down by any other path.
     */
    fun writeVersion(
        previousVersion: Int?,
        gatePassed: Boolean = StudioFold2Gate.WRITES_FORMAT_4,
    ): Int =
        when {
            failsClosed(previousVersion) -> {
                StudioExclusionFailsClosed.FORMAT_VERSION
            }

            schedulesFiller(previousVersion) -> {
                FillerScheduling.FORMAT_VERSION
            }

            previousVersion != null && previousVersion >= SpreadDayEnd.FORMAT_VERSION -> {
                previousVersion
            }

            !usesStudios -> {
                requiredVersion
            }

            gatePassed -> {
                StudioFold2Gate.FORMAT_VERSION
            }

            else -> {
                maxOf(requiredVersion, previousVersion ?: requiredVersion)
            }
        }

    /**
     * The version new rules are written at (ADR-0027, ADR-0022's addendum): a channel made in the app (from scratch or
     * copied from another channel's rules, said at [previousVersion]) and a resolved starter. It is [writeVersion]
     * with one floor: [FairWalk.FORMAT_VERSION] (7, ADR-0035) once the writer gate [format7Gate] has passed, else
     * [CuratedAcrossDays.FORMAT_VERSION] (6, ADR-0034) once [format6Gate] has, else [SpreadDayEnd.FORMAT_VERSION] (5,
     * ADR-0027). So new rules are written at the floor in every ordering mode.
     * This and [writeVersion] are the one version policy: an edit of stored rules uses [writeVersion] alone.
     *
     * [format6Gate] cannot take effect while [FairWalk.WRITES_FORMAT_7] is true; it is a test seam (the floor below 7).
     *
     * [gatePassed] (the format 4 gate) is passed through to [writeVersion] but cannot change the result: everything
     * the gate decides is below the floor. The gate only ever matters for an edit.
     */
    fun newRulesWriteVersion(
        previousVersion: Int?,
        gatePassed: Boolean = StudioFold2Gate.WRITES_FORMAT_4,
        format6Gate: Boolean = CuratedAcrossDays.WRITES_FORMAT_6,
        format7Gate: Boolean = FairWalk.WRITES_FORMAT_7,
    ): Int {
        val floor =
            when {
                format7Gate -> FairWalk.FORMAT_VERSION
                format6Gate -> CuratedAcrossDays.FORMAT_VERSION
                else -> SpreadDayEnd.FORMAT_VERSION
            }
        return maxOf(floor, writeVersion(previousVersion, gatePassed))
    }

    /**
     * These rules at format 7 (ADR-0035, the one-time move; at 6 in ADR-0034) when they pass the move test
     * ([FormatSevenMove.passes]), else as they are; nothing else changes. Worked out once per instance (the test writes
     * and reads the rules again), so a hot path that asks every day pays for it once. Idempotent: rules that say 7 are
     * returned as they are.
     */
    val atFormat7: ChannelRules by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (FormatSevenMove.passes(this)) copy(formatVersion = FairWalk.FORMAT_VERSION) else this
    }

    /**
     * These rules at format 6 when they pass the move test at 6, else as they are: the move of ADR-0034 that the build
     * before format 7 made. Only the legacy marker of that build uses it (ADR-0035), so a channel it had read as 6 on
     * the day of the update is still read as 6 until the marker of 7.
     */
    val atFormat6: ChannelRules by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (FormatSevenMove.passes(this, CuratedAcrossDays.FORMAT_VERSION)) {
            copy(formatVersion = CuratedAcrossDays.FORMAT_VERSION)
        } else {
            this
        }
    }

    /** The ordering mode to use: `shuffle` when the file has no `ordering`. */
    val orderingMode: OrderingMode get() = ordering?.mode ?: OrderingMode.Shuffle

    /** The filler mode to use: `none` when the file has no `filler`. */
    val fillerMode: FillerMode get() = filler?.mode ?: FillerMode.None

    /** The exclusions to use: none when the file has no `exclusions`. */
    val effectiveExclusions: List<Source> get() = exclusions.orEmpty()

    /**
     * The caps in force, or null when none are. `rotation` always has caps (the defaults when the file gives none), a
     * `shuffle` has them only when the file gives `caps`, and the other modes ignore them.
     */
    val effectiveCaps: OrderingCaps?
        get() =
            when (orderingMode) {
                OrderingMode.Rotation -> ordering?.caps ?: OrderingCaps(null, null)
                OrderingMode.Shuffle -> ordering?.caps
                else -> null
            }

    /**
     * The lowest format version that has every feature these rules use: 3 for a version 3 feature (a studio source or
     * exclusion, a `tags`, `studios` or `notGenres` filter, a per-kind runtime, the `curated` order or one of its
     * tunables), 2 for a version 2 feature, else 1.
     *
     * Version 5 is a behaviour version (the spread day end), not a feature version. `requiredVersion` never reports
     * it. `writeVersion` keeps a v5 file at 5, and callers must not normalise a v5 file down by any other path.
     */
    val requiredVersion: Int
        get() {
            val usesV3 =
                sources.any { it is Source.Studio } ||
                    effectiveExclusions.any { it is Source.Studio } ||
                    filters?.usesVersion3 == true ||
                    orderingMode == OrderingMode.Curated ||
                    ordering?.repeatGapMinutes != null ||
                    ordering?.pairUpToMinutes != null
            val usesV2 =
                sources.any { it is Source.Item } ||
                    effectiveExclusions.any { it is Source.Item } ||
                    filters != null ||
                    orderingMode == OrderingMode.Rotation ||
                    orderingMode == OrderingMode.InOrder ||
                    ordering?.caps != null
            return if (usesV3) {
                3
            } else if (usesV2) {
                2
            } else {
                1
            }
        }

    /**
     * These rules at [version], with any extra whose key [version] knows dropped (top level, `ordering`, `filters` and
     * `filters.runtime`), so a file that kept `filters`, `caps` or `tags` as unknown fields can move up and get real
     * ones. That drops data: call it
     * only on an explicit upgrade, never to normalise a file on the way through.
     */
    fun withVersion(version: Int): ChannelRules =
        copy(
            formatVersion = version,
            ordering =
                ordering?.copy(
                    extras = JsonObject(ordering.extras.filterKeys { it !in RulesVocabulary.ordering(version) }),
                ),
            filters =
                filters?.copy(
                    extras = JsonObject(filters.extras.filterKeys { it !in RulesVocabulary.filters(version) }),
                    runtimeExtras =
                        JsonObject(filters.runtimeExtras.filterKeys { it !in RulesVocabulary.filterRuntime(version) }),
                ),
            extras = JsonObject(extras.filterKeys { it !in RulesVocabulary.topLevel(version) }),
        )
}

/**
 * These rules at their [ChannelRules.writeVersion]: what a writer that edits rules should write. That is the lowest
 * version that has their features, except that rules with a studio feature are never written below the version they
 * said, and are written at 4 once the gate ([gatePassed]) has passed, and rules that say 5 or more stay at it.
 *
 * Version 5 is a behaviour version (the spread day end), not a feature version. `requiredVersion` never reports it.
 * `writeVersion` keeps a v5 file at 5, and callers must not normalise a v5 file down by any other path.
 *
 * Rules built at SUPPORTED_FORMAT_VERSION (new rules) must use writeVersion(previousVersion), never normalised(): it
 * reads the rules' own [ChannelRules.formatVersion] as the previous one, so it would write them at the newest version.
 */
fun ChannelRules.normalised(gatePassed: Boolean = StudioFold2Gate.WRITES_FORMAT_4): ChannelRules =
    withVersion(writeVersion(formatVersion, gatePassed))

/**
 * These rules as the app keeps them after reading, importing or restoring them (ADR-0026, Versioning, the upgrade):
 * once the gate ([gatePassed]) has passed, rules that say 3 and hold a studio feature say 4, and nothing else changes;
 * otherwise they are returned as they are. Rules that say 1 or 2 are never upgraded, and rules at 4 are left alone.
 */
fun ChannelRules.upgradedToStudioFold2(gatePassed: Boolean = StudioFold2Gate.WRITES_FORMAT_4): ChannelRules =
    if (gatePassed && formatVersion == RulesVocabulary.VERSION_3 && usesStudios) {
        copy(formatVersion = StudioFold2Gate.FORMAT_VERSION)
    } else {
        this
    }

/**
 * The `ordering` object. [caps] is a version 2 field, and [repeatGapMinutes] and [pairUpToMinutes] are version 3
 * fields; in an older file those names are among the [extras]. The extras are checked against the file's version by
 * [ChannelRules], which knows it; here only the names every version knows and the names this object holds. The two
 * tunables are read by `curated` and ignored, but checked, with any other mode.
 */
data class Ordering(
    val mode: OrderingMode,
    val caps: OrderingCaps? = null,
    val repeatGapMinutes: Int? = null,
    val pairUpToMinutes: Int? = null,
    val extras: JsonObject = NO_EXTRAS,
) {
    init {
        RulesVocabulary.requireFreeExtras(extras, RulesVocabulary.ORDERING_V1)
        require(caps == null || "caps" !in extras) { "An unknown field cannot reuse the known field name 'caps'" }
        require(mode != OrderingMode.Curated || caps == null) { "The curated order has no caps" }
        require(repeatGapMinutes == null || repeatGapMinutes in 0..RulesVocabulary.MAX_REPEAT_GAP_MINUTES) {
            "The repeat gap is 0 to 1440 minutes"
        }
        val pairs = RulesVocabulary.MIN_PAIR_UP_MINUTES..RulesVocabulary.MAX_PAIR_UP_MINUTES
        require(pairUpToMinutes == null || pairUpToMinutes in pairs) { "The pair-up length is 1 to 1440 minutes" }
        require(repeatGapMinutes == null || "repeatGapMinutes" !in extras) {
            "An unknown field cannot reuse the known field name 'repeatGapMinutes'"
        }
        require(pairUpToMinutes == null || "pairUpToMinutes" !in extras) {
            "An unknown field cannot reuse the known field name 'pairUpToMinutes'"
        }
    }

    /** The shortest time before a title or franchise may air again under `curated`: 180 when the file does not say. */
    val effectiveRepeatGapMinutes: Int get() = repeatGapMinutes ?: RulesVocabulary.DEFAULT_REPEAT_GAP_MINUTES

    /** The longest episode that is paired with the next under `curated`: 35 when the file does not say. */
    val effectivePairUpToMinutes: Int get() = pairUpToMinutes ?: RulesVocabulary.DEFAULT_PAIR_UP_MINUTES
}

/** The `ordering.caps` object of version 2. A part the file leaves out is `null` here. */
data class OrderingCaps(
    val series: Int?,
    val film: Int?,
    val extras: JsonObject = NO_EXTRAS,
) {
    init {
        val range = RANGE
        require(series == null || series in range) { "A series cap is 1 to 10" }
        require(film == null || film in range) { "A film cap is 1 to 10" }
        RulesVocabulary.requireFreeExtras(extras, RulesVocabulary.CAPS)
    }

    /** The most episodes of one show in a row: 3 when the file does not say. */
    val effectiveSeries: Int get() = series ?: DEFAULT_SERIES

    /** The most films of one collection in a row: 1 when the file does not say. */
    val effectiveFilm: Int get() = film ?: DEFAULT_FILM

    companion object {
        const val DEFAULT_SERIES = 3
        const val DEFAULT_FILM = 1
        val RANGE = RulesVocabulary.MIN_CAP..RulesVocabulary.MAX_CAP
    }
}

/** The `timing` object. */
data class Timing(
    val blockLength: Int?,
    val alignToGrid: Boolean?,
    val epochHours: Int?,
    val graceHours: Int?,
    val gridMinutes: Int?,
    val minRuntimeSeconds: Int?,
    val broadcastDay: BroadcastDay,
    val extras: JsonObject = NO_EXTRAS,
) {
    init {
        val blocks = 1..RulesVocabulary.MAX_BLOCK_LENGTH
        require(blockLength == null || blockLength in blocks) { "A block is 1 to 100 items" }
        require(epochHours == null || epochHours in RulesVocabulary.EPOCH_HOURS) { "An epoch length must divide 24" }
        require(graceHours == null || graceHours in 0..RulesVocabulary.MAX_GRACE_HOURS) { "Grace is 0 to 48 hours" }
        require(minRuntimeSeconds == null || minRuntimeSeconds in 1..RulesVocabulary.MAX_MIN_RUNTIME_SECONDS) {
            "The minimum runtime is 1 to 3600 seconds"
        }
        require(gridMinutes == null || gridMinutes in RulesVocabulary.GRID_MINUTES) {
            "The grid is 15, 30 or 60 minutes"
        }
        require(effectiveGridMinutes != RulesVocabulary.HOURLY_GRID || broadcastDay.effectiveStart.endsWith(":00")) {
            "With an hourly grid the day starts on the hour"
        }
        RulesVocabulary.requireFreeExtras(extras, RulesVocabulary.TIMING)
    }

    val effectiveBlockLength: Int get() = blockLength ?: DEFAULT_BLOCK_LENGTH
    val effectiveAlignToGrid: Boolean get() = alignToGrid ?: DEFAULT_ALIGN_TO_GRID
    val effectiveEpochHours: Int get() = epochHours ?: DEFAULT_EPOCH_HOURS

    /** The grace window G in hours: how long before an epoch starts a new item must have been added to air in it. */
    val effectiveGraceHours: Int get() = graceHours ?: DEFAULT_GRACE_HOURS

    /** The shortest runtime, in seconds, that counts as a program; the pool leaves out anything shorter. */
    val effectiveMinRuntimeSeconds: Int get() = minRuntimeSeconds ?: DEFAULT_MIN_RUNTIME_SECONDS

    /** The grid spacing in minutes: 30 when the file does not say. */
    val effectiveGridMinutes: Int get() = gridMinutes ?: DEFAULT_GRID_MINUTES

    companion object {
        /** The default of `timing.minRuntimeSeconds`. */
        const val DEFAULT_MIN_RUNTIME_SECONDS = 60

        private const val DEFAULT_BLOCK_LENGTH = 1
        private const val DEFAULT_ALIGN_TO_GRID = true
        private const val DEFAULT_EPOCH_HOURS = 24
        private const val DEFAULT_GRACE_HOURS = 6
        private const val DEFAULT_GRID_MINUTES = 30
    }
}

/** The `timing.broadcastDay` object. [utcOffsetMinutes] has no default. */
data class BroadcastDay(
    val utcOffsetMinutes: Int,
    val start: String?,
    val extras: JsonObject = NO_EXTRAS,
) {
    init {
        val range = RulesVocabulary.MIN_OFFSET..RulesVocabulary.MAX_OFFSET
        require(utcOffsetMinutes in range) { "The offset is out of range" }
        require(utcOffsetMinutes % RulesVocabulary.OFFSET_STEP == 0) { "The offset is a multiple of 15 minutes" }
        require(start == null || RulesVocabulary.START_TIME.matches(start)) { "The start is HH:MM on a half hour" }
        RulesVocabulary.requireFreeExtras(extras, RulesVocabulary.BROADCAST_DAY)
    }

    val effectiveStart: String get() = start ?: "06:00"
}

/** The filler modes of version 1, with the file's exact names. Only [None] is scheduled below version 8. */
enum class FillerMode(
    val wireName: String,
) {
    None("none"),
    PadToGrid("padToGrid"),
    BetweenEveryN("betweenEveryN"),
}

/**
 * The `filler` object. [source] is a library, collection or tag source; from version 8 it may be left out, and the
 * channel's own station-ID bumper fills (the rules check that, not this).
 */
data class Filler(
    val mode: FillerMode,
    val every: Int?,
    val source: Source?,
    val extras: JsonObject = NO_EXTRAS,
) {
    init {
        require(every == null || every in 1..RulesVocabulary.MAX_EVERY) { "Every is 1 to 1000" }
        require(mode != FillerMode.BetweenEveryN || every != null) { "betweenEveryN needs every" }
        require(source == null || source is Source.Library || source is Source.Collection || source is Source.Tag) {
            "Filler comes from a library, a collection or a tag"
        }
        RulesVocabulary.requireFreeExtras(extras, RulesVocabulary.FILLER)
    }
}
