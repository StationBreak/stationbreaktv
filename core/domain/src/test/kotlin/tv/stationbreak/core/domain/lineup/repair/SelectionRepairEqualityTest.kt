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
        // #1658: the kept window starts at the real start of the programme on air when it began before the half
        // hour. Every scenario repairs a day with such a programme, so all of them moved.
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
                    listOf("b4387fe94283df3ea79cff0a6e165c1829fff136050cce0ad31111b9d8931c98"),
                "catalog: untick the 250-item library, days not laid out" to
                    listOf("b4387fe94283df3ea79cff0a6e165c1829fff136050cce0ad31111b9d8931c98"),
                "catalog: second untick on repaired days" to
                    listOf(
                        "b4387fe94283df3ea79cff0a6e165c1829fff136050cce0ad31111b9d8931c98",
                        "87104dd4c2be2eb0d0c076a1cc31f655569449b5e2e50e5ce74a9dc1e82ea546",
                    ),
                "catalog: untick right after an add" to
                    listOf("51a02cc7ee8059307d16ca04a2e3762e9aeac24bc9fd387f078d5dacce95001f"),
                "catalog: untick the one-genre library" to
                    listOf("0d4cc133589794e3b5a120673d016336b848c01e765bb3cf7412caa3c8539edd"),
                "catalog: untick the biggest library, whose series another shares" to
                    listOf("9bd5da04573b73768502ea4659383ab7b8becce1eed7eb1897820401fcf52249"),
                "catalog: untick the library that shares a series" to
                    listOf("22fbe1fe32fd2d89fdfaa1219726cebedd3141e098c7ba26abb284fa0065a775"),
                "catalog: an add that lands with a remove" to
                    listOf("1126c493cb9cb8557b46a607117b841fe545db53a5610beb5a5f8e3b9a132915"),
                "catalog: tiny libraries, untick two at once" to
                    listOf("90a47c31532f38a724d5947672771707a31df005f8053501aa8757644eade8e0"),
                "hand: no extras filter, untick the 50-item library" to
                    listOf("06f45b241cf1159bc06543e1ea1562f2eb609762c8418d89b4cd5de5822af96f"),
                "hand: extras filter from the start of time" to
                    listOf("c156dc2f9dbc6b4ce8c249aa97e8e059ca953b2757bb56650433765413afa425"),
                "hand: extras cut inside the day, two cut-offs" to
                    listOf("8ef78a8c56659c70fdf97c1d591d9c919e954ee3448151074ed10e5f88f57f72"),
                "hand: two cut-offs, items change between them" to
                    listOf("fc2ab688c37a0aaed1b2daeafbd2f67a4a24866102743cc6d4bafd82f5e354d5"),
                "hand: items deleted after the cut-off, then an untick" to
                    listOf("8f35f00de86d907e53f8fdd2512679d507b433b016567116954c1554f203ec23"),
                "hand: items deleted, a second untick on the repaired days" to
                    listOf(
                        "8ef78a8c56659c70fdf97c1d591d9c919e954ee3448151074ed10e5f88f57f72",
                        "3f968c04297bb24fbd8245e40a36e58ce8be5517dc5aad398b91ba0aea0e21db",
                    ),
                "hand: untick down to one library" to
                    listOf("17458ab1e1ca092dce113566522890a2881b935228dfeee35c3691242e5b1ac4"),
                "hand: an empty selection after (S - R = {})" to
                    listOf("c04183f5a5a5267ac2d88c33e49a719d56259393d01f61d14c70399ef545beb6"),
                "hand: days not laid out, untick the biggest" to
                    listOf("42e7befbef47ffeaa1f9d00ca6f541db81eae8624d3f92b6546bf86bb2ed2a4d"),
            )
    }
}
