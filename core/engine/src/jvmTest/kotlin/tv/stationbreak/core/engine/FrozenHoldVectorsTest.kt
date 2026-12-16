// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import java.io.File
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The vector files of the hold versions before `kid-hold-17` are frozen byte for byte (#987, #1124, #1128, #1006): a
 * later version adds a delta file and names the rows it supersedes, it never edits an earlier file.
 */
class FrozenHoldVectorsTest {
    private val dir = File(requireNotNull(System.getProperty("rulesFormat.dir")) { "rulesFormat.dir is not set" })

    @Test
    fun theEarlierVectorFilesAreUnchanged() {
        for ((name, sha256) in FROZEN) {
            val bytes = File(dir, "vectors/$name").readBytes()
            val actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
            assertEquals(sha256, actual, name)
        }
    }

    private companion object {
        val FROZEN =
            mapOf(
                "kid-hold-4.json" to "e583e36ca67e8b65143128d7189fc48468f44419468c038febbc925c685765d0",
                "kid-hold-5.json" to "172530af5c74d1cfea171b7ddedeee4ecccd406eae2e6c00ba33d8bf77148dbb",
                "kid-hold-6.json" to "9a935211861d0286f4439ba95817c49557af0f88904b54d4cf610cbca5705738",
                "kid-hold-7.json" to "02be19de775dd24f59c89504729c4e06444e5d3c44a2073f8002d857f26a0701",
                "kid-hold-8.json" to "ddaf5329c4d8a2b12f225a70545d2293ac11fc2345b7a177897ccb8f3c499ccc",
                "kid-hold-9.json" to "5f405cf8583a4d47b290a78ea9d912b57eed9e7fff1942ba0ea6ad4cb140122b",
                "kid-hold-10.json" to "4b009b1c5cfe071cae9e7f30db4c87e8ba457a6cf7462d62dc5302e20d3b3ae7",
                "kid-hold-11.json" to "f125ec4894666fb9ea2253225916172c5274f0379558234274e9e56921f4623d",
                "kid-hold-12.json" to "ee8eec41c58b830b4a09af6456c7efc049ff497f6d66b108ef83bd18b074f0f1",
                "kid-hold-13.json" to "780ad090ace146f2729fda6fbb374924dc791e7205a1632660d47848a3a666cf",
                "kid-hold-14.json" to "4e6dc1983755d7a745363863686d9944934db0706e804467c3309e375f337617",
                "kid-hold-15.json" to "2b891520e1f210bbd9b28cc14de1ac4a43f97301b67c86f35ac4c70dc36048be",
                "kid-hold-16.json" to "4cbc078c63451559177c76d94437c6840dc75b431f4484ed26c44524184f0080",
                "grown-up-hold-9.json" to "34af6084afa59a62264f0b53cb3f6f26f5a21719484251461cb5563f98154fbd",
            )
    }
}
