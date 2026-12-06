// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The cold first picture spends its time in Media3's MP4 sample-table loop (#1215). The profile recorded on
 * 2026-11-19 names the parser's outer methods and not that loop. The hand-written rules name it, with the startup
 * flag, so a later narrowing of the broad `androidx/media3` rule cannot drop it. The generated profile is not
 * checked here: it is a device recording, and the hand-written file is what keeps the loop when that recording
 * does not.
 */
class BaselineProfileRulesTest {
    @Test
    fun theColdMp4ParseIsInTheStartupProfile() {
        val rules = File("src/main/baseline-prof.txt").readLines()
        val missing =
            REQUIRED.filter { method ->
                rules.none { line -> line.contains(method) && line.substringBefore("L").contains('S') }
            }
        assertTrue(
            "baseline-prof.txt is missing a startup rule for: ${missing.joinToString()}",
            missing.isEmpty(),
        )
    }

    private companion object {
        val REQUIRED =
            listOf(
                "BoxParser;->parseStbl(",
                "BoxParser\$StszSampleSizeBox;->readNextSampleSize()I",
                "BoxParser\$Stz2SampleSizeBox;->readNextSampleSize()I",
                "BoxParser\$ChunkIterator;->moveNext()Z",
                "Mp4Extractor;->calculateAccumulatedSampleSizes(",
            )
    }
}
