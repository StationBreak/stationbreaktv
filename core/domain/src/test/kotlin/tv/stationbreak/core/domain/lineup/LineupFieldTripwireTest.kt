// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.lineup.repair.ChannelRepair
import tv.stationbreak.core.domain.lineup.repair.KeptBlock
import tv.stationbreak.core.domain.lineup.repair.KeptContent
import tv.stationbreak.core.domain.lineup.repair.LostFix
import tv.stationbreak.core.domain.lineup.repair.TodayRepairs
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.CurationBasis
import tv.stationbreak.core.engine.lineup.LeftoversRecipe
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.Recipe
import tv.stationbreak.core.engine.lineup.Theme
import tv.stationbreak.core.rules.ChannelRules
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * #589: a day taken over from an earlier build is right only while every field a day reads is in its `DayInput`. This
 * pins the fields of the types a day reads. A new property fails it until someone either adds a change for it to
 * `changesOf` in `DayInputReuseTest` (and `DayInputsDifferentialTest` where relevant) and the day input, or says
 * here that no day reads it.
 */
class LineupFieldTripwireTest {
    private fun fieldsOf(type: Class<*>): Set<String> =
        type.declaredFields
            .filter { !Modifier.isStatic(it.modifiers) && '$' !in it.name }
            .map { it.name }
            .toSet()

    private fun pinned(
        type: Class<*>,
        expected: Set<String>,
    ) {
        assertEquals(
            expected,
            fieldsOf(type),
            "${type.simpleName} changed. If a day reads the new field, add a change of it to `changesOf` in " +
                "DayInputReuseTest (and DayInputsDifferentialTest where relevant) and to LineupDays.inputsOf and " +
                "DayInput; if no day reads it, say so by adding it to the list here.",
        )
    }

    @Test
    fun lineup() =
        pinned(
            Lineup::class.java,
            // Read by a day: serverId, utcOffsetMinutes, channels, useMyCollections, curationBasis.
            // No day reads: userId, catalogVersion (inputsOf has the catalog's own), finalised, viewerChoicesKnown,
            // movedNotices (a note for the viewer; the numbers it tells of are in `channels`).
            setOf(
                "serverId",
                "userId",
                "catalogVersion",
                "utcOffsetMinutes",
                "finalised",
                "channels",
                "useMyCollections",
                "curationBasis",
                "viewerChoicesKnown",
                "movedNotices",
            ),
        )

    // `curationOf` reads all three directly: the basis's boundary, its on-set and the flag then in force.
    @Test
    fun curationBasis() = pinned(CurationBasis::class.java, setOf("fromMs", "on", "household"))

    @Test
    fun lineupChannel() =
        pinned(
            LineupChannel::class.java,
            // Read by a day: id, state, source, onSinceMs, leavesAtMs, and the number (the Kids band, the claim
            // order) through defaultNumber and numberOverride. No day reads: nameOverride, viewerChoice, shelfReason.
            setOf(
                "id",
                "defaultNumber",
                "numberOverride",
                "nameOverride",
                "state",
                "source",
                "onSinceMs",
                "viewerChoice",
                "leavesAtMs",
                "shelfReason",
            ),
        )

    @Test
    fun starter() =
        pinned(
            ChannelSource.Starter::class.java,
            // All read: the recipe (curation), edited, the rules, and the previous rules and their boundary.
            setOf("recipeKey", "edited", "rules", "previousRules", "rulesFromMs"),
        )

    // A new kind of channel source needs its place in `LineupDays` (key, rules, claims) and in the codecs.
    @Test
    fun channelSources() =
        assertEquals(
            setOf("Starter", "Custom", "Leftovers", "Unusable"),
            ChannelSource::class.java.permittedSubclasses
                .map { it.simpleName }
                .toSet(),
        )

    @Test
    fun custom() = pinned(ChannelSource.Custom::class.java, setOf("rules"))

    @Test
    fun leftovers() = pinned(ChannelSource.Leftovers::class.java, setOf("recipeKey", "maxRating"))

    @Test
    fun unusable() = pinned(ChannelSource.Unusable::class.java, setOf("rawJson"))

    @Test
    fun recipe() =
        pinned(
            Recipe::class.java,
            // Read by a day: band, number, optIn, sources, exclusions, maxRating, ordering, collectionHints, filters,
            // theme (the curation, the opt-in withholding, the leftovers' ceilings). No day reads: name, personality
            // (text), and the key beyond which recipe a starter is. qualifyingBar (catalog 5) is read only by the
            // planner's selection (`ChannelStats.qualifies`), never by a day's curation, so no day input changes.
            // season (catalog 12) is read only by the planner, which leaves a seasonal recipe's pool empty out of its
            // season; a day builds from the stored rules, never the recipe's season, so no day input changes.
            setOf(
                "key",
                "name",
                "personality",
                "band",
                "number",
                "optIn",
                "sources",
                "exclusions",
                "maxRating",
                "ordering",
                "collectionHints",
                "filters",
                "theme",
                "qualifyingBar",
                "season",
            ),
        )

    // Only the key is read by a day (it seeds the shuffle, `RecipeResolver.leftoversSettings`). No day reads the rest:
    // the planner uses the number and the ceiling, and the name and personality are text.
    @Test
    fun leftoversRecipe() {
        val fields = setOf("key", "name", "personality", "number", "maxRating")
        pinned(LeftoversRecipe::class.java, fields)
    }

    // Read by a day through the curation of the recipe that holds it (the recipe's `theme`), so each field moves a day.
    @Test
    fun theme() =
        pinned(
            Theme::class.java,
            setOf("anchors", "themeStudios", "format", "animeOnly", "adultSignalOnGenreEntry", "keepOutTitles"),
        )

    @Test
    fun channelRules() =
        pinned(
            ChannelRules::class.java,
            // The name is no day's input (inputsOf and the claims leave it out); the rest is.
            setOf(
                "formatVersion",
                "name",
                "seed",
                "sources",
                "exclusions",
                "maxRating",
                "ordering",
                "timing",
                "filler",
                "filters",
                "extras",
            ),
        )

    // The repair record (spec 26) is stored, so a new field is a new file version (and a change to RepairsCodec).
    // No day reads these fields directly: a repaired day reads them through TodayRepairs.digestFor, which writes each
    // one into the digest (the canonical text in TodayRepairs.kt), so a new field must be added there too.
    @Test
    fun todayRepairs() = pinned(TodayRepairs::class.java, setOf("selection", "fixes", "lostCheck", "lastSeq"))

    @Test
    fun channelRepair() =
        pinned(
            ChannelRepair::class.java,
            setOf(
                "channel",
                "n",
                "dayEndMs",
                "atMs",
                "seq",
                "libraries",
                "keptFromMs",
                "pinEndMs",
                "pinLibrary",
                "blocks",
                "tailHidden",
            ),
        )

    @Test
    fun lostFix() =
        pinned(
            LostFix::class.java,
            // No day reads `household` (#1628): it only orders what a full record drops.
            setOf("channel", "n", "dayEndMs", "blockStartMs", "blockEndMs", "gone", "pieces", "seq", "household"),
        )

    @Test
    fun keptBlock() = pinned(KeptBlock::class.java, setOf("startMs", "endMs", "content"))

    // A new kind of kept content needs a new block index in RepairsCodec and a new marker in the digest. The kinds are
    // pinned here; LineupCodecV4Test round-trips everyKeptContent() and checks it covers every kind, so a new kind
    // fails both until it is handled. The station break (-2, "~") was added inside lineup file version 4 by an explicit
    // exception (ADR-0025, amendment 2026-11-13); superseded by ADR-0025's amendment 2026-12-24 (file version 9).
    @Test
    fun keptContent() {
        pinned(KeptContent.Program::class.java, setOf("itemId", "mediaStartMs"))
        assertEquals(
            setOf("Program", "Slate", "Break"),
            KeptContent::class.java.permittedSubclasses
                .map { it.simpleName }
                .toSet(),
        )
    }
}
