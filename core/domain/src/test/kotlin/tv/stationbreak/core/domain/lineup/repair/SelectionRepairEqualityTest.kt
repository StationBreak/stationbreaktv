// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Part of the oracle for #684 (with `ReferenceSelectionRepair`, `RepairWorld` and `RepairMatrix`): DO NOT EDIT in a
// later #684 PR, golden digests included. The mutants that may be updated are in `SelectionRepairMutantsTest`.

/**
 * The oracle for #684 (a faster untick repair, with the same bytes): the repair of a selection change that main
 * records must equal, step for step, what the frozen [ReferenceSelectionRepair] records, over the [RepairMatrix] of
 * libraries, lineups and changes. "Equal" is the recorded `ChannelRepair`s (the whole record and the change's pins)
 * and the SHA-256 of the stored lineup file (with its version field set to 4, #1638), so a repair that differs in one
 * block, one fix or one pinned library fails. Later #684 PRs (the planning dispatcher, one library walk, parallel
 * lanes) leave this test as it is and must keep it green.
 *
 * Three runs: the real `TodayRepairer` against the reference (the one that gates), the production planner driven by
 * the test's own copy of the turn against the reference (proves that copy is faithful, so the mutants mean
 * something), and the reference against its own golden digests (below). The deliberately broken variants are in
 * [SelectionRepairMutantsTest].
 *
 * The matrix reaches an empty selection (`after` with nothing in it, what `S - R = {}` would be) although the
 * product cannot get there: `LibrarySelection` answers `LastLibrary` before any repair. The later PRs read `removed`
 * and `after` by position, and an empty `after` is the edge that breaks such code first.
 *
 * The reference calls live code (`LineupDays`, `KeptWindow`, `layoutTail`, `Fills`, the in-memory fake...). If a
 * change to one of them alters what the reference records, [referenceStillRecordsWhatItDid] fails: the reference's
 * own output is pinned by [GOLDEN], the SHA-256 of the file (version field set to 4) stored after each step of each
 * scenario. A change of the fixtures (`RepairMatrix`, `SyntheticLib`) moves the golden values too; they are then
 * re-made from a run of the reference and reviewed as the oracle changing.
 */
internal class SelectionRepairEqualityTest {
    @Test
    fun theRepairerRecordsWhatTheReferenceRecords() {
        val failures = RepairMatrix.mismatches(null)
        assertTrue(failures.isEmpty(), "the repairer differs from the reference:\n${failures.joinToString("\n")}")
    }

    @Test
    fun theProductionPlannerInTheTestsOwnTurnRecordsWhatTheReferenceRecords() {
        val failures = RepairMatrix.mismatches(Planners.production)
        assertTrue(failures.isEmpty(), "the planner differs from the reference:\n${failures.joinToString("\n")}")
    }

    @Test
    fun theReferenceInTheTestsOwnTurnRecordsWhatItsOwnRunRecords() {
        // The same planner twice gives the same bytes: nothing in the matrix (a clock, an order) varies between runs.
        val failures = RepairMatrix.mismatches(Planners.reference)
        assertTrue(failures.isEmpty(), "the reference differs from itself:\n${failures.joinToString("\n")}")
    }

    @Test
    fun referenceStillRecordsWhatItDid() {
        val actual =
            RepairMatrix.scenarios().associate { it.name to RepairMatrix.referenceOf(it.name).map { s -> s.digest } }
        val drift = actual.filter { (name, digests) -> GOLDEN[name] != digests }.keys
        assertEquals(
            emptySet<String>(),
            drift,
            "the reference no longer records what it did (golden digests moved) for these scenarios; the code it " +
                "calls changed, or the fixtures did. Now:\n" + goldenSource(actual),
        )
        assertEquals(GOLDEN.keys, actual.keys, "every scenario has a golden entry")
    }

    private fun goldenSource(actual: Map<String, List<String>>): String =
        actual.entries.joinToString("\n") { (name, digests) ->
            "        \"$name\" to listOf(${digests.joinToString { "\"$it\"" }}),"
        }

    @Test
    fun theMatrixReachesWhatItClaimsToPin() {
        val all = RepairMatrix.scenarios().flatMap { RepairMatrix.referenceOf(it.name) }
        val repairs = all.flatMap { it.record.selection }
        assertTrue(all.any { it.pins.isNotEmpty() }, "some change pins a programme of a removed library")
        assertTrue(repairs.any { it.tailHidden != null }, "some day has nothing to air after the change")
        assertTrue(repairs.any { it.pinLibrary == null }, "some day has no pin (hidden at the change, or none on air)")
        assertTrue(repairs.any { r -> r.blocks.any { it.programId() != null } }, "some day airs programmes after it")
        val seqs = RepairMatrix.scenarios().map { s -> RepairMatrix.referenceOf(s.name).map { it.record.lastSeq } }
        assertTrue(seqs.any { it.size > 1 && it.distinct().size > 1 }, "some scenario changes twice, on repaired days")
        assertTrue(all.map { it.digest }.toSet().size > all.size / 2, "the stored files differ between scenarios")
        val byCutoff = RepairMatrix.itemIdsByCutoff()
        assertTrue(byCutoff.size > 1, "the days read more than one cut-off (${byCutoff.keys})")
        assertTrue(byCutoff.values.toSet().size > 1, "the snapshots of the cut-offs hold different items")
        assertTrue(RepairMatrix.extrasDropped().all { it > 0 }, "a filtered snapshot differs from its plain one")
    }

    private companion object {
        // The SHA-256 of the lineup file stored after each step of each scenario, as the reference records it, with
        // its version field set to 4 (#1638).
        // grown-up-hold-16 moved the catalog scenarios: the reference builds days through the live ceiling, which now
        // places an episode by its series rating. The hand scenarios did not move.
        // Catalog 33 and rules format 6 (#1278, PR 4) moved the nine catalog scenarios again, and only for three
        // reasons, checked by decoding the stored files of each step under three builds: with the format 6 gate shut
        // at catalog 32 the digests are the ones above to the byte; shut at catalog 33 only `catalogVersion` differs;
        // with the gate open only every starter's `formatVersion` (5 to 6) and the kept blocks of the repaired days of
        // curated starters (a pool over 1.5 epochs plays in passes) differ. A custom channel, a leftovers channel and
        // the hand scenarios (no catalog starters) are as they were.
        // Catalog 34 and rules format 7 (#1303, ADR-0035) moved the same nine catalog scenarios once more: every
        // starter's `formatVersion` (6 to 7) and `catalogVersion` in the stored file, and the repaired days of curated
        // starters (the walk of a pass is the fair one). The hand scenarios (no catalog starters) did not move.
        // Catalog 35 (#1298, Oddly Funny airs episodes up to 45 minutes) moved the same nine catalog scenarios once
        // more: `catalogVersion` (34 to 35) in the stored file and the `satire-desk` starter's runtime ceiling in its
        // rules (35 to 45). The hand scenarios are unchanged.
        // Catalog 36 (#1302, kid-signal titles prefer a 1 to 99 home after the pick) moved the nine catalog scenarios
        // again: `catalogVersion` (35 to 36) in the stored file. The hand scenarios are unchanged.
        // Catalog 37 (#1162, no recipe change) moved them once more: `catalogVersion` (36 to 37) in the stored file.
        // Catalog 38 (#1392, no recipe change) moved them again: `catalogVersion` (37 to 38) in the stored file.
        // Catalog 39 (no recipe change) moved them again: `catalogVersion` (38 to 39) in the stored file.
        // Catalog 40 (#1440, no recipe change) moved them again: `catalogVersion` (39 to 40) in the stored file.
        // Catalog 41 (#1440, no recipe change) moved them again: `catalogVersion` (40 to 41) and the leftovers days.
        // Catalog 42 (#1440, no recipe change) moved the catalog scenarios once more: `catalogVersion` (41 to 42).
        // Catalog 43 (#1438: Homeroom airs 23 teen tags as a short series) moved the catalog
        // scenarios once more: `catalogVersion` (42 to 43) and Homeroom's sources and filters in the file.
        // Catalog 44 (#1439: Sunday Funnies (88) is a new recipe) moved the nine catalog scenarios once more:
        // `catalogVersion` (43 to 44) and the new starter in the stored file. The hand scenarios are unchanged.
        // Catalog 45 (#1462, the home share rule: no recipe change) moved the nine catalog scenarios once more:
        // `catalogVersion` (44 to 45) in the stored file. The hand scenarios are unchanged.
        // Catalog 46 (#1297: Laugh Track airs episodes up to 50 minutes) moved the nine catalog scenarios once more:
        // `catalogVersion` (45 to 46) in the stored file and the `laugh-track` starter's runtime ceiling (35 to 50).
        val GOLDEN: Map<String, List<String>> =
            mapOf(
                "catalog: untick the 250-item library, days laid out" to
                    listOf("d28b83f8b3a3259adfb9c8c5a43fc3c539c1c133a262d1d35421f7aeb388719c"),
                "catalog: untick the 250-item library, days not laid out" to
                    listOf("d28b83f8b3a3259adfb9c8c5a43fc3c539c1c133a262d1d35421f7aeb388719c"),
                "catalog: second untick on repaired days" to
                    listOf(
                        "d28b83f8b3a3259adfb9c8c5a43fc3c539c1c133a262d1d35421f7aeb388719c",
                        "1f0005940df77757800789a3454c7c3091e71fb8bd54fbe89e2263f3375575a9",
                    ),
                "catalog: untick right after an add" to
                    listOf("8b23a6b8da0064ef07b090760812ef768f09cd739f14ac300693425614838bd4"),
                "catalog: untick the one-genre library" to
                    listOf("3699b5189853d693632ad59dc14409a88af1e3d3e7441950b4bb15766c8ccaf8"),
                "catalog: untick the biggest library, whose series another shares" to
                    listOf("e4bb8881839416e9995af61f11ac2618ab9c69ef60451ccd33dc1b5c66cb88bf"),
                "catalog: untick the library that shares a series" to
                    listOf("ed96de3f7a8a6462c5314c927f9444b9ab1913ae71518795d0ba4cfdd3f84201"),
                "catalog: an add that lands with a remove" to
                    listOf("354c6000efd52111c1b343ef714f1e5738146e9f5baca76db1e5dcc3d636b353"),
                "catalog: tiny libraries, untick two at once" to
                    listOf("e93679662b9ddd730f451904353ab52c9e4c8aa2b8d3eb627b12ec27aa44e8a8"),
                "hand: no extras filter, untick the 50-item library" to
                    listOf("72bfdded481f4c2764fc216a1b08f4b618c9f82ea6da34c478f3025b5ce74e0a"),
                "hand: extras filter from the start of time" to
                    listOf("176a89acd8d27c95933744c14d69724e96569b133c1929bbfb068611c256d2cf"),
                "hand: extras cut inside the day, two cut-offs" to
                    listOf("a9dfdf877b1e097a563ce86d65553d80d1e84d8b0ed9141824cf0388602f8d00"),
                "hand: two cut-offs, items change between them" to
                    listOf("3b091996f9eacb83793469f02f58dc885b3ff595cd616be2de991119c4999e2c"),
                "hand: items deleted after the cut-off, then an untick" to
                    listOf("70f5964cee367f33cfbac3fa12e800f62516be3aad002314b02ae0f1609c5770"),
                "hand: items deleted, a second untick on the repaired days" to
                    listOf(
                        "a9dfdf877b1e097a563ce86d65553d80d1e84d8b0ed9141824cf0388602f8d00",
                        "0a99a2217d63e324f46dba101a8477d64ca4837c65736b3d04b5ed7453bb0165",
                    ),
                "hand: untick down to one library" to
                    listOf("36b30a0149cfaaef9e9a1accbc220e82e2b12f0dc645b7ca4247319547a7c7e8"),
                "hand: an empty selection after (S - R = {})" to
                    listOf("47e6e6b46a8c268bff54da9a9bb0c8aef72c7928decbf3283930b095376e5b29"),
                "hand: days not laid out, untick the biggest" to
                    listOf("da4fa632bf9b5bd19f697c5d3386a8daa6ca5e27edea51e0b8f6d87d23391927"),
            )
    }
}
