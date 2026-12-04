// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler.vectors

/**
 * The Kotlin copy of `docs/rules-format/vectors/lineup-v6.json`. `VectorFilesInSyncTest` (jvmTest) fails if it
 * differs from the published file. A test in commonTest cannot read files, because linuxX64Test cannot.
 */
@Suppress("LargeClass") // Data only: one vector file.
internal object LineupV6VectorFile {
    val text: String =
        """
        {
          "description": "Version 6 whole days: curated passes (docs/rules-format.md, Curated passes, version 6; docs/adr/0034-curated-passes-format-6.md). The case shape is lineup-v5.json's, with a plan object and settings.formatVersion 6 (every case is a rules file that says 6, so it spreads the end of the day as version 5 does). settings may hold weights, keeps (the trim window's caps, ms; they also give the capped series their cap in the period) and franchises (film ID to collection ID). A block is {startMs, endMs, itemId} for a program, {startMs, endMs, slate: true} for a slate or {startMs, endMs, break: true} for a break. Times in blocks are milliseconds since the Unix epoch. plan is the pass geometry the case was worked out with: passes false means the format 5 layout (the pool is 1.5 epochs or less); otherwise length (L), rung (Lr), m, step, periodEpochs (P), k = n - 20760, pass (p = floorDiv(k, P)), day (d = floorMod(k, P)), pos = (d * epochMs) mod L and startRun, the index in the pass cycle of the run the day starts at. ladder: the period P for a rung Lr and an epoch length, with m = ceil(Lr / epochMs) and step = max(1, highestOneBit(m) / 4). tag: the pass-seed tag, its string and fnv1a64. inputErrors: a curated day in a file that says 6 given this many items (a list of that length) is rejected before any item is read. Every case has errorTimes S - 1 and E.",
          "source": "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md, not from the code that is tested. The author had read the PR 2 scheduler first, so the independence is partial; the format's readings are asserted, and each pinned case differs under the alternatives.",
          "tag": {
            "string": "stationbreak.curated.pass.v6",
            "fnv1a64": {
              "dec": "10857309506394366029",
              "hex": "96ace978b91ba04d",
              "hi": "96ace978",
              "lo": "b91ba04d"
            }
          },
          "origin": 20760,
          "ladder": [
            {
              "epochMs": "3600000",
              "rungMs": "3599999",
              "m": "1",
              "step": "1",
              "periodEpochs": "1"
            },
            {
              "epochMs": "3600000",
              "rungMs": "3600000",
              "m": "1",
              "step": "1",
              "periodEpochs": "1"
            },
            {
              "epochMs": "3600000",
              "rungMs": "7200000",
              "m": "2",
              "step": "1",
              "periodEpochs": "2"
            },
            {
              "epochMs": "3600000",
              "rungMs": "7199999",
              "m": "2",
              "step": "1",
              "periodEpochs": "2"
            },
            {
              "epochMs": "3600000",
              "rungMs": "3600001",
              "m": "2",
              "step": "1",
              "periodEpochs": "2"
            },
            {
              "epochMs": "3600000",
              "rungMs": "10800000",
              "m": "3",
              "step": "1",
              "periodEpochs": "3"
            },
            {
              "epochMs": "3600000",
              "rungMs": "10799999",
              "m": "3",
              "step": "1",
              "periodEpochs": "3"
            },
            {
              "epochMs": "3600000",
              "rungMs": "7200001",
              "m": "3",
              "step": "1",
              "periodEpochs": "3"
            },
            {
              "epochMs": "3600000",
              "rungMs": "14400000",
              "m": "4",
              "step": "1",
              "periodEpochs": "4"
            },
            {
              "epochMs": "3600000",
              "rungMs": "14399999",
              "m": "4",
              "step": "1",
              "periodEpochs": "4"
            },
            {
              "epochMs": "3600000",
              "rungMs": "10800001",
              "m": "4",
              "step": "1",
              "periodEpochs": "4"
            },
            {
              "epochMs": "3600000",
              "rungMs": "18000000",
              "m": "5",
              "step": "1",
              "periodEpochs": "5"
            },
            {
              "epochMs": "3600000",
              "rungMs": "17999999",
              "m": "5",
              "step": "1",
              "periodEpochs": "5"
            },
            {
              "epochMs": "3600000",
              "rungMs": "14400001",
              "m": "5",
              "step": "1",
              "periodEpochs": "5"
            },
            {
              "epochMs": "3600000",
              "rungMs": "21600000",
              "m": "6",
              "step": "1",
              "periodEpochs": "6"
            },
            {
              "epochMs": "3600000",
              "rungMs": "21599999",
              "m": "6",
              "step": "1",
              "periodEpochs": "6"
            },
            {
              "epochMs": "3600000",
              "rungMs": "18000001",
              "m": "6",
              "step": "1",
              "periodEpochs": "6"
            },
            {
              "epochMs": "3600000",
              "rungMs": "25200000",
              "m": "7",
              "step": "1",
              "periodEpochs": "7"
            },
            {
              "epochMs": "3600000",
              "rungMs": "25199999",
              "m": "7",
              "step": "1",
              "periodEpochs": "7"
            },
            {
              "epochMs": "3600000",
              "rungMs": "21600001",
              "m": "7",
              "step": "1",
              "periodEpochs": "7"
            },
            {
              "epochMs": "3600000",
              "rungMs": "28800000",
              "m": "8",
              "step": "2",
              "periodEpochs": "8"
            },
            {
              "epochMs": "3600000",
              "rungMs": "28799999",
              "m": "8",
              "step": "2",
              "periodEpochs": "8"
            },
            {
              "epochMs": "3600000",
              "rungMs": "25200001",
              "m": "8",
              "step": "2",
              "periodEpochs": "8"
            },
            {
              "epochMs": "3600000",
              "rungMs": "32400000",
              "m": "9",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "3600000",
              "rungMs": "32399999",
              "m": "9",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "3600000",
              "rungMs": "28800001",
              "m": "9",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "3600000",
              "rungMs": "36000000",
              "m": "10",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "3600000",
              "rungMs": "35999999",
              "m": "10",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "3600000",
              "rungMs": "32400001",
              "m": "10",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "3600000",
              "rungMs": "39600000",
              "m": "11",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "3600000",
              "rungMs": "39599999",
              "m": "11",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "3600000",
              "rungMs": "36000001",
              "m": "11",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "3600000",
              "rungMs": "43200000",
              "m": "12",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "3600000",
              "rungMs": "43199999",
              "m": "12",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "3600000",
              "rungMs": "39600001",
              "m": "12",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "3600000",
              "rungMs": "46800000",
              "m": "13",
              "step": "2",
              "periodEpochs": "14"
            },
            {
              "epochMs": "3600000",
              "rungMs": "46799999",
              "m": "13",
              "step": "2",
              "periodEpochs": "14"
            },
            {
              "epochMs": "3600000",
              "rungMs": "43200001",
              "m": "13",
              "step": "2",
              "periodEpochs": "14"
            },
            {
              "epochMs": "3600000",
              "rungMs": "54000000",
              "m": "15",
              "step": "2",
              "periodEpochs": "16"
            },
            {
              "epochMs": "3600000",
              "rungMs": "53999999",
              "m": "15",
              "step": "2",
              "periodEpochs": "16"
            },
            {
              "epochMs": "3600000",
              "rungMs": "50400001",
              "m": "15",
              "step": "2",
              "periodEpochs": "16"
            },
            {
              "epochMs": "3600000",
              "rungMs": "57600000",
              "m": "16",
              "step": "4",
              "periodEpochs": "16"
            },
            {
              "epochMs": "3600000",
              "rungMs": "57599999",
              "m": "16",
              "step": "4",
              "periodEpochs": "16"
            },
            {
              "epochMs": "3600000",
              "rungMs": "54000001",
              "m": "16",
              "step": "4",
              "periodEpochs": "16"
            },
            {
              "epochMs": "3600000",
              "rungMs": "61200000",
              "m": "17",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "3600000",
              "rungMs": "61199999",
              "m": "17",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "3600000",
              "rungMs": "57600001",
              "m": "17",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "3600000",
              "rungMs": "72000000",
              "m": "20",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "3600000",
              "rungMs": "71999999",
              "m": "20",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "3600000",
              "rungMs": "68400001",
              "m": "20",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "3600000",
              "rungMs": "75600000",
              "m": "21",
              "step": "4",
              "periodEpochs": "24"
            },
            {
              "epochMs": "3600000",
              "rungMs": "75599999",
              "m": "21",
              "step": "4",
              "periodEpochs": "24"
            },
            {
              "epochMs": "3600000",
              "rungMs": "72000001",
              "m": "21",
              "step": "4",
              "periodEpochs": "24"
            },
            {
              "epochMs": "3600000",
              "rungMs": "111600000",
              "m": "31",
              "step": "4",
              "periodEpochs": "32"
            },
            {
              "epochMs": "3600000",
              "rungMs": "111599999",
              "m": "31",
              "step": "4",
              "periodEpochs": "32"
            },
            {
              "epochMs": "3600000",
              "rungMs": "108000001",
              "m": "31",
              "step": "4",
              "periodEpochs": "32"
            },
            {
              "epochMs": "3600000",
              "rungMs": "115200000",
              "m": "32",
              "step": "8",
              "periodEpochs": "32"
            },
            {
              "epochMs": "3600000",
              "rungMs": "115199999",
              "m": "32",
              "step": "8",
              "periodEpochs": "32"
            },
            {
              "epochMs": "3600000",
              "rungMs": "111600001",
              "m": "32",
              "step": "8",
              "periodEpochs": "32"
            },
            {
              "epochMs": "3600000",
              "rungMs": "118800000",
              "m": "33",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "3600000",
              "rungMs": "118799999",
              "m": "33",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "3600000",
              "rungMs": "115200001",
              "m": "33",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "3600000",
              "rungMs": "144000000",
              "m": "40",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "3600000",
              "rungMs": "143999999",
              "m": "40",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "3600000",
              "rungMs": "140400001",
              "m": "40",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "3600000",
              "rungMs": "147600000",
              "m": "41",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "147599999",
              "m": "41",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "144000001",
              "m": "41",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "169200000",
              "m": "47",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "169199999",
              "m": "47",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "165600001",
              "m": "47",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "172800000",
              "m": "48",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "172799999",
              "m": "48",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "169200001",
              "m": "48",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "3600000",
              "rungMs": "176400000",
              "m": "49",
              "step": "8",
              "periodEpochs": "56"
            },
            {
              "epochMs": "3600000",
              "rungMs": "176399999",
              "m": "49",
              "step": "8",
              "periodEpochs": "56"
            },
            {
              "epochMs": "3600000",
              "rungMs": "172800001",
              "m": "49",
              "step": "8",
              "periodEpochs": "56"
            },
            {
              "epochMs": "3600000",
              "rungMs": "226800000",
              "m": "63",
              "step": "8",
              "periodEpochs": "64"
            },
            {
              "epochMs": "3600000",
              "rungMs": "226799999",
              "m": "63",
              "step": "8",
              "periodEpochs": "64"
            },
            {
              "epochMs": "3600000",
              "rungMs": "223200001",
              "m": "63",
              "step": "8",
              "periodEpochs": "64"
            },
            {
              "epochMs": "3600000",
              "rungMs": "230400000",
              "m": "64",
              "step": "16",
              "periodEpochs": "64"
            },
            {
              "epochMs": "3600000",
              "rungMs": "230399999",
              "m": "64",
              "step": "16",
              "periodEpochs": "64"
            },
            {
              "epochMs": "3600000",
              "rungMs": "226800001",
              "m": "64",
              "step": "16",
              "periodEpochs": "64"
            },
            {
              "epochMs": "3600000",
              "rungMs": "234000000",
              "m": "65",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "3600000",
              "rungMs": "233999999",
              "m": "65",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "3600000",
              "rungMs": "230400001",
              "m": "65",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "3600000",
              "rungMs": "288000000",
              "m": "80",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "3600000",
              "rungMs": "287999999",
              "m": "80",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "3600000",
              "rungMs": "284400001",
              "m": "80",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "3600000",
              "rungMs": "291600000",
              "m": "81",
              "step": "16",
              "periodEpochs": "96"
            },
            {
              "epochMs": "3600000",
              "rungMs": "291599999",
              "m": "81",
              "step": "16",
              "periodEpochs": "96"
            },
            {
              "epochMs": "3600000",
              "rungMs": "288000001",
              "m": "81",
              "step": "16",
              "periodEpochs": "96"
            },
            {
              "epochMs": "3600000",
              "rungMs": "360000000",
              "m": "100",
              "step": "16",
              "periodEpochs": "112"
            },
            {
              "epochMs": "3600000",
              "rungMs": "359999999",
              "m": "100",
              "step": "16",
              "periodEpochs": "112"
            },
            {
              "epochMs": "3600000",
              "rungMs": "356400001",
              "m": "100",
              "step": "16",
              "periodEpochs": "112"
            },
            {
              "epochMs": "86400000",
              "rungMs": "86399999",
              "m": "1",
              "step": "1",
              "periodEpochs": "1"
            },
            {
              "epochMs": "86400000",
              "rungMs": "86400000",
              "m": "1",
              "step": "1",
              "periodEpochs": "1"
            },
            {
              "epochMs": "86400000",
              "rungMs": "172800000",
              "m": "2",
              "step": "1",
              "periodEpochs": "2"
            },
            {
              "epochMs": "86400000",
              "rungMs": "172799999",
              "m": "2",
              "step": "1",
              "periodEpochs": "2"
            },
            {
              "epochMs": "86400000",
              "rungMs": "86400001",
              "m": "2",
              "step": "1",
              "periodEpochs": "2"
            },
            {
              "epochMs": "86400000",
              "rungMs": "259200000",
              "m": "3",
              "step": "1",
              "periodEpochs": "3"
            },
            {
              "epochMs": "86400000",
              "rungMs": "259199999",
              "m": "3",
              "step": "1",
              "periodEpochs": "3"
            },
            {
              "epochMs": "86400000",
              "rungMs": "172800001",
              "m": "3",
              "step": "1",
              "periodEpochs": "3"
            },
            {
              "epochMs": "86400000",
              "rungMs": "345600000",
              "m": "4",
              "step": "1",
              "periodEpochs": "4"
            },
            {
              "epochMs": "86400000",
              "rungMs": "345599999",
              "m": "4",
              "step": "1",
              "periodEpochs": "4"
            },
            {
              "epochMs": "86400000",
              "rungMs": "259200001",
              "m": "4",
              "step": "1",
              "periodEpochs": "4"
            },
            {
              "epochMs": "86400000",
              "rungMs": "432000000",
              "m": "5",
              "step": "1",
              "periodEpochs": "5"
            },
            {
              "epochMs": "86400000",
              "rungMs": "431999999",
              "m": "5",
              "step": "1",
              "periodEpochs": "5"
            },
            {
              "epochMs": "86400000",
              "rungMs": "345600001",
              "m": "5",
              "step": "1",
              "periodEpochs": "5"
            },
            {
              "epochMs": "86400000",
              "rungMs": "518400000",
              "m": "6",
              "step": "1",
              "periodEpochs": "6"
            },
            {
              "epochMs": "86400000",
              "rungMs": "518399999",
              "m": "6",
              "step": "1",
              "periodEpochs": "6"
            },
            {
              "epochMs": "86400000",
              "rungMs": "432000001",
              "m": "6",
              "step": "1",
              "periodEpochs": "6"
            },
            {
              "epochMs": "86400000",
              "rungMs": "604800000",
              "m": "7",
              "step": "1",
              "periodEpochs": "7"
            },
            {
              "epochMs": "86400000",
              "rungMs": "604799999",
              "m": "7",
              "step": "1",
              "periodEpochs": "7"
            },
            {
              "epochMs": "86400000",
              "rungMs": "518400001",
              "m": "7",
              "step": "1",
              "periodEpochs": "7"
            },
            {
              "epochMs": "86400000",
              "rungMs": "691200000",
              "m": "8",
              "step": "2",
              "periodEpochs": "8"
            },
            {
              "epochMs": "86400000",
              "rungMs": "691199999",
              "m": "8",
              "step": "2",
              "periodEpochs": "8"
            },
            {
              "epochMs": "86400000",
              "rungMs": "604800001",
              "m": "8",
              "step": "2",
              "periodEpochs": "8"
            },
            {
              "epochMs": "86400000",
              "rungMs": "777600000",
              "m": "9",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "86400000",
              "rungMs": "777599999",
              "m": "9",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "86400000",
              "rungMs": "691200001",
              "m": "9",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "86400000",
              "rungMs": "864000000",
              "m": "10",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "86400000",
              "rungMs": "863999999",
              "m": "10",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "86400000",
              "rungMs": "777600001",
              "m": "10",
              "step": "2",
              "periodEpochs": "10"
            },
            {
              "epochMs": "86400000",
              "rungMs": "950400000",
              "m": "11",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "86400000",
              "rungMs": "950399999",
              "m": "11",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "86400000",
              "rungMs": "864000001",
              "m": "11",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1036800000",
              "m": "12",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1036799999",
              "m": "12",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "86400000",
              "rungMs": "950400001",
              "m": "12",
              "step": "2",
              "periodEpochs": "12"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1123200000",
              "m": "13",
              "step": "2",
              "periodEpochs": "14"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1123199999",
              "m": "13",
              "step": "2",
              "periodEpochs": "14"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1036800001",
              "m": "13",
              "step": "2",
              "periodEpochs": "14"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1296000000",
              "m": "15",
              "step": "2",
              "periodEpochs": "16"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1295999999",
              "m": "15",
              "step": "2",
              "periodEpochs": "16"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1209600001",
              "m": "15",
              "step": "2",
              "periodEpochs": "16"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1382400000",
              "m": "16",
              "step": "4",
              "periodEpochs": "16"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1382399999",
              "m": "16",
              "step": "4",
              "periodEpochs": "16"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1296000001",
              "m": "16",
              "step": "4",
              "periodEpochs": "16"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1468800000",
              "m": "17",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1468799999",
              "m": "17",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1382400001",
              "m": "17",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1728000000",
              "m": "20",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1727999999",
              "m": "20",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1641600001",
              "m": "20",
              "step": "4",
              "periodEpochs": "20"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1814400000",
              "m": "21",
              "step": "4",
              "periodEpochs": "24"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1814399999",
              "m": "21",
              "step": "4",
              "periodEpochs": "24"
            },
            {
              "epochMs": "86400000",
              "rungMs": "1728000001",
              "m": "21",
              "step": "4",
              "periodEpochs": "24"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2678400000",
              "m": "31",
              "step": "4",
              "periodEpochs": "32"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2678399999",
              "m": "31",
              "step": "4",
              "periodEpochs": "32"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2592000001",
              "m": "31",
              "step": "4",
              "periodEpochs": "32"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2764800000",
              "m": "32",
              "step": "8",
              "periodEpochs": "32"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2764799999",
              "m": "32",
              "step": "8",
              "periodEpochs": "32"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2678400001",
              "m": "32",
              "step": "8",
              "periodEpochs": "32"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2851200000",
              "m": "33",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2851199999",
              "m": "33",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "86400000",
              "rungMs": "2764800001",
              "m": "33",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "86400000",
              "rungMs": "3456000000",
              "m": "40",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "86400000",
              "rungMs": "3455999999",
              "m": "40",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "86400000",
              "rungMs": "3369600001",
              "m": "40",
              "step": "8",
              "periodEpochs": "40"
            },
            {
              "epochMs": "86400000",
              "rungMs": "3542400000",
              "m": "41",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "3542399999",
              "m": "41",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "3456000001",
              "m": "41",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4060800000",
              "m": "47",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4060799999",
              "m": "47",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "3974400001",
              "m": "47",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4147200000",
              "m": "48",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4147199999",
              "m": "48",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4060800001",
              "m": "48",
              "step": "8",
              "periodEpochs": "48"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4233600000",
              "m": "49",
              "step": "8",
              "periodEpochs": "56"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4233599999",
              "m": "49",
              "step": "8",
              "periodEpochs": "56"
            },
            {
              "epochMs": "86400000",
              "rungMs": "4147200001",
              "m": "49",
              "step": "8",
              "periodEpochs": "56"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5443200000",
              "m": "63",
              "step": "8",
              "periodEpochs": "64"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5443199999",
              "m": "63",
              "step": "8",
              "periodEpochs": "64"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5356800001",
              "m": "63",
              "step": "8",
              "periodEpochs": "64"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5529600000",
              "m": "64",
              "step": "16",
              "periodEpochs": "64"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5529599999",
              "m": "64",
              "step": "16",
              "periodEpochs": "64"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5443200001",
              "m": "64",
              "step": "16",
              "periodEpochs": "64"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5616000000",
              "m": "65",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5615999999",
              "m": "65",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "86400000",
              "rungMs": "5529600001",
              "m": "65",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "86400000",
              "rungMs": "6912000000",
              "m": "80",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "86400000",
              "rungMs": "6911999999",
              "m": "80",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "86400000",
              "rungMs": "6825600001",
              "m": "80",
              "step": "16",
              "periodEpochs": "80"
            },
            {
              "epochMs": "86400000",
              "rungMs": "6998400000",
              "m": "81",
              "step": "16",
              "periodEpochs": "96"
            },
            {
              "epochMs": "86400000",
              "rungMs": "6998399999",
              "m": "81",
              "step": "16",
              "periodEpochs": "96"
            },
            {
              "epochMs": "86400000",
              "rungMs": "6912000001",
              "m": "81",
              "step": "16",
              "periodEpochs": "96"
            },
            {
              "epochMs": "86400000",
              "rungMs": "8640000000",
              "m": "100",
              "step": "16",
              "periodEpochs": "112"
            },
            {
              "epochMs": "86400000",
              "rungMs": "8639999999",
              "m": "100",
              "step": "16",
              "periodEpochs": "112"
            },
            {
              "epochMs": "86400000",
              "rungMs": "8553600001",
              "m": "100",
              "step": "16",
              "periodEpochs": "112"
            }
          ],
          "inputErrors": [
            {
              "name": "2^24 items",
              "itemCount": 16777216
            },
            {
              "name": "2^24 + 1 items",
              "itemCount": 16777217
            },
            {
              "name": "2^26 items",
              "itemCount": 67108864
            }
          ],
          "cases": [
            {
              "name": "aligned, weights 1 to 3, ORIGIN (k = 0, p = 0)",
              "note": "n is the origin epoch: the first day of pass 0 at d = 0. [L = 5700 min, Lr = 5700 min, P = 4, k = 0, p = 0, d = 0, startRun = 0/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20760",
              "plan": {
                "passes": true,
                "length": "342000000",
                "rung": "342000000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "0",
                "pass": "0",
                "day": "0",
                "pos": "0",
                "startRun": 0,
                "passSeed": {
                  "dec": "9211068770821186402",
                  "hex": "7fd44a3ea67da362",
                  "hi": "7fd44a3e",
                  "lo": "a67da362"
                }
              },
              "blocks": [
                {
                  "startMs": "1793685600000",
                  "endMs": "1793686920000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1793686920000",
                  "endMs": "1793688240000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1793688240000",
                  "endMs": "1793689200000",
                  "slate": true
                },
                {
                  "startMs": "1793689200000",
                  "endMs": "1793691840000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1793691840000",
                  "endMs": "1793692800000",
                  "slate": true
                },
                {
                  "startMs": "1793692800000",
                  "endMs": "1793693340000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1793693340000",
                  "endMs": "1793694600000",
                  "slate": true
                },
                {
                  "startMs": "1793694600000",
                  "endMs": "1793700360000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1793700360000",
                  "endMs": "1793701800000",
                  "slate": true
                },
                {
                  "startMs": "1793701800000",
                  "endMs": "1793707740000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1793707740000",
                  "endMs": "1793709000000",
                  "slate": true
                },
                {
                  "startMs": "1793709000000",
                  "endMs": "1793709820000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1793709820000",
                  "endMs": "1793710800000",
                  "slate": true
                },
                {
                  "startMs": "1793710800000",
                  "endMs": "1793716200000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1793716200000",
                  "endMs": "1793717580000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1793717580000",
                  "endMs": "1793718960000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1793718960000",
                  "endMs": "1793719800000",
                  "slate": true
                },
                {
                  "startMs": "1793719800000",
                  "endMs": "1793722440000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1793722440000",
                  "endMs": "1793723400000",
                  "slate": true
                },
                {
                  "startMs": "1793723400000",
                  "endMs": "1793724720000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1793724720000",
                  "endMs": "1793726040000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1793726040000",
                  "endMs": "1793727000000",
                  "slate": true
                },
                {
                  "startMs": "1793727000000",
                  "endMs": "1793733660000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1793733660000",
                  "endMs": "1793734200000",
                  "slate": true
                },
                {
                  "startMs": "1793734200000",
                  "endMs": "1793735060000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1793735060000",
                  "endMs": "1793736000000",
                  "slate": true
                },
                {
                  "startMs": "1793736000000",
                  "endMs": "1793741280000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1793741280000",
                  "endMs": "1793741400000",
                  "slate": true
                },
                {
                  "startMs": "1793741400000",
                  "endMs": "1793747820000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1793747820000",
                  "endMs": "1793748600000",
                  "slate": true
                },
                {
                  "startMs": "1793748600000",
                  "endMs": "1793754180000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1793754180000",
                  "endMs": "1793755800000",
                  "slate": true
                },
                {
                  "startMs": "1793755800000",
                  "endMs": "1793756220000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793756220000",
                  "endMs": "1793757600000",
                  "slate": true
                },
                {
                  "startMs": "1793757600000",
                  "endMs": "1793764860000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1793764860000",
                  "endMs": "1793766600000",
                  "slate": true
                },
                {
                  "startMs": "1793766600000",
                  "endMs": "1793768460000",
                  "itemId": "00000000000000d10000000000000007"
                },
                {
                  "startMs": "1793768460000",
                  "endMs": "1793770320000",
                  "itemId": "00000000000000d10000000000000008"
                },
                {
                  "startMs": "1793770320000",
                  "endMs": "1793772000000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1793685600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793686260000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793686919999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793686920000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793687580000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793688239999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793710800000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793713500000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "2700000"
                },
                {
                  "t": "1793716199999",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "5399999"
                },
                {
                  "t": "1793723400000",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793724060000",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793724719999",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793736000000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793738640000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "2640000"
                },
                {
                  "t": "1793741279999",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "5279999"
                },
                {
                  "t": "1793770320000",
                  "k": 2,
                  "blockIndex": 38,
                  "nextIndexes": []
                },
                {
                  "t": "1793771160000",
                  "k": 2,
                  "blockIndex": 38,
                  "nextIndexes": []
                },
                {
                  "t": "1793771999999",
                  "k": 2,
                  "blockIndex": 38,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1793685599999",
                "1793772000000"
              ]
            },
            {
              "name": "aligned, the day after ORIGIN",
              "note": "d = 1 of the same pass: the start moves by one epoch of airtime. [L = 5700 min, Lr = 5700 min, P = 4, k = 1, p = 0, d = 1, startRun = 18/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20761",
              "plan": {
                "passes": true,
                "length": "342000000",
                "rung": "342000000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "1",
                "pass": "0",
                "day": "1",
                "pos": "86400000",
                "startRun": 18,
                "passSeed": {
                  "dec": "9211068770821186402",
                  "hex": "7fd44a3ea67da362",
                  "hi": "7fd44a3e",
                  "lo": "a67da362"
                }
              },
              "blocks": [
                {
                  "startMs": "1793772000000",
                  "endMs": "1793772420000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793772420000",
                  "endMs": "1793773800000",
                  "slate": true
                },
                {
                  "startMs": "1793773800000",
                  "endMs": "1793776440000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1793776440000",
                  "endMs": "1793777400000",
                  "slate": true
                },
                {
                  "startMs": "1793777400000",
                  "endMs": "1793784300000",
                  "itemId": "00000000000000f2000000000000000a"
                },
                {
                  "startMs": "1793784300000",
                  "endMs": "1793784600000",
                  "slate": true
                },
                {
                  "startMs": "1793784600000",
                  "endMs": "1793791680000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1793791680000",
                  "endMs": "1793791800000",
                  "slate": true
                },
                {
                  "startMs": "1793791800000",
                  "endMs": "1793793120000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1793793120000",
                  "endMs": "1793794440000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1793794440000",
                  "endMs": "1793795400000",
                  "slate": true
                },
                {
                  "startMs": "1793795400000",
                  "endMs": "1793801640000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1793801640000",
                  "endMs": "1793802600000",
                  "slate": true
                },
                {
                  "startMs": "1793802600000",
                  "endMs": "1793803000000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1793803000000",
                  "endMs": "1793804400000",
                  "slate": true
                },
                {
                  "startMs": "1793804400000",
                  "endMs": "1793807040000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1793807040000",
                  "endMs": "1793808000000",
                  "slate": true
                },
                {
                  "startMs": "1793808000000",
                  "endMs": "1793813280000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1793813280000",
                  "endMs": "1793813400000",
                  "slate": true
                },
                {
                  "startMs": "1793813400000",
                  "endMs": "1793814780000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1793814780000",
                  "endMs": "1793816160000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1793816160000",
                  "endMs": "1793817000000",
                  "slate": true
                },
                {
                  "startMs": "1793817000000",
                  "endMs": "1793819640000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1793819640000",
                  "endMs": "1793820600000",
                  "slate": true
                },
                {
                  "startMs": "1793820600000",
                  "endMs": "1793828280000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1793828280000",
                  "endMs": "1793829600000",
                  "slate": true
                },
                {
                  "startMs": "1793829600000",
                  "endMs": "1793830920000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1793830920000",
                  "endMs": "1793832240000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1793832240000",
                  "endMs": "1793833200000",
                  "slate": true
                },
                {
                  "startMs": "1793833200000",
                  "endMs": "1793838780000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1793838780000",
                  "endMs": "1793840400000",
                  "slate": true
                },
                {
                  "startMs": "1793840400000",
                  "endMs": "1793843040000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793843040000",
                  "endMs": "1793844000000",
                  "slate": true
                },
                {
                  "startMs": "1793844000000",
                  "endMs": "1793849040000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1793849040000",
                  "endMs": "1793849400000",
                  "slate": true
                },
                {
                  "startMs": "1793849400000",
                  "endMs": "1793850080000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1793850080000",
                  "endMs": "1793851200000",
                  "slate": true
                },
                {
                  "startMs": "1793851200000",
                  "endMs": "1793856480000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1793856480000",
                  "endMs": "1793856600000",
                  "slate": true
                },
                {
                  "startMs": "1793856600000",
                  "endMs": "1793857920000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1793857920000",
                  "endMs": "1793858400000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1793772000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793772210000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "210000"
                },
                {
                  "t": "1793772419999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "419999"
                },
                {
                  "t": "1793772420000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793773110000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793773799999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793802600000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793802800000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "200000"
                },
                {
                  "t": "1793802999999",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "399999"
                },
                {
                  "t": "1793814780000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793815470000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "1793816159999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "1793830920000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [
                    28,
                    29
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793831580000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [
                    28,
                    29
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793832239999",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [
                    28,
                    29
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793857920000",
                  "k": 2,
                  "blockIndex": 40,
                  "nextIndexes": []
                },
                {
                  "t": "1793858160000",
                  "k": 2,
                  "blockIndex": 40,
                  "nextIndexes": []
                },
                {
                  "t": "1793858399999",
                  "k": 2,
                  "blockIndex": 40,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1793771999999",
                "1793858400000"
              ]
            },
            {
              "name": "aligned, the day before ORIGIN (k = -1, p = -1)",
              "note": "A negative k: floorDiv and floorMod round down, so p = -1 and d = P - 1. [L = 5700 min, Lr = 5700 min, P = 4, k = -1, p = -1, d = 3, startRun = 57/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20759",
              "plan": {
                "passes": true,
                "length": "342000000",
                "rung": "342000000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "-1",
                "pass": "-1",
                "day": "3",
                "pos": "259200000",
                "startRun": 57,
                "passSeed": {
                  "dec": "5015822618921911811",
                  "hex": "459bc818d135c603",
                  "hi": "459bc818",
                  "lo": "d135c603"
                }
              },
              "blocks": [
                {
                  "startMs": "1793599200000",
                  "endMs": "1793600520000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1793600520000",
                  "endMs": "1793601840000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1793601840000",
                  "endMs": "1793602800000",
                  "slate": true
                },
                {
                  "startMs": "1793602800000",
                  "endMs": "1793609880000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1793609880000",
                  "endMs": "1793610000000",
                  "slate": true
                },
                {
                  "startMs": "1793610000000",
                  "endMs": "1793612640000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793612640000",
                  "endMs": "1793613600000",
                  "slate": true
                },
                {
                  "startMs": "1793613600000",
                  "endMs": "1793614920000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1793614920000",
                  "endMs": "1793616240000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1793616240000",
                  "endMs": "1793617200000",
                  "slate": true
                },
                {
                  "startMs": "1793617200000",
                  "endMs": "1793619840000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1793619840000",
                  "endMs": "1793620800000",
                  "slate": true
                },
                {
                  "startMs": "1793620800000",
                  "endMs": "1793622120000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1793622120000",
                  "endMs": "1793623440000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1793623440000",
                  "endMs": "1793624400000",
                  "slate": true
                },
                {
                  "startMs": "1793624400000",
                  "endMs": "1793627040000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1793627040000",
                  "endMs": "1793628000000",
                  "slate": true
                },
                {
                  "startMs": "1793628000000",
                  "endMs": "1793629320000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1793629320000",
                  "endMs": "1793630640000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1793630640000",
                  "endMs": "1793631600000",
                  "slate": true
                },
                {
                  "startMs": "1793631600000",
                  "endMs": "1793634240000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1793634240000",
                  "endMs": "1793635200000",
                  "slate": true
                },
                {
                  "startMs": "1793635200000",
                  "endMs": "1793637840000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1793637840000",
                  "endMs": "1793638800000",
                  "slate": true
                },
                {
                  "startMs": "1793638800000",
                  "endMs": "1793641440000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1793641440000",
                  "endMs": "1793642400000",
                  "slate": true
                },
                {
                  "startMs": "1793642400000",
                  "endMs": "1793645040000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1793645040000",
                  "endMs": "1793646000000",
                  "slate": true
                },
                {
                  "startMs": "1793646000000",
                  "endMs": "1793648640000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1793648640000",
                  "endMs": "1793649600000",
                  "slate": true
                },
                {
                  "startMs": "1793649600000",
                  "endMs": "1793652240000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1793652240000",
                  "endMs": "1793653200000",
                  "slate": true
                },
                {
                  "startMs": "1793653200000",
                  "endMs": "1793655840000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1793655840000",
                  "endMs": "1793656800000",
                  "slate": true
                },
                {
                  "startMs": "1793656800000",
                  "endMs": "1793659440000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793659440000",
                  "endMs": "1793660400000",
                  "slate": true
                },
                {
                  "startMs": "1793660400000",
                  "endMs": "1793663040000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1793663040000",
                  "endMs": "1793664000000",
                  "slate": true
                },
                {
                  "startMs": "1793664000000",
                  "endMs": "1793666640000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1793666640000",
                  "endMs": "1793667600000",
                  "slate": true
                },
                {
                  "startMs": "1793667600000",
                  "endMs": "1793670240000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1793670240000",
                  "endMs": "1793671200000",
                  "slate": true
                },
                {
                  "startMs": "1793671200000",
                  "endMs": "1793673840000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1793673840000",
                  "endMs": "1793674800000",
                  "slate": true
                },
                {
                  "startMs": "1793674800000",
                  "endMs": "1793677440000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1793677440000",
                  "endMs": "1793678400000",
                  "slate": true
                },
                {
                  "startMs": "1793678400000",
                  "endMs": "1793681040000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1793681040000",
                  "endMs": "1793682000000",
                  "slate": true
                },
                {
                  "startMs": "1793682000000",
                  "endMs": "1793684640000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1793684640000",
                  "endMs": "1793685600000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1793599200000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793599860000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793600519999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793600520000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793601180000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793601839999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793627040000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ]
                },
                {
                  "t": "1793627520000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ]
                },
                {
                  "t": "1793627999999",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ]
                },
                {
                  "t": "1793641440000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ]
                },
                {
                  "t": "1793641920000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ]
                },
                {
                  "t": "1793642399999",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ]
                },
                {
                  "t": "1793655840000",
                  "k": 2,
                  "blockIndex": 33,
                  "nextIndexes": [
                    34,
                    35
                  ]
                },
                {
                  "t": "1793656320000",
                  "k": 2,
                  "blockIndex": 33,
                  "nextIndexes": [
                    34,
                    35
                  ]
                },
                {
                  "t": "1793656799999",
                  "k": 2,
                  "blockIndex": 33,
                  "nextIndexes": [
                    34,
                    35
                  ]
                },
                {
                  "t": "1793684640000",
                  "k": 2,
                  "blockIndex": 49,
                  "nextIndexes": []
                },
                {
                  "t": "1793685120000",
                  "k": 2,
                  "blockIndex": 49,
                  "nextIndexes": []
                },
                {
                  "t": "1793685599999",
                  "k": 2,
                  "blockIndex": 49,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1793599199999",
                "1793685600000"
              ]
            },
            {
              "name": "aligned, a realistic epoch index",
              "note": "Near today's index: p and d well away from 0. [L = 5700 min, Lr = 5700 min, P = 4, k = 31, p = 7, d = 3, startRun = 57/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": true,
                "length": "342000000",
                "rung": "342000000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "31",
                "pass": "7",
                "day": "3",
                "pos": "259200000",
                "startRun": 57,
                "passSeed": {
                  "dec": "11931569148024959112",
                  "hex": "a59572ec8909b088",
                  "hi": "a59572ec",
                  "lo": "8909b088"
                }
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796365320000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796365320000",
                  "endMs": "1796366640000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796366640000",
                  "endMs": "1796367600000",
                  "slate": true
                },
                {
                  "startMs": "1796367600000",
                  "endMs": "1796373420000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1796373420000",
                  "endMs": "1796374800000",
                  "slate": true
                },
                {
                  "startMs": "1796374800000",
                  "endMs": "1796377440000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796377440000",
                  "endMs": "1796378400000",
                  "slate": true
                },
                {
                  "startMs": "1796378400000",
                  "endMs": "1796379720000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796379720000",
                  "endMs": "1796381040000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796381040000",
                  "endMs": "1796382000000",
                  "slate": true
                },
                {
                  "startMs": "1796382000000",
                  "endMs": "1796384640000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796384640000",
                  "endMs": "1796385600000",
                  "slate": true
                },
                {
                  "startMs": "1796385600000",
                  "endMs": "1796386920000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796386920000",
                  "endMs": "1796388240000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796388240000",
                  "endMs": "1796389200000",
                  "slate": true
                },
                {
                  "startMs": "1796389200000",
                  "endMs": "1796391840000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796391840000",
                  "endMs": "1796392800000",
                  "slate": true
                },
                {
                  "startMs": "1796392800000",
                  "endMs": "1796394120000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796394120000",
                  "endMs": "1796395440000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796395440000",
                  "endMs": "1796396400000",
                  "slate": true
                },
                {
                  "startMs": "1796396400000",
                  "endMs": "1796399040000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796399040000",
                  "endMs": "1796400000000",
                  "slate": true
                },
                {
                  "startMs": "1796400000000",
                  "endMs": "1796402640000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796402640000",
                  "endMs": "1796403600000",
                  "slate": true
                },
                {
                  "startMs": "1796403600000",
                  "endMs": "1796406240000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796406240000",
                  "endMs": "1796407200000",
                  "slate": true
                },
                {
                  "startMs": "1796407200000",
                  "endMs": "1796409840000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796409840000",
                  "endMs": "1796410800000",
                  "slate": true
                },
                {
                  "startMs": "1796410800000",
                  "endMs": "1796413440000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1796413440000",
                  "endMs": "1796414400000",
                  "slate": true
                },
                {
                  "startMs": "1796414400000",
                  "endMs": "1796417040000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796417040000",
                  "endMs": "1796418000000",
                  "slate": true
                },
                {
                  "startMs": "1796418000000",
                  "endMs": "1796420640000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796420640000",
                  "endMs": "1796421600000",
                  "slate": true
                },
                {
                  "startMs": "1796421600000",
                  "endMs": "1796424240000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796424240000",
                  "endMs": "1796425200000",
                  "slate": true
                },
                {
                  "startMs": "1796425200000",
                  "endMs": "1796427840000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796427840000",
                  "endMs": "1796428800000",
                  "slate": true
                },
                {
                  "startMs": "1796428800000",
                  "endMs": "1796431440000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796431440000",
                  "endMs": "1796432400000",
                  "slate": true
                },
                {
                  "startMs": "1796432400000",
                  "endMs": "1796435040000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796435040000",
                  "endMs": "1796436000000",
                  "slate": true
                },
                {
                  "startMs": "1796436000000",
                  "endMs": "1796438640000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796438640000",
                  "endMs": "1796439600000",
                  "slate": true
                },
                {
                  "startMs": "1796439600000",
                  "endMs": "1796442240000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796442240000",
                  "endMs": "1796443200000",
                  "slate": true
                },
                {
                  "startMs": "1796443200000",
                  "endMs": "1796445840000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796445840000",
                  "endMs": "1796446800000",
                  "slate": true
                },
                {
                  "startMs": "1796446800000",
                  "endMs": "1796448120000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796448120000",
                  "endMs": "1796448600000",
                  "slate": true
                },
                {
                  "startMs": "1796448600000",
                  "endMs": "1796449920000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796449920000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796364660000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796365319999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796365320000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796365980000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796366639999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796392800000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796393460000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796394119999",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796407200000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796408520000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1796409839999",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1796421600000",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796422920000",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1796424239999",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1796449920000",
                  "k": 2,
                  "blockIndex": 51,
                  "nextIndexes": []
                },
                {
                  "t": "1796450160000",
                  "k": 2,
                  "blockIndex": 51,
                  "nextIndexes": []
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 51,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "off the grid, a realistic epoch index",
              "note": "Not aligned: the end of the day is spread as breaks. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 77/79]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": true,
                "length": "264420000",
                "rung": "264420000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "31",
                "pass": "7",
                "day": "3",
                "pos": "259200000",
                "startRun": 77,
                "passSeed": {
                  "dec": "948368598143761308",
                  "hex": "0d294837207e7b9c",
                  "hi": "0d294837",
                  "lo": "207e7b9c"
                }
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796366640000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796366640000",
                  "endMs": "1796369280000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796369280000",
                  "endMs": "1796374860000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1796374860000",
                  "endMs": "1796376180000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1796376180000",
                  "endMs": "1796377500000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1796377500000",
                  "endMs": "1796380140000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1796380140000",
                  "endMs": "1796386080000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1796386080000",
                  "endMs": "1796387400000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796387400000",
                  "endMs": "1796388720000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796388720000",
                  "endMs": "1796391360000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796391360000",
                  "endMs": "1796396640000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796396640000",
                  "endMs": "1796397060000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796397060000",
                  "endMs": "1796404740000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1796404740000",
                  "endMs": "1796405140000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1796405140000",
                  "endMs": "1796407780000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796407780000",
                  "endMs": "1796413540000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1796413540000",
                  "endMs": "1796413960000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796413960000",
                  "endMs": "1796415340000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796415340000",
                  "endMs": "1796416720000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796416720000",
                  "endMs": "1796421760000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1796421760000",
                  "endMs": "1796423080000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796423080000",
                  "endMs": "1796424400000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796424400000",
                  "endMs": "1796429980000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1796429980000",
                  "endMs": "1796432620000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796432620000",
                  "endMs": "1796433300000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796433300000",
                  "endMs": "1796438580000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796438580000",
                  "endMs": "1796445840000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1796445840000",
                  "endMs": "1796446380000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1796446380000",
                  "endMs": "1796447700000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796447700000",
                  "endMs": "1796449020000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796449020000",
                  "endMs": "1796450400000",
                  "itemId": "00000000000000c10000000000000007"
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796365320000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1796366639999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1796366640000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796367960000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1796369279999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1796391360000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796394000000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "2640000"
                },
                {
                  "t": "1796396639999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "5279999"
                },
                {
                  "t": "1796407780000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796410660000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "2880000"
                },
                {
                  "t": "1796413539999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "5759999"
                },
                {
                  "t": "1796421760000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796422420000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796423079999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796449020000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1796449710000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "690000"
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "1379999"
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "off the grid, the next day",
              "note": "Day n + 1 in the same pass. [L = 4407 min, Lr = 4407 min, P = 4, k = 32, p = 8, d = 0, startRun = 0/79]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20792",
              "plan": {
                "passes": true,
                "length": "264420000",
                "rung": "264420000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "32",
                "pass": "8",
                "day": "0",
                "pos": "0",
                "startRun": 0,
                "passSeed": {
                  "dec": "13122603585501444176",
                  "hex": "b61cda6f3a14b850",
                  "hi": "b61cda6f",
                  "lo": "3a14b850"
                }
              },
              "blocks": [
                {
                  "startMs": "1796450400000",
                  "endMs": "1796452260000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1796452260000",
                  "endMs": "1796454120000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1796454120000",
                  "endMs": "1796454540000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796454540000",
                  "endMs": "1796454940000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1796454940000",
                  "endMs": "1796455800000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1796455800000",
                  "endMs": "1796463300000",
                  "itemId": "00000000000000f10000000000000004"
                },
                {
                  "startMs": "1796463300000",
                  "endMs": "1796465940000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796465940000",
                  "endMs": "1796466360000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796466360000",
                  "endMs": "1796474040000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1796474040000",
                  "endMs": "1796479320000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796479320000",
                  "endMs": "1796485740000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1796485740000",
                  "endMs": "1796491320000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1796491320000",
                  "endMs": "1796493960000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796493960000",
                  "endMs": "1796494360000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1796494360000",
                  "endMs": "1796495740000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796495740000",
                  "endMs": "1796497120000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796497120000",
                  "endMs": "1796502880000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1796502880000",
                  "endMs": "1796503560000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796503560000",
                  "endMs": "1796504880000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1796504880000",
                  "endMs": "1796506200000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1796506200000",
                  "endMs": "1796512440000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1796512440000",
                  "endMs": "1796518380000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1796518380000",
                  "endMs": "1796521020000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796521020000",
                  "endMs": "1796526300000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796526300000",
                  "endMs": "1796527120000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1796527120000",
                  "endMs": "1796528980000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1796528980000",
                  "endMs": "1796530840000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1796530840000",
                  "endMs": "1796533480000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1796533480000",
                  "endMs": "1796534800000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1796534800000",
                  "endMs": "1796536120000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1796536120000",
                  "endMs": "1796536800000",
                  "itemId": "00000000000000f30000000000000002"
                }
              ],
              "queries": [
                {
                  "t": "1796450400000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796451330000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1796452259999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1796452260000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796453190000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1796454119999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1796479320000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796482530000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "3210000"
                },
                {
                  "t": "1796485739999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "6419999"
                },
                {
                  "t": "1796495740000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796496430000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "1796497119999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "1796506200000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796509320000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "3120000"
                },
                {
                  "t": "1796512439999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "6239999"
                },
                {
                  "t": "1796536120000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1796536460000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "340000"
                },
                {
                  "t": "1796536799999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "679999"
                }
              ],
              "errorTimes": [
                "1796450399999",
                "1796536800000"
              ]
            },
            {
              "name": "off the grid, last day of the period (head replay)",
              "note": "d = P - 1: the day reaches the end of the cycle and replays the head of the same pass. [L = 4407 min, Lr = 4407 min, P = 4, k = 3, p = 0, d = 3, startRun = 77/79]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20763",
              "plan": {
                "passes": true,
                "length": "264420000",
                "rung": "264420000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "3",
                "pass": "0",
                "day": "3",
                "pos": "259200000",
                "startRun": 77,
                "passSeed": {
                  "dec": "8522179657412441272",
                  "hex": "7644dd3ef820f4b8",
                  "hi": "7644dd3e",
                  "lo": "f820f4b8"
                }
              },
              "blocks": [
                {
                  "startMs": "1793944800000",
                  "endMs": "1793947440000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1793947440000",
                  "endMs": "1793950080000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793950080000",
                  "endMs": "1793956020000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1793956020000",
                  "endMs": "1793963700000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1793963700000",
                  "endMs": "1793965560000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1793965560000",
                  "endMs": "1793967420000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1793967420000",
                  "endMs": "1793973540000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1793973540000",
                  "endMs": "1793973960000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793973960000",
                  "endMs": "1793975280000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1793975280000",
                  "endMs": "1793976600000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1793976600000",
                  "endMs": "1793983860000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1793983860000",
                  "endMs": "1793986500000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1793986500000",
                  "endMs": "1793986920000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793986920000",
                  "endMs": "1793993340000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1793993340000",
                  "endMs": "1793998920000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1793998920000",
                  "endMs": "1793999600000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1793999600000",
                  "endMs": "1794004640000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794004640000",
                  "endMs": "1794007280000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1794007280000",
                  "endMs": "1794012560000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794012560000",
                  "endMs": "1794018320000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1794018320000",
                  "endMs": "1794019640000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794019640000",
                  "endMs": "1794020960000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1794020960000",
                  "endMs": "1794026360000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1794026360000",
                  "endMs": "1794029000000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794029000000",
                  "endMs": "1794029860000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1794029860000",
                  "endMs": "1794031200000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1793944800000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793946120000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1793947439999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1793947440000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793948760000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1793950079999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1793973960000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793974620000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793975279999",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793986920000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793990130000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "3210000"
                },
                {
                  "t": "1793993339999",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "6419999"
                },
                {
                  "t": "1794004640000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794005960000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794007279999",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794029860000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": []
                },
                {
                  "t": "1794030530000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": []
                },
                {
                  "t": "1794031199999",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1793944799999",
                "1794031200000"
              ]
            },
            {
              "name": "off the grid, first day of the next pass",
              "note": "d = 0 with p = 1: a new pass seed, so a new order. [L = 4407 min, Lr = 4407 min, P = 4, k = 4, p = 1, d = 0, startRun = 0/79]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20764",
              "plan": {
                "passes": true,
                "length": "264420000",
                "rung": "264420000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "4",
                "pass": "1",
                "day": "0",
                "pos": "0",
                "startRun": 0,
                "passSeed": {
                  "dec": "8927296530702761165",
                  "hex": "7be420e5551d7ccd",
                  "hi": "7be420e5",
                  "lo": "551d7ccd"
                }
              },
              "blocks": [
                {
                  "startMs": "1794031200000",
                  "endMs": "1794033840000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1794033840000",
                  "endMs": "1794039240000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1794039240000",
                  "endMs": "1794044820000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794044820000",
                  "endMs": "1794050580000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1794050580000",
                  "endMs": "1794051440000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1794051440000",
                  "endMs": "1794051513000",
                  "break": true
                },
                {
                  "startMs": "1794051513000",
                  "endMs": "1794058413000",
                  "itemId": "00000000000000f2000000000000000a"
                },
                {
                  "startMs": "1794058413000",
                  "endMs": "1794061053000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1794061053000",
                  "endMs": "1794066993000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1794066993000",
                  "endMs": "1794072273000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794072273000",
                  "endMs": "1794072346000",
                  "break": true
                },
                {
                  "startMs": "1794072346000",
                  "endMs": "1794079606000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1794079606000",
                  "endMs": "1794080986000",
                  "itemId": "00000000000000c10000000000000001"
                },
                {
                  "startMs": "1794080986000",
                  "endMs": "1794082366000",
                  "itemId": "00000000000000c10000000000000002"
                },
                {
                  "startMs": "1794082366000",
                  "endMs": "1794090046000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1794090046000",
                  "endMs": "1794092686000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1794092686000",
                  "endMs": "1794093506000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1794093506000",
                  "endMs": "1794094826000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794094826000",
                  "endMs": "1794096146000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794096146000",
                  "endMs": "1794096686000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1794096686000",
                  "endMs": "1794097106000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794097106000",
                  "endMs": "1794102386000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794102386000",
                  "endMs": "1794105026000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1794105026000",
                  "endMs": "1794110066000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794110066000",
                  "endMs": "1794110486000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794110486000",
                  "endMs": "1794111166000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794111166000",
                  "endMs": "1794112486000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1794112486000",
                  "endMs": "1794113806000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1794113806000",
                  "endMs": "1794115666000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1794115666000",
                  "endMs": "1794117526000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1794117526000",
                  "endMs": "1794117600000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1794031200000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794032520000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794033839999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794033840000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794036540000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "2700000"
                },
                {
                  "t": "1794039239999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "5399999"
                },
                {
                  "t": "1794072273000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ]
                },
                {
                  "t": "1794072309500",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ]
                },
                {
                  "t": "1794072345999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ]
                },
                {
                  "t": "1794090046000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794091366000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794092685999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794096686000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794096896000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "210000"
                },
                {
                  "t": "1794097105999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "419999"
                },
                {
                  "t": "1794117526000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                },
                {
                  "t": "1794117563000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                },
                {
                  "t": "1794117599999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1794031199999",
                "1794117600000"
              ]
            },
            {
              "name": "aligned, last day of the period (head replay)",
              "note": "d = P - 1 on a grid: the day wraps inside the cycle. [L = 5700 min, Lr = 5700 min, P = 4, k = 3, p = 0, d = 3, startRun = 57/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20763",
              "plan": {
                "passes": true,
                "length": "342000000",
                "rung": "342000000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "3",
                "pass": "0",
                "day": "3",
                "pos": "259200000",
                "startRun": 57,
                "passSeed": {
                  "dec": "9211068770821186402",
                  "hex": "7fd44a3ea67da362",
                  "hi": "7fd44a3e",
                  "lo": "a67da362"
                }
              },
              "blocks": [
                {
                  "startMs": "1793944800000",
                  "endMs": "1793947440000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1793947440000",
                  "endMs": "1793948400000",
                  "slate": true
                },
                {
                  "startMs": "1793948400000",
                  "endMs": "1793949720000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1793949720000",
                  "endMs": "1793951040000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1793951040000",
                  "endMs": "1793952000000",
                  "slate": true
                },
                {
                  "startMs": "1793952000000",
                  "endMs": "1793958120000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1793958120000",
                  "endMs": "1793959200000",
                  "slate": true
                },
                {
                  "startMs": "1793959200000",
                  "endMs": "1793961840000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1793961840000",
                  "endMs": "1793962800000",
                  "slate": true
                },
                {
                  "startMs": "1793962800000",
                  "endMs": "1793964120000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1793964120000",
                  "endMs": "1793965440000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1793965440000",
                  "endMs": "1793966400000",
                  "slate": true
                },
                {
                  "startMs": "1793966400000",
                  "endMs": "1793969040000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793969040000",
                  "endMs": "1793970000000",
                  "slate": true
                },
                {
                  "startMs": "1793970000000",
                  "endMs": "1793971320000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1793971320000",
                  "endMs": "1793972640000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1793972640000",
                  "endMs": "1793973600000",
                  "slate": true
                },
                {
                  "startMs": "1793973600000",
                  "endMs": "1793976240000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1793976240000",
                  "endMs": "1793977200000",
                  "slate": true
                },
                {
                  "startMs": "1793977200000",
                  "endMs": "1793978520000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1793978520000",
                  "endMs": "1793979840000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1793979840000",
                  "endMs": "1793980800000",
                  "slate": true
                },
                {
                  "startMs": "1793980800000",
                  "endMs": "1793983440000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1793983440000",
                  "endMs": "1793984400000",
                  "slate": true
                },
                {
                  "startMs": "1793984400000",
                  "endMs": "1793987040000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1793987040000",
                  "endMs": "1793988000000",
                  "slate": true
                },
                {
                  "startMs": "1793988000000",
                  "endMs": "1793990640000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1793990640000",
                  "endMs": "1793991600000",
                  "slate": true
                },
                {
                  "startMs": "1793991600000",
                  "endMs": "1793994240000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1793994240000",
                  "endMs": "1793995200000",
                  "slate": true
                },
                {
                  "startMs": "1793995200000",
                  "endMs": "1793997840000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1793997840000",
                  "endMs": "1793998800000",
                  "slate": true
                },
                {
                  "startMs": "1793998800000",
                  "endMs": "1794001440000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1794001440000",
                  "endMs": "1794002400000",
                  "slate": true
                },
                {
                  "startMs": "1794002400000",
                  "endMs": "1794005040000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1794005040000",
                  "endMs": "1794006000000",
                  "slate": true
                },
                {
                  "startMs": "1794006000000",
                  "endMs": "1794008640000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1794008640000",
                  "endMs": "1794009600000",
                  "slate": true
                },
                {
                  "startMs": "1794009600000",
                  "endMs": "1794012240000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1794012240000",
                  "endMs": "1794013200000",
                  "slate": true
                },
                {
                  "startMs": "1794013200000",
                  "endMs": "1794015840000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1794015840000",
                  "endMs": "1794016800000",
                  "slate": true
                },
                {
                  "startMs": "1794016800000",
                  "endMs": "1794019440000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1794019440000",
                  "endMs": "1794020400000",
                  "slate": true
                },
                {
                  "startMs": "1794020400000",
                  "endMs": "1794023040000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794023040000",
                  "endMs": "1794024000000",
                  "slate": true
                },
                {
                  "startMs": "1794024000000",
                  "endMs": "1794026640000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1794026640000",
                  "endMs": "1794027600000",
                  "slate": true
                },
                {
                  "startMs": "1794027600000",
                  "endMs": "1794028920000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794028920000",
                  "endMs": "1794030240000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794030240000",
                  "endMs": "1794031200000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1793944800000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793946120000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1793947439999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1793947440000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793947920000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793948399999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793973600000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793974920000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1793976239999",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1793987040000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ]
                },
                {
                  "t": "1793987520000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ]
                },
                {
                  "t": "1793987999999",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ]
                },
                {
                  "t": "1794002400000",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794003720000",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794005039999",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794030240000",
                  "k": 2,
                  "blockIndex": 50,
                  "nextIndexes": []
                },
                {
                  "t": "1794030720000",
                  "k": 2,
                  "blockIndex": 50,
                  "nextIndexes": []
                },
                {
                  "t": "1794031199999",
                  "k": 2,
                  "blockIndex": 50,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1793944799999",
                "1794031200000"
              ]
            },
            {
              "name": "aligned, first day of the next pass",
              "note": "d = 0, p = 1, on a grid. [L = 5700 min, Lr = 5700 min, P = 4, k = 4, p = 1, d = 0, startRun = 0/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20764",
              "plan": {
                "passes": true,
                "length": "342000000",
                "rung": "342000000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "4",
                "pass": "1",
                "day": "0",
                "pos": "0",
                "startRun": 0,
                "passSeed": {
                  "dec": "1692229874882230789",
                  "hex": "177c021afaa8ba05",
                  "hi": "177c021a",
                  "lo": "faa8ba05"
                }
              },
              "blocks": [
                {
                  "startMs": "1794031200000",
                  "endMs": "1794038880000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1794038880000",
                  "endMs": "1794040200000",
                  "slate": true
                },
                {
                  "startMs": "1794040200000",
                  "endMs": "1794040620000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794040620000",
                  "endMs": "1794042000000",
                  "slate": true
                },
                {
                  "startMs": "1794042000000",
                  "endMs": "1794048660000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1794048660000",
                  "endMs": "1794049200000",
                  "slate": true
                },
                {
                  "startMs": "1794049200000",
                  "endMs": "1794054480000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794054480000",
                  "endMs": "1794054600000",
                  "slate": true
                },
                {
                  "startMs": "1794054600000",
                  "endMs": "1794055020000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794055020000",
                  "endMs": "1794056400000",
                  "slate": true
                },
                {
                  "startMs": "1794056400000",
                  "endMs": "1794062820000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1794062820000",
                  "endMs": "1794063600000",
                  "slate": true
                },
                {
                  "startMs": "1794063600000",
                  "endMs": "1794064280000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794064280000",
                  "endMs": "1794065400000",
                  "slate": true
                },
                {
                  "startMs": "1794065400000",
                  "endMs": "1794071640000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1794071640000",
                  "endMs": "1794072600000",
                  "slate": true
                },
                {
                  "startMs": "1794072600000",
                  "endMs": "1794073920000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1794073920000",
                  "endMs": "1794075240000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1794075240000",
                  "endMs": "1794076200000",
                  "slate": true
                },
                {
                  "startMs": "1794076200000",
                  "endMs": "1794078840000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794078840000",
                  "endMs": "1794079800000",
                  "slate": true
                },
                {
                  "startMs": "1794079800000",
                  "endMs": "1794081180000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1794081180000",
                  "endMs": "1794082560000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1794082560000",
                  "endMs": "1794083400000",
                  "slate": true
                },
                {
                  "startMs": "1794083400000",
                  "endMs": "1794083800000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1794083800000",
                  "endMs": "1794085200000",
                  "slate": true
                },
                {
                  "startMs": "1794085200000",
                  "endMs": "1794090780000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794090780000",
                  "endMs": "1794092400000",
                  "slate": true
                },
                {
                  "startMs": "1794092400000",
                  "endMs": "1794098160000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1794098160000",
                  "endMs": "1794099600000",
                  "slate": true
                },
                {
                  "startMs": "1794099600000",
                  "endMs": "1794105720000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1794105720000",
                  "endMs": "1794106800000",
                  "slate": true
                },
                {
                  "startMs": "1794106800000",
                  "endMs": "1794114060000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1794114060000",
                  "endMs": "1794115800000",
                  "slate": true
                },
                {
                  "startMs": "1794115800000",
                  "endMs": "1794117120000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794117120000",
                  "endMs": "1794117600000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1794031200000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794035040000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3840000"
                },
                {
                  "t": "1794038879999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "7679999"
                },
                {
                  "t": "1794038880000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1794039540000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1794040199999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1794063600000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794063940000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "340000"
                },
                {
                  "t": "1794064279999",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "679999"
                },
                {
                  "t": "1794075240000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ]
                },
                {
                  "t": "1794075720000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ]
                },
                {
                  "t": "1794076199999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ]
                },
                {
                  "t": "1794083400000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794083600000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "200000"
                },
                {
                  "t": "1794083799999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "399999"
                },
                {
                  "t": "1794117120000",
                  "k": 2,
                  "blockIndex": 35,
                  "nextIndexes": []
                },
                {
                  "t": "1794117360000",
                  "k": 2,
                  "blockIndex": 35,
                  "nextIndexes": []
                },
                {
                  "t": "1794117599999",
                  "k": 2,
                  "blockIndex": 35,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1794031199999",
                "1794117600000"
              ]
            },
            {
              "name": "off the grid, a pool change moves P",
              "note": "The weight-3 series B is gone: L and P are smaller, so the same day n starts elsewhere. [L = 3087 min, Lr = 3087 min, P = 3, k = 9, p = 3, d = 0, startRun = 0/49]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20769",
              "plan": {
                "passes": true,
                "length": "185220000",
                "rung": "185220000",
                "m": "3",
                "step": "1",
                "periodEpochs": "3",
                "k": "9",
                "pass": "3",
                "day": "0",
                "pos": "0",
                "startRun": 0,
                "passSeed": {
                  "dec": "601119540013440534",
                  "hex": "08579b096a0c1e16",
                  "hi": "08579b09",
                  "lo": "6a0c1e16"
                }
              },
              "blocks": [
                {
                  "startMs": "1794463200000",
                  "endMs": "1794464520000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1794464520000",
                  "endMs": "1794465840000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1794465840000",
                  "endMs": "1794472500000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1794472500000",
                  "endMs": "1794477900000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1794477900000",
                  "endMs": "1794483180000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794483180000",
                  "endMs": "1794484040000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1794484040000",
                  "endMs": "1794489620000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794489620000",
                  "endMs": "1794490020000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1794490020000",
                  "endMs": "1794495060000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794495060000",
                  "endMs": "1794500880000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1794500880000",
                  "endMs": "1794501300000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794501300000",
                  "endMs": "1794502620000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1794502620000",
                  "endMs": "1794503940000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1794503940000",
                  "endMs": "1794504760000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1794504760000",
                  "endMs": "1794511660000",
                  "itemId": "00000000000000f2000000000000000a"
                },
                {
                  "startMs": "1794511660000",
                  "endMs": "1794513040000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1794513040000",
                  "endMs": "1794514420000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1794514420000",
                  "endMs": "1794514840000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794514840000",
                  "endMs": "1794520120000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794520120000",
                  "endMs": "1794520660000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1794520660000",
                  "endMs": "1794527080000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1794527080000",
                  "endMs": "1794528400000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794528400000",
                  "endMs": "1794529720000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1794529720000",
                  "endMs": "1794535480000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1794535480000",
                  "endMs": "1794541420000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1794541420000",
                  "endMs": "1794549100000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1794549100000",
                  "endMs": "1794549520000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794549520000",
                  "endMs": "1794549600000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1794463200000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794463860000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1794464519999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1794464520000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794465180000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1794465839999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1794495060000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794497970000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "2910000"
                },
                {
                  "t": "1794500879999",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "5819999"
                },
                {
                  "t": "1794504760000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794508210000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "3450000"
                },
                {
                  "t": "1794511659999",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "6899999"
                },
                {
                  "t": "1794514840000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794517480000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "2640000"
                },
                {
                  "t": "1794520119999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "5279999"
                },
                {
                  "t": "1794549520000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": []
                },
                {
                  "t": "1794549560000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": []
                },
                {
                  "t": "1794549599999",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1794463199999",
                "1794549600000"
              ]
            },
            {
              "name": "off the grid, the same day with the full pool",
              "note": "The same n as the case before, with B back. [L = 4407 min, Lr = 4407 min, P = 4, k = 9, p = 2, d = 1, startRun = 23/79]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000001": 2,
                  "000000000000005e0000000000000002": 3,
                  "00000000000000f20000000000000001": 3,
                  "00000000000000f20000000000000002": 2,
                  "00000000000000f30000000000000001": 2
                },
                "franchises": {
                  "00000000000000f10000000000000001": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000002": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000003": "000000000000c0110000000000000001",
                  "00000000000000f10000000000000004": "000000000000c0110000000000000001"
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20769",
              "plan": {
                "passes": true,
                "length": "264420000",
                "rung": "264420000",
                "m": "4",
                "step": "1",
                "periodEpochs": "4",
                "k": "9",
                "pass": "2",
                "day": "1",
                "pos": "86400000",
                "startRun": 23,
                "passSeed": {
                  "dec": "4457159913827836817",
                  "hex": "3ddb03539ad1a391",
                  "hi": "3ddb0353",
                  "lo": "9ad1a391"
                }
              },
              "blocks": [
                {
                  "startMs": "1794463200000",
                  "endMs": "1794468780000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794468780000",
                  "endMs": "1794469180000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1794469180000",
                  "endMs": "1794471820000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1794471820000",
                  "endMs": "1794477220000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1794477220000",
                  "endMs": "1794482260000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794482260000",
                  "endMs": "1794482324000",
                  "break": true
                },
                {
                  "startMs": "1794482324000",
                  "endMs": "1794484964000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1794484964000",
                  "endMs": "1794490904000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1794490904000",
                  "endMs": "1794492224000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1794492224000",
                  "endMs": "1794493544000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1794493544000",
                  "endMs": "1794499304000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1794499304000",
                  "endMs": "1794499368000",
                  "break": true
                },
                {
                  "startMs": "1794499368000",
                  "endMs": "1794505488000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1794505488000",
                  "endMs": "1794510768000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794510768000",
                  "endMs": "1794512148000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1794512148000",
                  "endMs": "1794513528000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1794513528000",
                  "endMs": "1794516168000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1794516168000",
                  "endMs": "1794516232000",
                  "break": true
                },
                {
                  "startMs": "1794516232000",
                  "endMs": "1794518092000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1794518092000",
                  "endMs": "1794519952000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1794519952000",
                  "endMs": "1794521272000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794521272000",
                  "endMs": "1794522592000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1794522592000",
                  "endMs": "1794523972000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1794523972000",
                  "endMs": "1794525352000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1794525352000",
                  "endMs": "1794527992000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1794527992000",
                  "endMs": "1794529852000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1794529852000",
                  "endMs": "1794531712000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1794531712000",
                  "endMs": "1794531776000",
                  "break": true
                },
                {
                  "startMs": "1794531776000",
                  "endMs": "1794533096000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794533096000",
                  "endMs": "1794534416000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794534416000",
                  "endMs": "1794535796000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1794535796000",
                  "endMs": "1794537176000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1794537176000",
                  "endMs": "1794539816000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1794539816000",
                  "endMs": "1794546896000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1794546896000",
                  "endMs": "1794548216000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1794548216000",
                  "endMs": "1794549536000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1794549536000",
                  "endMs": "1794549600000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1794463200000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794465990000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2790000"
                },
                {
                  "t": "1794468779999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "5579999"
                },
                {
                  "t": "1794468780000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794468980000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "200000"
                },
                {
                  "t": "1794469179999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "399999"
                },
                {
                  "t": "1794499368000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794502428000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "3060000"
                },
                {
                  "t": "1794505487999",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "6119999"
                },
                {
                  "t": "1794516232000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794517162000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1794518091999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1794525352000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794526672000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794527991999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794549536000",
                  "k": 2,
                  "blockIndex": 36,
                  "nextIndexes": []
                },
                {
                  "t": "1794549568000",
                  "k": 2,
                  "blockIndex": 36,
                  "nextIndexes": []
                },
                {
                  "t": "1794549599999",
                  "k": 2,
                  "blockIndex": 36,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1794463199999",
                "1794549600000"
              ]
            },
            {
              "name": "off the grid, a weight-2 odd series: no pair across a copy",
              "note": "Seven 20-minute episodes pair as 3 pairs and a single; the run list is repeated twice, so the single is followed by the first pair, never paired with it. [L = 2497 min, Lr = 2497 min, P = 2, k = 40, p = 20, d = 0, startRun = 0/30]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "000000000000005e0000000000000007": 2
                }
              },
              "items": [
                {
                  "id": "00000000000000770000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-01-01",
                  "seriesId": "000000000000005e0000000000000007",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000770000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-01-02",
                  "seriesId": "000000000000005e0000000000000007",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000770000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-01-03",
                  "seriesId": "000000000000005e0000000000000007",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000770000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-01-04",
                  "seriesId": "000000000000005e0000000000000007",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000770000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-01-05",
                  "seriesId": "000000000000005e0000000000000007",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000770000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-01-06",
                  "seriesId": "000000000000005e0000000000000007",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000770000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-01-07",
                  "seriesId": "000000000000005e0000000000000007",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000780000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000780000000000000002",
                  "kind": "movie",
                  "runtimeMs": "6060000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000780000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5220000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000780000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000780000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000780000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000780000000000000007",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000780000000000000008",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000780000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5460000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "0000000000000078000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "0000000000000078000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "5100000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "0000000000000078000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "0000000000000078000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "6360000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "0000000000000078000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "6720000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "0000000000000078000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "5340000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000780000000000000010",
                  "kind": "movie",
                  "runtimeMs": "6000000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000780000000000000011",
                  "kind": "movie",
                  "runtimeMs": "5640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000780000000000000012",
                  "kind": "movie",
                  "runtimeMs": "6480000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000780000000000000013",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000780000000000000014",
                  "kind": "movie",
                  "runtimeMs": "6180000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000780000000000000015",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000780000000000000016",
                  "kind": "movie",
                  "runtimeMs": "5880000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                }
              ],
              "n": "20800",
              "plan": {
                "passes": true,
                "length": "149820000",
                "rung": "149820000",
                "m": "2",
                "step": "1",
                "periodEpochs": "2",
                "k": "40",
                "pass": "20",
                "day": "0",
                "pos": "0",
                "startRun": 0,
                "passSeed": {
                  "dec": "13575993788378982395",
                  "hex": "bc679e6bfd3d27fb",
                  "hi": "bc679e6b",
                  "lo": "fd3d27fb"
                }
              },
              "blocks": [
                {
                  "startMs": "1797141600000",
                  "endMs": "1797146820000",
                  "itemId": "00000000000000780000000000000003"
                },
                {
                  "startMs": "1797146820000",
                  "endMs": "1797152460000",
                  "itemId": "00000000000000780000000000000011"
                },
                {
                  "startMs": "1797152460000",
                  "endMs": "1797153067000",
                  "break": true
                },
                {
                  "startMs": "1797153067000",
                  "endMs": "1797154267000",
                  "itemId": "00000000000000770000000000000007"
                },
                {
                  "startMs": "1797154267000",
                  "endMs": "1797160927000",
                  "itemId": "00000000000000780000000000000015"
                },
                {
                  "startMs": "1797160927000",
                  "endMs": "1797161534000",
                  "break": true
                },
                {
                  "startMs": "1797161534000",
                  "endMs": "1797167594000",
                  "itemId": "00000000000000780000000000000002"
                },
                {
                  "startMs": "1797167594000",
                  "endMs": "1797174074000",
                  "itemId": "00000000000000780000000000000012"
                },
                {
                  "startMs": "1797174074000",
                  "endMs": "1797174681000",
                  "break": true
                },
                {
                  "startMs": "1797174681000",
                  "endMs": "1797175881000",
                  "itemId": "00000000000000770000000000000001"
                },
                {
                  "startMs": "1797175881000",
                  "endMs": "1797177081000",
                  "itemId": "00000000000000770000000000000002"
                },
                {
                  "startMs": "1797177081000",
                  "endMs": "1797183321000",
                  "itemId": "00000000000000780000000000000008"
                },
                {
                  "startMs": "1797183321000",
                  "endMs": "1797183928000",
                  "break": true
                },
                {
                  "startMs": "1797183928000",
                  "endMs": "1797190288000",
                  "itemId": "0000000000000078000000000000000d"
                },
                {
                  "startMs": "1797190288000",
                  "endMs": "1797196108000",
                  "itemId": "0000000000000078000000000000000c"
                },
                {
                  "startMs": "1797196108000",
                  "endMs": "1797196715000",
                  "break": true
                },
                {
                  "startMs": "1797196715000",
                  "endMs": "1797202295000",
                  "itemId": "00000000000000780000000000000005"
                },
                {
                  "startMs": "1797202295000",
                  "endMs": "1797203495000",
                  "itemId": "00000000000000770000000000000003"
                },
                {
                  "startMs": "1797203495000",
                  "endMs": "1797204695000",
                  "itemId": "00000000000000770000000000000004"
                },
                {
                  "startMs": "1797204695000",
                  "endMs": "1797205302000",
                  "break": true
                },
                {
                  "startMs": "1797205302000",
                  "endMs": "1797211002000",
                  "itemId": "00000000000000780000000000000001"
                },
                {
                  "startMs": "1797211002000",
                  "endMs": "1797217182000",
                  "itemId": "00000000000000780000000000000014"
                },
                {
                  "startMs": "1797217182000",
                  "endMs": "1797217789000",
                  "break": true
                },
                {
                  "startMs": "1797217789000",
                  "endMs": "1797218989000",
                  "itemId": "00000000000000770000000000000005"
                },
                {
                  "startMs": "1797218989000",
                  "endMs": "1797220189000",
                  "itemId": "00000000000000770000000000000006"
                },
                {
                  "startMs": "1797220189000",
                  "endMs": "1797227389000",
                  "itemId": "0000000000000078000000000000000a"
                },
                {
                  "startMs": "1797227389000",
                  "endMs": "1797228000000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1797141600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797144210000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2610000"
                },
                {
                  "t": "1797146819999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "5219999"
                },
                {
                  "t": "1797146820000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797149640000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "2820000"
                },
                {
                  "t": "1797152459999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "5639999"
                },
                {
                  "t": "1797174681000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797175281000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "600000"
                },
                {
                  "t": "1797175880999",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "1199999"
                },
                {
                  "t": "1797183928000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797187108000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "3180000"
                },
                {
                  "t": "1797190287999",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "6359999"
                },
                {
                  "t": "1797203495000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797204095000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "600000"
                },
                {
                  "t": "1797204694999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "1199999"
                },
                {
                  "t": "1797227389000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": []
                },
                {
                  "t": "1797227694500",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": []
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1797141599999",
                "1797228000000"
              ]
            },
            {
              "name": "threshold: L is exactly 1.5 epochs (format 5 layout)",
              "note": "L = 36 h = 1.5 * epochMs: not above the threshold, so the version 5 layout, a day of its own order. [format 5 layout, L = 2160 min]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000000900000000000000001",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000900000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000900000000000000003",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000900000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000900000000000000005",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000900000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000008",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000009",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "0000000000000090000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "0000000000000090000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "0000000000000090000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "0000000000000090000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "0000000000000090000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "0000000000000090000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000010",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000011",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000012",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": false,
                "length": "129600000"
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796371200000",
                  "itemId": "0000000000000090000000000000000b"
                },
                {
                  "startMs": "1796371200000",
                  "endMs": "1796378400000",
                  "itemId": "00000000000000900000000000000001"
                },
                {
                  "startMs": "1796378400000",
                  "endMs": "1796385600000",
                  "itemId": "0000000000000090000000000000000c"
                },
                {
                  "startMs": "1796385600000",
                  "endMs": "1796392800000",
                  "itemId": "00000000000000900000000000000003"
                },
                {
                  "startMs": "1796392800000",
                  "endMs": "1796400000000",
                  "itemId": "00000000000000900000000000000008"
                },
                {
                  "startMs": "1796400000000",
                  "endMs": "1796407200000",
                  "itemId": "00000000000000900000000000000010"
                },
                {
                  "startMs": "1796407200000",
                  "endMs": "1796414400000",
                  "itemId": "0000000000000090000000000000000e"
                },
                {
                  "startMs": "1796414400000",
                  "endMs": "1796421600000",
                  "itemId": "00000000000000900000000000000002"
                },
                {
                  "startMs": "1796421600000",
                  "endMs": "1796428800000",
                  "itemId": "00000000000000900000000000000009"
                },
                {
                  "startMs": "1796428800000",
                  "endMs": "1796436000000",
                  "itemId": "00000000000000900000000000000004"
                },
                {
                  "startMs": "1796436000000",
                  "endMs": "1796443200000",
                  "itemId": "00000000000000900000000000000005"
                },
                {
                  "startMs": "1796443200000",
                  "endMs": "1796450400000",
                  "itemId": "00000000000000900000000000000006"
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796367600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796371199999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796371200000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796374800000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796378399999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796392800000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796396400000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796399999999",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796407200000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796410800000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796414399999",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796421600000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796425200000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796428799999",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796443200000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1796446800000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "7199999"
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "threshold: L is 1 ms over 1.5 epochs (passes)",
              "note": "One film is 1 ms longer: L > 1.5 * epochMs, so passes. [L = 2160 min, Lr = 2160 min, P = 2, k = 31, p = 15, d = 1, startRun = 11/18]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000000900000000000000001",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000900000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000900000000000000003",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000900000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000900000000000000005",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000900000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000008",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000009",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "0000000000000090000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "0000000000000090000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "0000000000000090000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "0000000000000090000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "0000000000000090000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "0000000000000090000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000010",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000011",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000012",
                  "kind": "movie",
                  "runtimeMs": "7200001",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": true,
                "length": "129600001",
                "rung": "129600001",
                "m": "2",
                "step": "1",
                "periodEpochs": "2",
                "k": "31",
                "pass": "15",
                "day": "1",
                "pos": "86400000",
                "startRun": 11,
                "passSeed": {
                  "dec": "1500032912768048223",
                  "hex": "14d12ffc94ef1c5f",
                  "hi": "14d12ffc",
                  "lo": "94ef1c5f"
                }
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796371200000",
                  "itemId": "00000000000000900000000000000003"
                },
                {
                  "startMs": "1796371200000",
                  "endMs": "1796378400000",
                  "itemId": "00000000000000900000000000000010"
                },
                {
                  "startMs": "1796378400000",
                  "endMs": "1796385600000",
                  "itemId": "00000000000000900000000000000004"
                },
                {
                  "startMs": "1796385600000",
                  "endMs": "1796392800000",
                  "itemId": "0000000000000090000000000000000c"
                },
                {
                  "startMs": "1796392800000",
                  "endMs": "1796400000000",
                  "itemId": "00000000000000900000000000000011"
                },
                {
                  "startMs": "1796400000000",
                  "endMs": "1796407200000",
                  "itemId": "0000000000000090000000000000000b"
                },
                {
                  "startMs": "1796407200000",
                  "endMs": "1796414400000",
                  "itemId": "0000000000000090000000000000000e"
                },
                {
                  "startMs": "1796414400000",
                  "endMs": "1796421600000",
                  "itemId": "00000000000000900000000000000002"
                },
                {
                  "startMs": "1796421600000",
                  "endMs": "1796428800000",
                  "itemId": "00000000000000900000000000000001"
                },
                {
                  "startMs": "1796428800000",
                  "endMs": "1796436000000",
                  "itemId": "00000000000000900000000000000009"
                },
                {
                  "startMs": "1796436000000",
                  "endMs": "1796443200000",
                  "itemId": "0000000000000090000000000000000f"
                },
                {
                  "startMs": "1796443200000",
                  "endMs": "1796450400000",
                  "itemId": "0000000000000090000000000000000d"
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796367600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796371199999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796371200000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796374800000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796378399999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796392800000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796396400000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796399999999",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796407200000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796410800000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796414399999",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796421600000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796425200000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796428799999",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796443200000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1796446800000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "7199999"
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "threshold: aligned, 36 h of slots (format 5 layout)",
              "note": "Aligned: slots, not runtimes, add up to L. [format 5 layout, L = 2160 min]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000000900000000000000001",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000900000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000900000000000000003",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000900000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000900000000000000005",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000900000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000008",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000009",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "0000000000000090000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "0000000000000090000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "0000000000000090000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "0000000000000090000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "0000000000000090000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "0000000000000090000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000010",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000011",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000012",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": false,
                "length": "129600000"
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796371200000",
                  "itemId": "0000000000000090000000000000000a"
                },
                {
                  "startMs": "1796371200000",
                  "endMs": "1796378400000",
                  "itemId": "00000000000000900000000000000001"
                },
                {
                  "startMs": "1796378400000",
                  "endMs": "1796385600000",
                  "itemId": "0000000000000090000000000000000b"
                },
                {
                  "startMs": "1796385600000",
                  "endMs": "1796392800000",
                  "itemId": "00000000000000900000000000000007"
                },
                {
                  "startMs": "1796392800000",
                  "endMs": "1796400000000",
                  "itemId": "00000000000000900000000000000008"
                },
                {
                  "startMs": "1796400000000",
                  "endMs": "1796407200000",
                  "itemId": "00000000000000900000000000000009"
                },
                {
                  "startMs": "1796407200000",
                  "endMs": "1796414400000",
                  "itemId": "0000000000000090000000000000000e"
                },
                {
                  "startMs": "1796414400000",
                  "endMs": "1796421600000",
                  "itemId": "00000000000000900000000000000005"
                },
                {
                  "startMs": "1796421600000",
                  "endMs": "1796428800000",
                  "itemId": "00000000000000900000000000000010"
                },
                {
                  "startMs": "1796428800000",
                  "endMs": "1796436000000",
                  "itemId": "00000000000000900000000000000006"
                },
                {
                  "startMs": "1796436000000",
                  "endMs": "1796443200000",
                  "itemId": "00000000000000900000000000000003"
                },
                {
                  "startMs": "1796443200000",
                  "endMs": "1796450400000",
                  "itemId": "00000000000000900000000000000004"
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796367600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796371199999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796371200000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796374800000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796378399999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796392800000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796396400000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796399999999",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796407200000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796410800000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796414399999",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796421600000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796425200000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796428799999",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796443200000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1796446800000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "7199999"
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "threshold: aligned, 30 min over (passes)",
              "note": "One extra 25-minute film, one 30-minute slot over 36 h. [L = 2190 min, Lr = 2190 min, P = 2, k = 31, p = 15, d = 1, startRun = 12/19]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000000900000000000000001",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000900000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000900000000000000003",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000900000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000900000000000000005",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000900000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000008",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000009",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "0000000000000090000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "0000000000000090000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "0000000000000090000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "0000000000000090000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "0000000000000090000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "0000000000000090000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000900000000000000010",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000900000000000000011",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000900000000000000012",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000910000000000000063",
                  "kind": "movie",
                  "runtimeMs": "1500000",
                  "createdAtMs": "-1000000000000"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": true,
                "length": "131400000",
                "rung": "131400000",
                "m": "2",
                "step": "1",
                "periodEpochs": "2",
                "k": "31",
                "pass": "15",
                "day": "1",
                "pos": "86400000",
                "startRun": 12,
                "passSeed": {
                  "dec": "7288576262424695018",
                  "hex": "6526397e802b10ea",
                  "hi": "6526397e",
                  "lo": "802b10ea"
                }
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796371200000",
                  "itemId": "0000000000000090000000000000000c"
                },
                {
                  "startMs": "1796371200000",
                  "endMs": "1796378400000",
                  "itemId": "0000000000000090000000000000000f"
                },
                {
                  "startMs": "1796378400000",
                  "endMs": "1796385600000",
                  "itemId": "0000000000000090000000000000000d"
                },
                {
                  "startMs": "1796385600000",
                  "endMs": "1796392800000",
                  "itemId": "00000000000000900000000000000006"
                },
                {
                  "startMs": "1796392800000",
                  "endMs": "1796400000000",
                  "itemId": "00000000000000900000000000000008"
                },
                {
                  "startMs": "1796400000000",
                  "endMs": "1796407200000",
                  "itemId": "00000000000000900000000000000007"
                },
                {
                  "startMs": "1796407200000",
                  "endMs": "1796414400000",
                  "itemId": "00000000000000900000000000000009"
                },
                {
                  "startMs": "1796414400000",
                  "endMs": "1796421600000",
                  "itemId": "00000000000000900000000000000011"
                },
                {
                  "startMs": "1796421600000",
                  "endMs": "1796428800000",
                  "itemId": "00000000000000900000000000000003"
                },
                {
                  "startMs": "1796428800000",
                  "endMs": "1796436000000",
                  "itemId": "0000000000000090000000000000000b"
                },
                {
                  "startMs": "1796436000000",
                  "endMs": "1796443200000",
                  "itemId": "00000000000000900000000000000002"
                },
                {
                  "startMs": "1796443200000",
                  "endMs": "1796450400000",
                  "itemId": "00000000000000900000000000000004"
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796367600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796371199999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796371200000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796374800000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796378399999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796392800000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796396400000",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796399999999",
                  "k": 2,
                  "blockIndex": 4,
                  "nextIndexes": [
                    5,
                    6
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796407200000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796410800000",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796414399999",
                  "k": 2,
                  "blockIndex": 6,
                  "nextIndexes": [
                    7,
                    8
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796421600000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796425200000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796428799999",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "7199999"
                },
                {
                  "t": "1796443200000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1796446800000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "3600000"
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [],
                  "offsetMs": "7199999"
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "off the grid, a capped series at its cap (day 20800)",
              "note": "The 45-minute series is trimmed to 26 of 40 episodes (19.5 h) by a 20 h cap; the rung counts it at 20 h, so Lr is 48.25 h while L is 47.75 h: m = 3 where plain L gives 2. [L = 2865 min, Lr = 2895 min, P = 3, k = 40, p = 13, d = 1, startRun = 25/55]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "keeps": {
                  "000000000000005e0000000000000005": "72000000"
                }
              },
              "items": [
                {
                  "id": "00000000000000ca0000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-01",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000ca0000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-02",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000ca0000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-03",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000ca0000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-04",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000ca0000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-05",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000ca0000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-06",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000ca0000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-07",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000ca0000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-08",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000ca0000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-09",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000ca000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-10",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000ca000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-11",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000ca000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-12",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000ca000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-13",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000ca000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-14",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000ca000000000000000f",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-15",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 15
                },
                {
                  "id": "00000000000000ca0000000000000010",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-16",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 16
                },
                {
                  "id": "00000000000000ca0000000000000011",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-17",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 17
                },
                {
                  "id": "00000000000000ca0000000000000012",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-18",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 18
                },
                {
                  "id": "00000000000000ca0000000000000013",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-19",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 19
                },
                {
                  "id": "00000000000000ca0000000000000014",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-20",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 20
                },
                {
                  "id": "00000000000000ca0000000000000015",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-21",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 21
                },
                {
                  "id": "00000000000000ca0000000000000016",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-22",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 22
                },
                {
                  "id": "00000000000000ca0000000000000017",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-23",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 23
                },
                {
                  "id": "00000000000000ca0000000000000018",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-24",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 24
                },
                {
                  "id": "00000000000000ca0000000000000019",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-25",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 25
                },
                {
                  "id": "00000000000000ca000000000000001a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-26",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 26
                },
                {
                  "id": "00000000000000ca000000000000001b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-27",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 27
                },
                {
                  "id": "00000000000000ca000000000000001c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-28",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 28
                },
                {
                  "id": "00000000000000ca000000000000001d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-01",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 29
                },
                {
                  "id": "00000000000000ca000000000000001e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-02",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 30
                },
                {
                  "id": "00000000000000ca000000000000001f",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-03",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 31
                },
                {
                  "id": "00000000000000ca0000000000000020",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-04",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 32
                },
                {
                  "id": "00000000000000ca0000000000000021",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-05",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 33
                },
                {
                  "id": "00000000000000ca0000000000000022",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-06",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 34
                },
                {
                  "id": "00000000000000ca0000000000000023",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-07",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 35
                },
                {
                  "id": "00000000000000ca0000000000000024",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-08",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 36
                },
                {
                  "id": "00000000000000ca0000000000000025",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-09",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 37
                },
                {
                  "id": "00000000000000ca0000000000000026",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-10",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 38
                },
                {
                  "id": "00000000000000ca0000000000000027",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-11",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 39
                },
                {
                  "id": "00000000000000ca0000000000000028",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-12",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 40
                },
                {
                  "id": "00000000000000cb0000000000000001",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb0000000000000002",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb0000000000000003",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb0000000000000004",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb0000000000000005",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb0000000000000006",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000007",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb0000000000000008",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb0000000000000009",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000010",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb0000000000000011",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb0000000000000012",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb0000000000000013",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb0000000000000014",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb0000000000000015",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb0000000000000016",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb0000000000000017",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb0000000000000018",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000019",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb000000000000001a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb000000000000001b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb000000000000001c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb000000000000001d",
                  "kind": "movie",
                  "runtimeMs": "900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                }
              ],
              "n": "20800",
              "plan": {
                "passes": true,
                "length": "171900000",
                "rung": "173700000",
                "m": "3",
                "step": "1",
                "periodEpochs": "3",
                "k": "40",
                "pass": "13",
                "day": "1",
                "pos": "86400000",
                "startRun": 25,
                "passSeed": {
                  "dec": "9223009230178783297",
                  "hex": "7ffeb6077cf49041",
                  "hi": "7ffeb607",
                  "lo": "7cf49041"
                }
              },
              "blocks": [
                {
                  "startMs": "1797141600000",
                  "endMs": "1797145200000",
                  "itemId": "00000000000000cb000000000000001b"
                },
                {
                  "startMs": "1797145200000",
                  "endMs": "1797148800000",
                  "itemId": "00000000000000cb0000000000000014"
                },
                {
                  "startMs": "1797148800000",
                  "endMs": "1797152400000",
                  "itemId": "00000000000000cb0000000000000016"
                },
                {
                  "startMs": "1797152400000",
                  "endMs": "1797156000000",
                  "itemId": "00000000000000cb000000000000000f"
                },
                {
                  "startMs": "1797156000000",
                  "endMs": "1797159600000",
                  "itemId": "00000000000000cb0000000000000001"
                },
                {
                  "startMs": "1797159600000",
                  "endMs": "1797162300000",
                  "itemId": "00000000000000ca0000000000000005"
                },
                {
                  "startMs": "1797162300000",
                  "endMs": "1797165000000",
                  "itemId": "00000000000000ca0000000000000006"
                },
                {
                  "startMs": "1797165000000",
                  "endMs": "1797167700000",
                  "itemId": "00000000000000ca0000000000000007"
                },
                {
                  "startMs": "1797167700000",
                  "endMs": "1797170400000",
                  "itemId": "00000000000000ca0000000000000008"
                },
                {
                  "startMs": "1797170400000",
                  "endMs": "1797173100000",
                  "itemId": "00000000000000ca0000000000000009"
                },
                {
                  "startMs": "1797173100000",
                  "endMs": "1797175800000",
                  "itemId": "00000000000000ca000000000000000a"
                },
                {
                  "startMs": "1797175800000",
                  "endMs": "1797178500000",
                  "itemId": "00000000000000ca000000000000000b"
                },
                {
                  "startMs": "1797178500000",
                  "endMs": "1797181200000",
                  "itemId": "00000000000000ca000000000000000c"
                },
                {
                  "startMs": "1797181200000",
                  "endMs": "1797183900000",
                  "itemId": "00000000000000ca000000000000000d"
                },
                {
                  "startMs": "1797183900000",
                  "endMs": "1797186600000",
                  "itemId": "00000000000000ca000000000000000e"
                },
                {
                  "startMs": "1797186600000",
                  "endMs": "1797189300000",
                  "itemId": "00000000000000ca000000000000000f"
                },
                {
                  "startMs": "1797189300000",
                  "endMs": "1797192000000",
                  "itemId": "00000000000000ca0000000000000010"
                },
                {
                  "startMs": "1797192000000",
                  "endMs": "1797194700000",
                  "itemId": "00000000000000ca0000000000000011"
                },
                {
                  "startMs": "1797194700000",
                  "endMs": "1797197400000",
                  "itemId": "00000000000000ca0000000000000012"
                },
                {
                  "startMs": "1797197400000",
                  "endMs": "1797200100000",
                  "itemId": "00000000000000ca0000000000000013"
                },
                {
                  "startMs": "1797200100000",
                  "endMs": "1797202800000",
                  "itemId": "00000000000000ca0000000000000014"
                },
                {
                  "startMs": "1797202800000",
                  "endMs": "1797205500000",
                  "itemId": "00000000000000ca0000000000000015"
                },
                {
                  "startMs": "1797205500000",
                  "endMs": "1797208200000",
                  "itemId": "00000000000000ca0000000000000016"
                },
                {
                  "startMs": "1797208200000",
                  "endMs": "1797210900000",
                  "itemId": "00000000000000ca0000000000000017"
                },
                {
                  "startMs": "1797210900000",
                  "endMs": "1797213600000",
                  "itemId": "00000000000000ca0000000000000018"
                },
                {
                  "startMs": "1797213600000",
                  "endMs": "1797216300000",
                  "itemId": "00000000000000ca0000000000000019"
                },
                {
                  "startMs": "1797216300000",
                  "endMs": "1797219000000",
                  "itemId": "00000000000000ca000000000000001a"
                },
                {
                  "startMs": "1797219000000",
                  "endMs": "1797221700000",
                  "itemId": "00000000000000ca0000000000000001"
                },
                {
                  "startMs": "1797221700000",
                  "endMs": "1797224400000",
                  "itemId": "00000000000000ca0000000000000002"
                },
                {
                  "startMs": "1797224400000",
                  "endMs": "1797227100000",
                  "itemId": "00000000000000ca0000000000000003"
                },
                {
                  "startMs": "1797227100000",
                  "endMs": "1797228000000",
                  "itemId": "00000000000000cb000000000000001d"
                }
              ],
              "queries": [
                {
                  "t": "1797141600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797143400000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797145199999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797145200000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797147000000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797148799999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797173100000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797174450000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797175799999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797186600000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797187950000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797189299999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797200100000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797201450000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797202799999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797227100000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797227550000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "450000"
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "899999"
                }
              ],
              "errorTimes": [
                "1797141599999",
                "1797228000000"
              ]
            },
            {
              "name": "off the grid, a capped series at its cap (day 20801)",
              "note": "The 45-minute series is trimmed to 26 of 40 episodes (19.5 h) by a 20 h cap; the rung counts it at 20 h, so Lr is 48.25 h while L is 47.75 h: m = 3 where plain L gives 2. [L = 2865 min, Lr = 2895 min, P = 3, k = 41, p = 13, d = 2, startRun = 0/55]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "keeps": {
                  "000000000000005e0000000000000005": "72000000"
                }
              },
              "items": [
                {
                  "id": "00000000000000ca0000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-01",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000ca0000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-02",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000ca0000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-03",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000ca0000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-04",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000ca0000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-05",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000ca0000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-06",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000ca0000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-07",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000ca0000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-08",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000ca0000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-09",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000ca000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-10",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000ca000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-11",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000ca000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-12",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000ca000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-13",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000ca000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-14",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000ca000000000000000f",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-15",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 15
                },
                {
                  "id": "00000000000000ca0000000000000010",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-16",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 16
                },
                {
                  "id": "00000000000000ca0000000000000011",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-17",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 17
                },
                {
                  "id": "00000000000000ca0000000000000012",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-18",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 18
                },
                {
                  "id": "00000000000000ca0000000000000013",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-19",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 19
                },
                {
                  "id": "00000000000000ca0000000000000014",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-20",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 20
                },
                {
                  "id": "00000000000000ca0000000000000015",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-21",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 21
                },
                {
                  "id": "00000000000000ca0000000000000016",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-22",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 22
                },
                {
                  "id": "00000000000000ca0000000000000017",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-23",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 23
                },
                {
                  "id": "00000000000000ca0000000000000018",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-24",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 24
                },
                {
                  "id": "00000000000000ca0000000000000019",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-25",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 25
                },
                {
                  "id": "00000000000000ca000000000000001a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-26",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 26
                },
                {
                  "id": "00000000000000ca000000000000001b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-27",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 27
                },
                {
                  "id": "00000000000000ca000000000000001c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-28",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 28
                },
                {
                  "id": "00000000000000ca000000000000001d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-01",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 29
                },
                {
                  "id": "00000000000000ca000000000000001e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-02",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 30
                },
                {
                  "id": "00000000000000ca000000000000001f",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-03",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 31
                },
                {
                  "id": "00000000000000ca0000000000000020",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-04",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 32
                },
                {
                  "id": "00000000000000ca0000000000000021",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-05",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 33
                },
                {
                  "id": "00000000000000ca0000000000000022",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-06",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 34
                },
                {
                  "id": "00000000000000ca0000000000000023",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-07",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 35
                },
                {
                  "id": "00000000000000ca0000000000000024",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-08",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 36
                },
                {
                  "id": "00000000000000ca0000000000000025",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-09",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 37
                },
                {
                  "id": "00000000000000ca0000000000000026",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-10",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 38
                },
                {
                  "id": "00000000000000ca0000000000000027",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-11",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 39
                },
                {
                  "id": "00000000000000ca0000000000000028",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-12",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 40
                },
                {
                  "id": "00000000000000cb0000000000000001",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb0000000000000002",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb0000000000000003",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb0000000000000004",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb0000000000000005",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb0000000000000006",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000007",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb0000000000000008",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb0000000000000009",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000010",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb0000000000000011",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb0000000000000012",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb0000000000000013",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb0000000000000014",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb0000000000000015",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb0000000000000016",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb0000000000000017",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb0000000000000018",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000019",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb000000000000001a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb000000000000001b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb000000000000001c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb000000000000001d",
                  "kind": "movie",
                  "runtimeMs": "900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                }
              ],
              "n": "20801",
              "plan": {
                "passes": true,
                "length": "171900000",
                "rung": "173700000",
                "m": "3",
                "step": "1",
                "periodEpochs": "3",
                "k": "41",
                "pass": "13",
                "day": "2",
                "pos": "900000",
                "startRun": 0,
                "passSeed": {
                  "dec": "9223009230178783297",
                  "hex": "7ffeb6077cf49041",
                  "hi": "7ffeb607",
                  "lo": "7cf49041"
                }
              },
              "blocks": [
                {
                  "startMs": "1797228000000",
                  "endMs": "1797231600000",
                  "itemId": "00000000000000cb000000000000001a"
                },
                {
                  "startMs": "1797231600000",
                  "endMs": "1797235200000",
                  "itemId": "00000000000000cb0000000000000009"
                },
                {
                  "startMs": "1797235200000",
                  "endMs": "1797238800000",
                  "itemId": "00000000000000cb0000000000000011"
                },
                {
                  "startMs": "1797238800000",
                  "endMs": "1797242400000",
                  "itemId": "00000000000000cb000000000000000e"
                },
                {
                  "startMs": "1797242400000",
                  "endMs": "1797246000000",
                  "itemId": "00000000000000cb000000000000000a"
                },
                {
                  "startMs": "1797246000000",
                  "endMs": "1797249600000",
                  "itemId": "00000000000000cb000000000000001c"
                },
                {
                  "startMs": "1797249600000",
                  "endMs": "1797253200000",
                  "itemId": "00000000000000cb0000000000000013"
                },
                {
                  "startMs": "1797253200000",
                  "endMs": "1797254100000",
                  "itemId": "00000000000000cb000000000000001d"
                },
                {
                  "startMs": "1797254100000",
                  "endMs": "1797257700000",
                  "itemId": "00000000000000cb0000000000000005"
                },
                {
                  "startMs": "1797257700000",
                  "endMs": "1797261300000",
                  "itemId": "00000000000000cb0000000000000003"
                },
                {
                  "startMs": "1797261300000",
                  "endMs": "1797264900000",
                  "itemId": "00000000000000cb0000000000000012"
                },
                {
                  "startMs": "1797264900000",
                  "endMs": "1797268500000",
                  "itemId": "00000000000000cb0000000000000004"
                },
                {
                  "startMs": "1797268500000",
                  "endMs": "1797272100000",
                  "itemId": "00000000000000cb0000000000000008"
                },
                {
                  "startMs": "1797272100000",
                  "endMs": "1797275700000",
                  "itemId": "00000000000000cb0000000000000002"
                },
                {
                  "startMs": "1797275700000",
                  "endMs": "1797279300000",
                  "itemId": "00000000000000cb000000000000000c"
                },
                {
                  "startMs": "1797279300000",
                  "endMs": "1797282900000",
                  "itemId": "00000000000000cb0000000000000007"
                },
                {
                  "startMs": "1797282900000",
                  "endMs": "1797286500000",
                  "itemId": "00000000000000cb0000000000000019"
                },
                {
                  "startMs": "1797286500000",
                  "endMs": "1797290100000",
                  "itemId": "00000000000000cb0000000000000006"
                },
                {
                  "startMs": "1797290100000",
                  "endMs": "1797292800000",
                  "itemId": "00000000000000ca0000000000000004"
                },
                {
                  "startMs": "1797292800000",
                  "endMs": "1797296400000",
                  "itemId": "00000000000000cb0000000000000017"
                },
                {
                  "startMs": "1797296400000",
                  "endMs": "1797300000000",
                  "itemId": "00000000000000cb0000000000000010"
                },
                {
                  "startMs": "1797300000000",
                  "endMs": "1797303600000",
                  "itemId": "00000000000000cb000000000000000b"
                },
                {
                  "startMs": "1797303600000",
                  "endMs": "1797307200000",
                  "itemId": "00000000000000cb0000000000000018"
                },
                {
                  "startMs": "1797307200000",
                  "endMs": "1797310800000",
                  "itemId": "00000000000000cb000000000000000d"
                },
                {
                  "startMs": "1797310800000",
                  "endMs": "1797314400000",
                  "itemId": "00000000000000cb0000000000000015"
                }
              ],
              "queries": [
                {
                  "t": "1797228000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797229800000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797231599999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797231600000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797233400000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797235199999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797254100000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797255900000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797257699999",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797268500000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797270300000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797272099999",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797282900000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797284700000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797286499999",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797310800000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797312600000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797314399999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [],
                  "offsetMs": "3599999"
                }
              ],
              "errorTimes": [
                "1797227999999",
                "1797314400000"
              ]
            },
            {
              "name": "the capped series without its keeps",
              "note": "The same pool with no keeps: the trim window does not apply and L = Lr. [L = 3495 min, Lr = 3495 min, P = 3, k = 40, p = 13, d = 1, startRun = 25/69]",
              "settings": {
                "seed": "5",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000000ca0000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-01",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000ca0000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-02",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000ca0000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-03",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000ca0000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-04",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000ca0000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-05",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000ca0000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-06",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000ca0000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-07",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000ca0000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-08",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000ca0000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-09",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000ca000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-10",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000ca000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-11",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000ca000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-12",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000ca000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-13",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000ca000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-14",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000ca000000000000000f",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-15",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 15
                },
                {
                  "id": "00000000000000ca0000000000000010",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-16",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 16
                },
                {
                  "id": "00000000000000ca0000000000000011",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-17",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 17
                },
                {
                  "id": "00000000000000ca0000000000000012",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-18",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 18
                },
                {
                  "id": "00000000000000ca0000000000000013",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-19",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 19
                },
                {
                  "id": "00000000000000ca0000000000000014",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-20",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 20
                },
                {
                  "id": "00000000000000ca0000000000000015",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-21",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 21
                },
                {
                  "id": "00000000000000ca0000000000000016",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-22",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 22
                },
                {
                  "id": "00000000000000ca0000000000000017",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-23",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 23
                },
                {
                  "id": "00000000000000ca0000000000000018",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-24",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 24
                },
                {
                  "id": "00000000000000ca0000000000000019",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-25",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 25
                },
                {
                  "id": "00000000000000ca000000000000001a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-26",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 26
                },
                {
                  "id": "00000000000000ca000000000000001b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-27",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 27
                },
                {
                  "id": "00000000000000ca000000000000001c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-28",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 28
                },
                {
                  "id": "00000000000000ca000000000000001d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-01",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 29
                },
                {
                  "id": "00000000000000ca000000000000001e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-02",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 30
                },
                {
                  "id": "00000000000000ca000000000000001f",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-03",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 31
                },
                {
                  "id": "00000000000000ca0000000000000020",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-04",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 32
                },
                {
                  "id": "00000000000000ca0000000000000021",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-05",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 33
                },
                {
                  "id": "00000000000000ca0000000000000022",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-06",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 34
                },
                {
                  "id": "00000000000000ca0000000000000023",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-07",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 35
                },
                {
                  "id": "00000000000000ca0000000000000024",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-08",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 36
                },
                {
                  "id": "00000000000000ca0000000000000025",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-09",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 37
                },
                {
                  "id": "00000000000000ca0000000000000026",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-10",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 38
                },
                {
                  "id": "00000000000000ca0000000000000027",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-11",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 39
                },
                {
                  "id": "00000000000000ca0000000000000028",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-01-12",
                  "seriesId": "000000000000005e0000000000000005",
                  "season": 1,
                  "episode": 40
                },
                {
                  "id": "00000000000000cb0000000000000001",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb0000000000000002",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb0000000000000003",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb0000000000000004",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb0000000000000005",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb0000000000000006",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000007",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb0000000000000008",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb0000000000000009",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000010",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb0000000000000011",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb0000000000000012",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb0000000000000013",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb0000000000000014",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cb0000000000000015",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cb0000000000000016",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cb0000000000000017",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cb0000000000000018",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cb0000000000000019",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cb000000000000001a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cb000000000000001b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cb000000000000001c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cb000000000000001d",
                  "kind": "movie",
                  "runtimeMs": "900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                }
              ],
              "n": "20800",
              "plan": {
                "passes": true,
                "length": "209700000",
                "rung": "209700000",
                "m": "3",
                "step": "1",
                "periodEpochs": "3",
                "k": "40",
                "pass": "13",
                "day": "1",
                "pos": "86400000",
                "startRun": 25,
                "passSeed": {
                  "dec": "9223009230178783297",
                  "hex": "7ffeb6077cf49041",
                  "hi": "7ffeb607",
                  "lo": "7cf49041"
                }
              },
              "blocks": [
                {
                  "startMs": "1797141600000",
                  "endMs": "1797145200000",
                  "itemId": "00000000000000cb000000000000001b"
                },
                {
                  "startMs": "1797145200000",
                  "endMs": "1797148800000",
                  "itemId": "00000000000000cb0000000000000014"
                },
                {
                  "startMs": "1797148800000",
                  "endMs": "1797152400000",
                  "itemId": "00000000000000cb0000000000000016"
                },
                {
                  "startMs": "1797152400000",
                  "endMs": "1797156000000",
                  "itemId": "00000000000000cb000000000000000f"
                },
                {
                  "startMs": "1797156000000",
                  "endMs": "1797159600000",
                  "itemId": "00000000000000cb0000000000000001"
                },
                {
                  "startMs": "1797159600000",
                  "endMs": "1797162300000",
                  "itemId": "00000000000000ca0000000000000006"
                },
                {
                  "startMs": "1797162300000",
                  "endMs": "1797165000000",
                  "itemId": "00000000000000ca0000000000000007"
                },
                {
                  "startMs": "1797165000000",
                  "endMs": "1797167700000",
                  "itemId": "00000000000000ca0000000000000008"
                },
                {
                  "startMs": "1797167700000",
                  "endMs": "1797170400000",
                  "itemId": "00000000000000ca0000000000000009"
                },
                {
                  "startMs": "1797170400000",
                  "endMs": "1797173100000",
                  "itemId": "00000000000000ca000000000000000a"
                },
                {
                  "startMs": "1797173100000",
                  "endMs": "1797175800000",
                  "itemId": "00000000000000ca000000000000000b"
                },
                {
                  "startMs": "1797175800000",
                  "endMs": "1797178500000",
                  "itemId": "00000000000000ca000000000000000c"
                },
                {
                  "startMs": "1797178500000",
                  "endMs": "1797181200000",
                  "itemId": "00000000000000ca000000000000000d"
                },
                {
                  "startMs": "1797181200000",
                  "endMs": "1797183900000",
                  "itemId": "00000000000000ca000000000000000e"
                },
                {
                  "startMs": "1797183900000",
                  "endMs": "1797186600000",
                  "itemId": "00000000000000ca000000000000000f"
                },
                {
                  "startMs": "1797186600000",
                  "endMs": "1797189300000",
                  "itemId": "00000000000000ca0000000000000010"
                },
                {
                  "startMs": "1797189300000",
                  "endMs": "1797192000000",
                  "itemId": "00000000000000ca0000000000000011"
                },
                {
                  "startMs": "1797192000000",
                  "endMs": "1797194700000",
                  "itemId": "00000000000000ca0000000000000012"
                },
                {
                  "startMs": "1797194700000",
                  "endMs": "1797197400000",
                  "itemId": "00000000000000ca0000000000000013"
                },
                {
                  "startMs": "1797197400000",
                  "endMs": "1797200100000",
                  "itemId": "00000000000000ca0000000000000014"
                },
                {
                  "startMs": "1797200100000",
                  "endMs": "1797202800000",
                  "itemId": "00000000000000ca0000000000000015"
                },
                {
                  "startMs": "1797202800000",
                  "endMs": "1797205500000",
                  "itemId": "00000000000000ca0000000000000016"
                },
                {
                  "startMs": "1797205500000",
                  "endMs": "1797208200000",
                  "itemId": "00000000000000ca0000000000000017"
                },
                {
                  "startMs": "1797208200000",
                  "endMs": "1797210900000",
                  "itemId": "00000000000000ca0000000000000018"
                },
                {
                  "startMs": "1797210900000",
                  "endMs": "1797213600000",
                  "itemId": "00000000000000ca0000000000000019"
                },
                {
                  "startMs": "1797213600000",
                  "endMs": "1797216300000",
                  "itemId": "00000000000000ca000000000000001a"
                },
                {
                  "startMs": "1797216300000",
                  "endMs": "1797219000000",
                  "itemId": "00000000000000ca000000000000001b"
                },
                {
                  "startMs": "1797219000000",
                  "endMs": "1797221700000",
                  "itemId": "00000000000000ca000000000000001c"
                },
                {
                  "startMs": "1797221700000",
                  "endMs": "1797224400000",
                  "itemId": "00000000000000ca000000000000001d"
                },
                {
                  "startMs": "1797224400000",
                  "endMs": "1797227100000",
                  "itemId": "00000000000000ca000000000000001e"
                },
                {
                  "startMs": "1797227100000",
                  "endMs": "1797228000000",
                  "itemId": "00000000000000cb000000000000001d"
                }
              ],
              "queries": [
                {
                  "t": "1797141600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797143400000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797145199999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797145200000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797147000000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797148799999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797173100000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797174450000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797175799999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797186600000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797187950000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797189299999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797200100000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797201450000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797202799999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797227100000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797227550000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "450000"
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "899999"
                }
              ],
              "errorTimes": [
                "1797141599999",
                "1797228000000"
              ]
            },
            {
              "name": "aligned, a cap below the aligned slots",
              "note": "On a 30-minute grid a 45-minute episode takes a 60-minute slot, so the kept episodes' slots exceed the cap: the rung uses the slots (Lr is never below L). [L = 2580 min, Lr = 2580 min, P = 2, k = 40, p = 20, d = 0, startRun = 0/43]",
              "settings": {
                "seed": "20791",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "keeps": {
                  "000000000000005e0000000000000006": "36000000"
                }
              },
              "items": [
                {
                  "id": "00000000000000cc0000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-01",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000cc0000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-02",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000cc0000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-03",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000cc0000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-04",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000cc0000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-05",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000cc0000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-06",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000cc0000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-07",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000cc0000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-08",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000cc0000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-09",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000cc000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-10",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000cc000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-11",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000cc000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-12",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000cc000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-13",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000cc000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-14",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000cc000000000000000f",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-15",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 15
                },
                {
                  "id": "00000000000000cc0000000000000010",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-16",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 16
                },
                {
                  "id": "00000000000000cc0000000000000011",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-17",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 17
                },
                {
                  "id": "00000000000000cc0000000000000012",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-18",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 18
                },
                {
                  "id": "00000000000000cc0000000000000013",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-19",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 19
                },
                {
                  "id": "00000000000000cc0000000000000014",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-20",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 20
                },
                {
                  "id": "00000000000000cc0000000000000015",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-21",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 21
                },
                {
                  "id": "00000000000000cc0000000000000016",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-22",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 22
                },
                {
                  "id": "00000000000000cc0000000000000017",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-23",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 23
                },
                {
                  "id": "00000000000000cc0000000000000018",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-24",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 24
                },
                {
                  "id": "00000000000000cc0000000000000019",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-25",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 25
                },
                {
                  "id": "00000000000000cc000000000000001a",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-26",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 26
                },
                {
                  "id": "00000000000000cc000000000000001b",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-27",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 27
                },
                {
                  "id": "00000000000000cc000000000000001c",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-28",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 28
                },
                {
                  "id": "00000000000000cc000000000000001d",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-01",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 29
                },
                {
                  "id": "00000000000000cc000000000000001e",
                  "kind": "episode",
                  "runtimeMs": "2700000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-01-02",
                  "seriesId": "000000000000005e0000000000000006",
                  "season": 1,
                  "episode": 30
                },
                {
                  "id": "00000000000000cd0000000000000001",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cd0000000000000002",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cd0000000000000003",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cd0000000000000004",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cd0000000000000005",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cd0000000000000006",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cd0000000000000007",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cd0000000000000008",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cd0000000000000009",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cd000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cd000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cd000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cd000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cd000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cd000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cd0000000000000010",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cd0000000000000011",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cd0000000000000012",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cd0000000000000013",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cd0000000000000014",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cd0000000000000015",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000cd0000000000000016",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000cd0000000000000017",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000cd0000000000000018",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000cd0000000000000019",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000cd000000000000001a",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000cd000000000000001b",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000cd000000000000001c",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000cd000000000000001d",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000cd000000000000001e",
                  "kind": "movie",
                  "runtimeMs": "3600000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                }
              ],
              "n": "20800",
              "plan": {
                "passes": true,
                "length": "154800000",
                "rung": "154800000",
                "m": "2",
                "step": "1",
                "periodEpochs": "2",
                "k": "40",
                "pass": "20",
                "day": "0",
                "pos": "0",
                "startRun": 0,
                "passSeed": {
                  "dec": "638983544656650834",
                  "hex": "08de2025fc946252",
                  "hi": "08de2025",
                  "lo": "fc946252"
                }
              },
              "blocks": [
                {
                  "startMs": "1797141600000",
                  "endMs": "1797145200000",
                  "itemId": "00000000000000cd0000000000000003"
                },
                {
                  "startMs": "1797145200000",
                  "endMs": "1797148800000",
                  "itemId": "00000000000000cd000000000000001d"
                },
                {
                  "startMs": "1797148800000",
                  "endMs": "1797152400000",
                  "itemId": "00000000000000cd000000000000000b"
                },
                {
                  "startMs": "1797152400000",
                  "endMs": "1797156000000",
                  "itemId": "00000000000000cd0000000000000001"
                },
                {
                  "startMs": "1797156000000",
                  "endMs": "1797159600000",
                  "itemId": "00000000000000cd0000000000000011"
                },
                {
                  "startMs": "1797159600000",
                  "endMs": "1797163200000",
                  "itemId": "00000000000000cd000000000000000d"
                },
                {
                  "startMs": "1797163200000",
                  "endMs": "1797166800000",
                  "itemId": "00000000000000cd000000000000000a"
                },
                {
                  "startMs": "1797166800000",
                  "endMs": "1797170400000",
                  "itemId": "00000000000000cd000000000000001c"
                },
                {
                  "startMs": "1797170400000",
                  "endMs": "1797174000000",
                  "itemId": "00000000000000cd0000000000000012"
                },
                {
                  "startMs": "1797174000000",
                  "endMs": "1797177600000",
                  "itemId": "00000000000000cd0000000000000006"
                },
                {
                  "startMs": "1797177600000",
                  "endMs": "1797181200000",
                  "itemId": "00000000000000cd0000000000000018"
                },
                {
                  "startMs": "1797181200000",
                  "endMs": "1797184800000",
                  "itemId": "00000000000000cd0000000000000007"
                },
                {
                  "startMs": "1797184800000",
                  "endMs": "1797188400000",
                  "itemId": "00000000000000cd0000000000000008"
                },
                {
                  "startMs": "1797188400000",
                  "endMs": "1797192000000",
                  "itemId": "00000000000000cd0000000000000017"
                },
                {
                  "startMs": "1797192000000",
                  "endMs": "1797195600000",
                  "itemId": "00000000000000cd000000000000000e"
                },
                {
                  "startMs": "1797195600000",
                  "endMs": "1797199200000",
                  "itemId": "00000000000000cd0000000000000013"
                },
                {
                  "startMs": "1797199200000",
                  "endMs": "1797202800000",
                  "itemId": "00000000000000cd000000000000000c"
                },
                {
                  "startMs": "1797202800000",
                  "endMs": "1797206400000",
                  "itemId": "00000000000000cd0000000000000005"
                },
                {
                  "startMs": "1797206400000",
                  "endMs": "1797209100000",
                  "itemId": "00000000000000cc000000000000000d"
                },
                {
                  "startMs": "1797209100000",
                  "endMs": "1797210000000",
                  "slate": true
                },
                {
                  "startMs": "1797210000000",
                  "endMs": "1797213600000",
                  "itemId": "00000000000000cd000000000000001e"
                },
                {
                  "startMs": "1797213600000",
                  "endMs": "1797217200000",
                  "itemId": "00000000000000cd000000000000001b"
                },
                {
                  "startMs": "1797217200000",
                  "endMs": "1797220800000",
                  "itemId": "00000000000000cd0000000000000002"
                },
                {
                  "startMs": "1797220800000",
                  "endMs": "1797224400000",
                  "itemId": "00000000000000cd0000000000000015"
                },
                {
                  "startMs": "1797224400000",
                  "endMs": "1797228000000",
                  "itemId": "00000000000000cd0000000000000004"
                }
              ],
              "queries": [
                {
                  "t": "1797141600000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797143400000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797145199999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797145200000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797147000000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797148799999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797170400000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797172200000",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797173999999",
                  "k": 2,
                  "blockIndex": 8,
                  "nextIndexes": [
                    9,
                    10
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797184800000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797186600000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797188399999",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797199200000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797201000000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797202799999",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797224400000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797226200000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [],
                  "offsetMs": "3599999"
                }
              ],
              "errorTimes": [
                "1797141599999",
                "1797228000000"
              ]
            },
            {
              "name": "one-hour epoch, aligned: a pair with a slot over the epoch is left out",
              "note": "Two 31-minute episodes pair (62 min) and take a 90-minute slot on a 30-minute grid, longer than the 60-minute epoch: left out of the cycle and of L, but the walk's clock still counts it. [L = 300 min, Lr = 300 min, P = 5, k = 31, p = 6, d = 1, startRun = 2/10]",
              "settings": {
                "seed": "3",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 1,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000000d80000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-01",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d80000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-02",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d80000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-03",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d80000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-04",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d80000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-05",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d80000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-06",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d80000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-07",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d80000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-08",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000d90000000000000001",
                  "kind": "movie",
                  "runtimeMs": "1500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000d90000000000000002",
                  "kind": "movie",
                  "runtimeMs": "1680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000d90000000000000003",
                  "kind": "movie",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000d90000000000000004",
                  "kind": "movie",
                  "runtimeMs": "1740000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000d90000000000000005",
                  "kind": "movie",
                  "runtimeMs": "1560000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000d90000000000000006",
                  "kind": "movie",
                  "runtimeMs": "1440000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000d90000000000000007",
                  "kind": "movie",
                  "runtimeMs": "1620000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000d90000000000000008",
                  "kind": "movie",
                  "runtimeMs": "1260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000d90000000000000009",
                  "kind": "movie",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000d9000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": true,
                "length": "18000000",
                "rung": "18000000",
                "m": "5",
                "step": "1",
                "periodEpochs": "5",
                "k": "31",
                "pass": "6",
                "day": "1",
                "pos": "3600000",
                "startRun": 2,
                "passSeed": {
                  "dec": "18255810995680738562",
                  "hex": "fd59ab608c387d02",
                  "hi": "fd59ab60",
                  "lo": "8c387d02"
                }
              },
              "blocks": [
                {
                  "startMs": "74869200000",
                  "endMs": "74870700000",
                  "itemId": "00000000000000d90000000000000001"
                },
                {
                  "startMs": "74870700000",
                  "endMs": "74871000000",
                  "slate": true
                },
                {
                  "startMs": "74871000000",
                  "endMs": "74872380000",
                  "itemId": "00000000000000d90000000000000009"
                },
                {
                  "startMs": "74872380000",
                  "endMs": "74872800000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "74869200000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "74869950000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "750000"
                },
                {
                  "t": "74870699999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1499999"
                },
                {
                  "t": "74870700000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "74870850000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "74870999999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "74871000000",
                  "k": 2,
                  "blockIndex": 2,
                  "nextIndexes": [
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "74871690000",
                  "k": 2,
                  "blockIndex": 2,
                  "nextIndexes": [
                    3
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "74872379999",
                  "k": 2,
                  "blockIndex": 2,
                  "nextIndexes": [
                    3
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "74872380000",
                  "k": 2,
                  "blockIndex": 3,
                  "nextIndexes": []
                },
                {
                  "t": "74872590000",
                  "k": 2,
                  "blockIndex": 3,
                  "nextIndexes": []
                },
                {
                  "t": "74872799999",
                  "k": 2,
                  "blockIndex": 3,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "74869199999",
                "74872800000"
              ]
            },
            {
              "name": "one-hour epoch, off the grid: spread end with breaks",
              "note": "Short epoch, no grid: the end of the hour is filled and spread. [L = 245 min, Lr = 245 min, P = 5, k = 31, p = 6, d = 1, startRun = 2/10]",
              "settings": {
                "seed": "3",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 1,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000000d80000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-01",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d80000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-02",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d80000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-03",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d80000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-04",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d80000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-05",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d80000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-06",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d80000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-07",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d80000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-01-08",
                  "seriesId": "000000000000005e0000000000000008",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000d90000000000000001",
                  "kind": "movie",
                  "runtimeMs": "1500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000d90000000000000002",
                  "kind": "movie",
                  "runtimeMs": "1680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000d90000000000000003",
                  "kind": "movie",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000d90000000000000004",
                  "kind": "movie",
                  "runtimeMs": "1740000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000d90000000000000005",
                  "kind": "movie",
                  "runtimeMs": "1560000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000d90000000000000006",
                  "kind": "movie",
                  "runtimeMs": "1440000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000d90000000000000007",
                  "kind": "movie",
                  "runtimeMs": "1620000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000d90000000000000008",
                  "kind": "movie",
                  "runtimeMs": "1260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000d90000000000000009",
                  "kind": "movie",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000d9000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "1200000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": true,
                "length": "14700000",
                "rung": "14700000",
                "m": "5",
                "step": "1",
                "periodEpochs": "5",
                "k": "31",
                "pass": "6",
                "day": "1",
                "pos": "3600000",
                "startRun": 2,
                "passSeed": {
                  "dec": "18255810995680738562",
                  "hex": "fd59ab608c387d02",
                  "hi": "fd59ab60",
                  "lo": "8c387d02"
                }
              },
              "blocks": [
                {
                  "startMs": "74869200000",
                  "endMs": "74870700000",
                  "itemId": "00000000000000d90000000000000001"
                },
                {
                  "startMs": "74870700000",
                  "endMs": "74872080000",
                  "itemId": "00000000000000d90000000000000009"
                },
                {
                  "startMs": "74872080000",
                  "endMs": "74872800000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "74869200000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "74869950000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "750000"
                },
                {
                  "t": "74870699999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1499999"
                },
                {
                  "t": "74870700000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "74871390000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "74872079999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "74872080000",
                  "k": 2,
                  "blockIndex": 2,
                  "nextIndexes": []
                },
                {
                  "t": "74872440000",
                  "k": 2,
                  "blockIndex": 2,
                  "nextIndexes": []
                },
                {
                  "t": "74872799999",
                  "k": 2,
                  "blockIndex": 2,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "74869199999",
                "74872800000"
              ]
            },
            {
              "name": "shuffle at 6, off the grid: the layout of version 5",
              "note": "A file that says 6 lays shuffle out as version 5 does, with a pool above 1.5 epochs: no passes, and the end of the day is spread. [format 5 layout, L = 2943 min]",
              "settings": {
                "seed": "11",
                "formatVersion": 6,
                "ordering": {
                  "mode": "shuffle"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": false,
                "length": "176580000"
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796369040000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1796369040000",
                  "endMs": "1796376720000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1796376720000",
                  "endMs": "1796378040000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1796378040000",
                  "endMs": "1796378720000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796378720000",
                  "endMs": "1796380100000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796380100000",
                  "endMs": "1796382740000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796382740000",
                  "endMs": "1796384600000",
                  "itemId": "00000000000000d10000000000000008"
                },
                {
                  "startMs": "1796384600000",
                  "endMs": "1796385920000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796385920000",
                  "endMs": "1796392340000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1796392340000",
                  "endMs": "1796392880000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1796392880000",
                  "endMs": "1796394260000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1796394260000",
                  "endMs": "1796396120000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1796396120000",
                  "endMs": "1796398760000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796398760000",
                  "endMs": "1796400620000",
                  "itemId": "00000000000000d10000000000000002"
                },
                {
                  "startMs": "1796400620000",
                  "endMs": "1796401940000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1796401940000",
                  "endMs": "1796407880000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1796407880000",
                  "endMs": "1796410520000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796410520000",
                  "endMs": "1796417180000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1796417180000",
                  "endMs": "1796418500000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1796418500000",
                  "endMs": "1796421140000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796421140000",
                  "endMs": "1796421560000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796421560000",
                  "endMs": "1796422880000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1796422880000",
                  "endMs": "1796424200000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796424200000",
                  "endMs": "1796425520000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796425520000",
                  "endMs": "1796431340000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1796431340000",
                  "endMs": "1796432660000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1796432660000",
                  "endMs": "1796438240000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1796438240000",
                  "endMs": "1796443640000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1796443640000",
                  "endMs": "1796445020000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796445020000",
                  "endMs": "1796450300000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796450300000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796366520000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2520000"
                },
                {
                  "t": "1796369039999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "5039999"
                },
                {
                  "t": "1796369040000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796372880000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3840000"
                },
                {
                  "t": "1796376719999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "7679999"
                },
                {
                  "t": "1796392880000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796393570000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "1796394259999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "1796401940000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796404910000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "2970000"
                },
                {
                  "t": "1796407879999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "5939999"
                },
                {
                  "t": "1796421140000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796421350000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "210000"
                },
                {
                  "t": "1796421559999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "419999"
                },
                {
                  "t": "1796450300000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                },
                {
                  "t": "1796450350000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "chronological at 6, off the grid: the layout of version 5",
              "note": "A file that says 6 lays chronological out as version 5 does, with a pool above 1.5 epochs: no passes, and the end of the day is spread. [format 5 layout, L = 2943 min]",
              "settings": {
                "seed": "11",
                "formatVersion": 6,
                "ordering": {
                  "mode": "chronological"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20791",
              "plan": {
                "passes": false,
                "length": "176580000"
              },
              "blocks": [
                {
                  "startMs": "1796364000000",
                  "endMs": "1796365320000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796365320000",
                  "endMs": "1796366640000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796366640000",
                  "endMs": "1796367960000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796367960000",
                  "endMs": "1796370600000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796370600000",
                  "endMs": "1796373240000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796373240000",
                  "endMs": "1796375880000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796375880000",
                  "endMs": "1796378520000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1796378520000",
                  "endMs": "1796381160000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796381160000",
                  "endMs": "1796383800000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796383800000",
                  "endMs": "1796386440000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796386440000",
                  "endMs": "1796389080000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796389080000",
                  "endMs": "1796391720000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796391720000",
                  "endMs": "1796394360000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796394360000",
                  "endMs": "1796395740000",
                  "itemId": "00000000000000c10000000000000001"
                },
                {
                  "startMs": "1796395740000",
                  "endMs": "1796397120000",
                  "itemId": "00000000000000c10000000000000002"
                },
                {
                  "startMs": "1796397120000",
                  "endMs": "1796398500000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1796398500000",
                  "endMs": "1796399880000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1796399880000",
                  "endMs": "1796401260000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796401260000",
                  "endMs": "1796402640000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796402640000",
                  "endMs": "1796404020000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796404020000",
                  "endMs": "1796405400000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796405400000",
                  "endMs": "1796406780000",
                  "itemId": "00000000000000c10000000000000009"
                },
                {
                  "startMs": "1796406780000",
                  "endMs": "1796408640000",
                  "itemId": "00000000000000d10000000000000001"
                },
                {
                  "startMs": "1796408640000",
                  "endMs": "1796410500000",
                  "itemId": "00000000000000d10000000000000002"
                },
                {
                  "startMs": "1796410500000",
                  "endMs": "1796412360000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1796412360000",
                  "endMs": "1796414220000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1796414220000",
                  "endMs": "1796416080000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1796416080000",
                  "endMs": "1796417940000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1796417940000",
                  "endMs": "1796419800000",
                  "itemId": "00000000000000d10000000000000007"
                },
                {
                  "startMs": "1796419800000",
                  "endMs": "1796421660000",
                  "itemId": "00000000000000d10000000000000008"
                },
                {
                  "startMs": "1796421660000",
                  "endMs": "1796427780000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1796427780000",
                  "endMs": "1796433060000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796433060000",
                  "endMs": "1796439960000",
                  "itemId": "00000000000000f2000000000000000a"
                },
                {
                  "startMs": "1796439960000",
                  "endMs": "1796440380000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796440380000",
                  "endMs": "1796447460000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1796447460000",
                  "endMs": "1796448140000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796448140000",
                  "endMs": "1796448960000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1796448960000",
                  "endMs": "1796449500000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1796449500000",
                  "endMs": "1796450360000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1796450360000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1796364000000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796364660000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796365319999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796365320000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796365980000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796366639999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796394360000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796395050000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "1796395739999",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "1796404020000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796404710000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "1796405399999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "1796414220000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796415150000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1796416079999",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1796450360000",
                  "k": 2,
                  "blockIndex": 39,
                  "nextIndexes": []
                },
                {
                  "t": "1796450380000",
                  "k": 2,
                  "blockIndex": 39,
                  "nextIndexes": []
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 39,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1796363999999",
                "1796450400000"
              ]
            },
            {
              "name": "shuffle at 6, aligned: the layout of version 5",
              "note": "Shuffle on a grid at 6: the version 5 layout and the best fit at the end. [format 5 layout, L = 3870 min]",
              "settings": {
                "seed": "11",
                "formatVersion": 6,
                "ordering": {
                  "mode": "shuffle"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                }
              },
              "items": [
                {
                  "id": "00000000000000a10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-01",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000a10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-02",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000a10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-03",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000a10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-04",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000a10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-05",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000a10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-06",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000a10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-07",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000a10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-08",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000a10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-09",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000a1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-10",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000a1000000000000000b",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-11",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 11
                },
                {
                  "id": "00000000000000a1000000000000000c",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-12",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 12
                },
                {
                  "id": "00000000000000a1000000000000000d",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-13",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 13
                },
                {
                  "id": "00000000000000a1000000000000000e",
                  "kind": "episode",
                  "runtimeMs": "1320000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2001-01-14",
                  "seriesId": "000000000000005e0000000000000001",
                  "season": 1,
                  "episode": 14
                },
                {
                  "id": "00000000000000b10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-01",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000b10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-02",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000b10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-03",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000b10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-04",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000b10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-05",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000b10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-06",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000b10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-07",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000b10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-08",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000b10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-09",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000b1000000000000000a",
                  "kind": "episode",
                  "runtimeMs": "2640000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2002-01-10",
                  "seriesId": "000000000000005e0000000000000002",
                  "season": 1,
                  "episode": 10
                },
                {
                  "id": "00000000000000c10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-01",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000c10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-02",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000c10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-03",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000c10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-04",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000c10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-05",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000c10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-06",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000c10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-07",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000c10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-08",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000c10000000000000009",
                  "kind": "episode",
                  "runtimeMs": "1380000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2003-01-09",
                  "seriesId": "000000000000005e0000000000000003",
                  "season": 1,
                  "episode": 9
                },
                {
                  "id": "00000000000000d10000000000000001",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-01",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000000d10000000000000002",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-02",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000000d10000000000000003",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-03",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000000d10000000000000004",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-04",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000000d10000000000000005",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-05",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000000d10000000000000006",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-06",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000000d10000000000000007",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-07",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 7
                },
                {
                  "id": "00000000000000d10000000000000008",
                  "kind": "episode",
                  "runtimeMs": "1860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2004-01-08",
                  "seriesId": "000000000000005e0000000000000004",
                  "season": 1,
                  "episode": 8
                },
                {
                  "id": "00000000000000f10000000000000001",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f10000000000000002",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f10000000000000003",
                  "kind": "movie",
                  "runtimeMs": "5820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f10000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7500000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f20000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5580000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f20000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f20000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f20000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f20000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7260000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                },
                {
                  "id": "00000000000000f20000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-03-07"
                },
                {
                  "id": "00000000000000f20000000000000008",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2012-03-08"
                },
                {
                  "id": "00000000000000f20000000000000009",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2013-03-09"
                },
                {
                  "id": "00000000000000f2000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6900000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f2000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f2000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000001",
                  "kind": "movie",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2005-03-01"
                },
                {
                  "id": "00000000000000f30000000000000002",
                  "kind": "movie",
                  "runtimeMs": "680000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2006-03-02"
                },
                {
                  "id": "00000000000000f30000000000000003",
                  "kind": "movie",
                  "runtimeMs": "820000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2007-03-03"
                },
                {
                  "id": "00000000000000f30000000000000004",
                  "kind": "movie",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2008-03-04"
                },
                {
                  "id": "00000000000000f30000000000000005",
                  "kind": "movie",
                  "runtimeMs": "860000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2009-03-05"
                },
                {
                  "id": "00000000000000f30000000000000006",
                  "kind": "movie",
                  "runtimeMs": "400000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-03-06"
                }
              ],
              "n": "20792",
              "plan": {
                "passes": false,
                "length": "232200000"
              },
              "blocks": [
                {
                  "startMs": "1796450400000",
                  "endMs": "1796451720000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796451720000",
                  "endMs": "1796452200000",
                  "slate": true
                },
                {
                  "startMs": "1796452200000",
                  "endMs": "1796452880000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796452880000",
                  "endMs": "1796454000000",
                  "slate": true
                },
                {
                  "startMs": "1796454000000",
                  "endMs": "1796455380000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1796455380000",
                  "endMs": "1796455800000",
                  "slate": true
                },
                {
                  "startMs": "1796455800000",
                  "endMs": "1796461620000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1796461620000",
                  "endMs": "1796463000000",
                  "slate": true
                },
                {
                  "startMs": "1796463000000",
                  "endMs": "1796464320000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796464320000",
                  "endMs": "1796464800000",
                  "slate": true
                },
                {
                  "startMs": "1796464800000",
                  "endMs": "1796465220000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796465220000",
                  "endMs": "1796466600000",
                  "slate": true
                },
                {
                  "startMs": "1796466600000",
                  "endMs": "1796467920000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1796467920000",
                  "endMs": "1796468400000",
                  "slate": true
                },
                {
                  "startMs": "1796468400000",
                  "endMs": "1796473440000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1796473440000",
                  "endMs": "1796473800000",
                  "slate": true
                },
                {
                  "startMs": "1796473800000",
                  "endMs": "1796475660000",
                  "itemId": "00000000000000d10000000000000008"
                },
                {
                  "startMs": "1796475660000",
                  "endMs": "1796477400000",
                  "slate": true
                },
                {
                  "startMs": "1796477400000",
                  "endMs": "1796478780000",
                  "itemId": "00000000000000c10000000000000009"
                },
                {
                  "startMs": "1796478780000",
                  "endMs": "1796479200000",
                  "slate": true
                },
                {
                  "startMs": "1796479200000",
                  "endMs": "1796480580000",
                  "itemId": "00000000000000c10000000000000001"
                },
                {
                  "startMs": "1796480580000",
                  "endMs": "1796481000000",
                  "slate": true
                },
                {
                  "startMs": "1796481000000",
                  "endMs": "1796482860000",
                  "itemId": "00000000000000d10000000000000007"
                },
                {
                  "startMs": "1796482860000",
                  "endMs": "1796484600000",
                  "slate": true
                },
                {
                  "startMs": "1796484600000",
                  "endMs": "1796487240000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796487240000",
                  "endMs": "1796488200000",
                  "slate": true
                },
                {
                  "startMs": "1796488200000",
                  "endMs": "1796489060000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1796489060000",
                  "endMs": "1796490000000",
                  "slate": true
                },
                {
                  "startMs": "1796490000000",
                  "endMs": "1796491380000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796491380000",
                  "endMs": "1796491800000",
                  "slate": true
                },
                {
                  "startMs": "1796491800000",
                  "endMs": "1796498880000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1796498880000",
                  "endMs": "1796499000000",
                  "slate": true
                },
                {
                  "startMs": "1796499000000",
                  "endMs": "1796500320000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796500320000",
                  "endMs": "1796500800000",
                  "slate": true
                },
                {
                  "startMs": "1796500800000",
                  "endMs": "1796502180000",
                  "itemId": "00000000000000c10000000000000002"
                },
                {
                  "startMs": "1796502180000",
                  "endMs": "1796502600000",
                  "slate": true
                },
                {
                  "startMs": "1796502600000",
                  "endMs": "1796503140000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1796503140000",
                  "endMs": "1796504400000",
                  "slate": true
                },
                {
                  "startMs": "1796504400000",
                  "endMs": "1796505220000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1796505220000",
                  "endMs": "1796506200000",
                  "slate": true
                },
                {
                  "startMs": "1796506200000",
                  "endMs": "1796508060000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1796508060000",
                  "endMs": "1796509800000",
                  "slate": true
                },
                {
                  "startMs": "1796509800000",
                  "endMs": "1796511180000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796511180000",
                  "endMs": "1796511600000",
                  "slate": true
                },
                {
                  "startMs": "1796511600000",
                  "endMs": "1796518260000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1796518260000",
                  "endMs": "1796518800000",
                  "slate": true
                },
                {
                  "startMs": "1796518800000",
                  "endMs": "1796520660000",
                  "itemId": "00000000000000d10000000000000001"
                },
                {
                  "startMs": "1796520660000",
                  "endMs": "1796522400000",
                  "slate": true
                },
                {
                  "startMs": "1796522400000",
                  "endMs": "1796523780000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796523780000",
                  "endMs": "1796524200000",
                  "slate": true
                },
                {
                  "startMs": "1796524200000",
                  "endMs": "1796526840000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796526840000",
                  "endMs": "1796527800000",
                  "slate": true
                },
                {
                  "startMs": "1796527800000",
                  "endMs": "1796529660000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1796529660000",
                  "endMs": "1796531400000",
                  "slate": true
                },
                {
                  "startMs": "1796531400000",
                  "endMs": "1796532720000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796532720000",
                  "endMs": "1796533200000",
                  "slate": true
                },
                {
                  "startMs": "1796533200000",
                  "endMs": "1796535840000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796535840000",
                  "endMs": "1796536800000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1796450400000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796451060000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796451719999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796451720000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1796451960000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1796452199999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1796478780000",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ]
                },
                {
                  "t": "1796478990000",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ]
                },
                {
                  "t": "1796479199999",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ]
                },
                {
                  "t": "1796491380000",
                  "k": 2,
                  "blockIndex": 29,
                  "nextIndexes": [
                    30,
                    31
                  ]
                },
                {
                  "t": "1796491590000",
                  "k": 2,
                  "blockIndex": 29,
                  "nextIndexes": [
                    30,
                    31
                  ]
                },
                {
                  "t": "1796491799999",
                  "k": 2,
                  "blockIndex": 29,
                  "nextIndexes": [
                    30,
                    31
                  ]
                },
                {
                  "t": "1796504400000",
                  "k": 2,
                  "blockIndex": 38,
                  "nextIndexes": [
                    39,
                    40
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796504810000",
                  "k": 2,
                  "blockIndex": 38,
                  "nextIndexes": [
                    39,
                    40
                  ],
                  "offsetMs": "410000"
                },
                {
                  "t": "1796505219999",
                  "k": 2,
                  "blockIndex": 38,
                  "nextIndexes": [
                    39,
                    40
                  ],
                  "offsetMs": "819999"
                },
                {
                  "t": "1796535840000",
                  "k": 2,
                  "blockIndex": 57,
                  "nextIndexes": []
                },
                {
                  "t": "1796536320000",
                  "k": 2,
                  "blockIndex": 57,
                  "nextIndexes": []
                },
                {
                  "t": "1796536799999",
                  "k": 2,
                  "blockIndex": 57,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1796450399999",
                "1796536800000"
              ]
            },
            {
              "name": "off the grid, a unit straddles the wrap of the fill list (pins the unit order)",
              "note": "The fill places several episodes of one series as one unit; they lie on both sides of the wrap of the rotated list, and the unit's order is the order of their indexes in that list (0 = the start run), not the order from the fill's start. [L = 2411 min, Lr = 2411 min, P = 2, k = 3, p = 1, d = 1, startRun = 13/27]",
              "settings": {
                "seed": "537877",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": false,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000"
              },
              "items": [
                {
                  "id": "00000000000001000000000000000001",
                  "kind": "episode",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-01-01",
                  "seriesId": "000000000000005e000000000000000a",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000001000000000000000002",
                  "kind": "episode",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-01-02",
                  "seriesId": "000000000000005e000000000000000a",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000001000000000000000003",
                  "kind": "episode",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-01-03",
                  "seriesId": "000000000000005e000000000000000a",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000001000000000000000004",
                  "kind": "episode",
                  "runtimeMs": "420000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-01-04",
                  "seriesId": "000000000000005e000000000000000a",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000002000000000000000001",
                  "kind": "episode",
                  "runtimeMs": "360000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-01",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000002000000000000000002",
                  "kind": "episode",
                  "runtimeMs": "360000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-02",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000002000000000000000003",
                  "kind": "episode",
                  "runtimeMs": "360000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-03",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000002000000000000000004",
                  "kind": "episode",
                  "runtimeMs": "360000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-04",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000002000000000000000005",
                  "kind": "episode",
                  "runtimeMs": "360000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-05",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000009000000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5940000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000002",
                  "kind": "movie",
                  "runtimeMs": "5100000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000003",
                  "kind": "movie",
                  "runtimeMs": "6120000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000004",
                  "kind": "movie",
                  "runtimeMs": "7560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000005",
                  "kind": "movie",
                  "runtimeMs": "7320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000006",
                  "kind": "movie",
                  "runtimeMs": "6600000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000007",
                  "kind": "movie",
                  "runtimeMs": "6840000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000008",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000009",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000900000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "6720000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000900000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "6300000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000900000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "6000000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000900000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "7560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000900000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000900000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "6840000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000010",
                  "kind": "movie",
                  "runtimeMs": "7740000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000011",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000012",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000013",
                  "kind": "movie",
                  "runtimeMs": "7200000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000014",
                  "kind": "movie",
                  "runtimeMs": "5760000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000015",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000016",
                  "kind": "movie",
                  "runtimeMs": "5640000",
                  "createdAtMs": "-1000000000000"
                }
              ],
              "n": "20763",
              "plan": {
                "passes": true,
                "length": "144660000",
                "rung": "144660000",
                "m": "2",
                "step": "1",
                "periodEpochs": "2",
                "k": "3",
                "pass": "1",
                "day": "1",
                "pos": "86400000",
                "startRun": 13,
                "passSeed": {
                  "dec": "10122419892851056328",
                  "hex": "8c7a0f42fcbc1ec8",
                  "hi": "8c7a0f42",
                  "lo": "fcbc1ec8"
                }
              },
              "blocks": [
                {
                  "startMs": "1793944800000",
                  "endMs": "1793952360000",
                  "itemId": "00000000000009000000000000000004"
                },
                {
                  "startMs": "1793952360000",
                  "endMs": "1793952427000",
                  "break": true
                },
                {
                  "startMs": "1793952427000",
                  "endMs": "1793958367000",
                  "itemId": "00000000000009000000000000000001"
                },
                {
                  "startMs": "1793958367000",
                  "endMs": "1793966107000",
                  "itemId": "00000000000009000000000000000010"
                },
                {
                  "startMs": "1793966107000",
                  "endMs": "1793966174000",
                  "break": true
                },
                {
                  "startMs": "1793966174000",
                  "endMs": "1793973374000",
                  "itemId": "00000000000009000000000000000011"
                },
                {
                  "startMs": "1793973374000",
                  "endMs": "1793973734000",
                  "itemId": "00000000000002000000000000000001"
                },
                {
                  "startMs": "1793973734000",
                  "endMs": "1793974094000",
                  "itemId": "00000000000002000000000000000002"
                },
                {
                  "startMs": "1793974094000",
                  "endMs": "1793974161000",
                  "break": true
                },
                {
                  "startMs": "1793974161000",
                  "endMs": "1793981481000",
                  "itemId": "00000000000009000000000000000005"
                },
                {
                  "startMs": "1793981481000",
                  "endMs": "1793987781000",
                  "itemId": "0000000000000900000000000000000b"
                },
                {
                  "startMs": "1793987781000",
                  "endMs": "1793987848000",
                  "break": true
                },
                {
                  "startMs": "1793987848000",
                  "endMs": "1793993488000",
                  "itemId": "00000000000009000000000000000016"
                },
                {
                  "startMs": "1793993488000",
                  "endMs": "1793999908000",
                  "itemId": "0000000000000900000000000000000e"
                },
                {
                  "startMs": "1793999908000",
                  "endMs": "1793999975000",
                  "break": true
                },
                {
                  "startMs": "1793999975000",
                  "endMs": "1794000335000",
                  "itemId": "00000000000002000000000000000003"
                },
                {
                  "startMs": "1794000335000",
                  "endMs": "1794000695000",
                  "itemId": "00000000000002000000000000000004"
                },
                {
                  "startMs": "1794000695000",
                  "endMs": "1794001115000",
                  "itemId": "00000000000001000000000000000003"
                },
                {
                  "startMs": "1794001115000",
                  "endMs": "1794001535000",
                  "itemId": "00000000000001000000000000000004"
                },
                {
                  "startMs": "1794001535000",
                  "endMs": "1794001602000",
                  "break": true
                },
                {
                  "startMs": "1794001602000",
                  "endMs": "1794008442000",
                  "itemId": "0000000000000900000000000000000f"
                },
                {
                  "startMs": "1794008442000",
                  "endMs": "1794008802000",
                  "itemId": "00000000000002000000000000000005"
                },
                {
                  "startMs": "1794008802000",
                  "endMs": "1794009222000",
                  "itemId": "00000000000001000000000000000001"
                },
                {
                  "startMs": "1794009222000",
                  "endMs": "1794009642000",
                  "itemId": "00000000000001000000000000000002"
                },
                {
                  "startMs": "1794009642000",
                  "endMs": "1794009709000",
                  "break": true
                },
                {
                  "startMs": "1794009709000",
                  "endMs": "1794014809000",
                  "itemId": "00000000000009000000000000000002"
                },
                {
                  "startMs": "1794014809000",
                  "endMs": "1794021529000",
                  "itemId": "0000000000000900000000000000000a"
                },
                {
                  "startMs": "1794021529000",
                  "endMs": "1794027649000",
                  "itemId": "00000000000009000000000000000003"
                },
                {
                  "startMs": "1794027649000",
                  "endMs": "1794028009000",
                  "itemId": "00000000000002000000000000000001"
                },
                {
                  "startMs": "1794028009000",
                  "endMs": "1794028369000",
                  "itemId": "00000000000002000000000000000002"
                },
                {
                  "startMs": "1794028369000",
                  "endMs": "1794028729000",
                  "itemId": "00000000000002000000000000000003"
                },
                {
                  "startMs": "1794028729000",
                  "endMs": "1794029089000",
                  "itemId": "00000000000002000000000000000004"
                },
                {
                  "startMs": "1794029089000",
                  "endMs": "1794029449000",
                  "itemId": "00000000000002000000000000000005"
                },
                {
                  "startMs": "1794029449000",
                  "endMs": "1794029869000",
                  "itemId": "00000000000001000000000000000003"
                },
                {
                  "startMs": "1794029869000",
                  "endMs": "1794030289000",
                  "itemId": "00000000000001000000000000000004"
                },
                {
                  "startMs": "1794030289000",
                  "endMs": "1794030709000",
                  "itemId": "00000000000001000000000000000001"
                },
                {
                  "startMs": "1794030709000",
                  "endMs": "1794031129000",
                  "itemId": "00000000000001000000000000000002"
                },
                {
                  "startMs": "1794031129000",
                  "endMs": "1794031200000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1793944800000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793948580000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3780000"
                },
                {
                  "t": "1793952359999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "7559999"
                },
                {
                  "t": "1793952360000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793952393500",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793952426999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793987848000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793990668000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "2820000"
                },
                {
                  "t": "1793993487999",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "5639999"
                },
                {
                  "t": "1794001535000",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ]
                },
                {
                  "t": "1794001568500",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ]
                },
                {
                  "t": "1794001601999",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ]
                },
                {
                  "t": "1794009709000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794012259000",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ],
                  "offsetMs": "2550000"
                },
                {
                  "t": "1794014808999",
                  "k": 2,
                  "blockIndex": 25,
                  "nextIndexes": [
                    26,
                    27
                  ],
                  "offsetMs": "5099999"
                },
                {
                  "t": "1794031129000",
                  "k": 2,
                  "blockIndex": 37,
                  "nextIndexes": []
                },
                {
                  "t": "1794031164500",
                  "k": 2,
                  "blockIndex": 37,
                  "nextIndexes": []
                },
                {
                  "t": "1794031199999",
                  "k": 2,
                  "blockIndex": 37,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1793944799999",
                "1794031200000"
              ]
            },
            {
              "name": "aligned, a weight copy of an ID in Best is not the extra item (pins by ID)",
              "note": "Best holds one copy of a weight-2 short and 30 minutes are left; the second copy would fit, but it is in Best by ID, so it is not eligible and no extra item is added. [L = 12060 min, Lr = 12060 min, P = 10, k = 68, p = 6, d = 8, startRun = 127/133]",
              "settings": {
                "seed": "712525",
                "formatVersion": 6,
                "ordering": {
                  "mode": "curated"
                },
                "timing": {
                  "blockLength": 1,
                  "alignToGrid": true,
                  "epochHours": 24,
                  "graceHours": 6,
                  "gridMinutes": 30,
                  "minRuntimeSeconds": 60,
                  "broadcastDay": {
                    "utcOffsetMinutes": 0,
                    "start": "06:00"
                  }
                },
                "repeatGapMs": "10800000",
                "pairUpToMs": "2100000",
                "weights": {
                  "00000000000008000000000000000001": 2,
                  "00000000000008000000000000000002": 2,
                  "00000000000008000000000000000003": 2
                }
              },
              "items": [
                {
                  "id": "00000000000009000000000000000001",
                  "kind": "movie",
                  "runtimeMs": "10140000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000002",
                  "kind": "movie",
                  "runtimeMs": "9300000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000003",
                  "kind": "movie",
                  "runtimeMs": "9420000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000004",
                  "kind": "movie",
                  "runtimeMs": "10140000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000005",
                  "kind": "movie",
                  "runtimeMs": "9720000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000001",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000002",
                  "kind": "movie",
                  "runtimeMs": "3720000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000003",
                  "kind": "movie",
                  "runtimeMs": "4260000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000004",
                  "kind": "movie",
                  "runtimeMs": "3900000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000005",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000006",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000007",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000008",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000009",
                  "kind": "movie",
                  "runtimeMs": "4020000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000000a",
                  "kind": "movie",
                  "runtimeMs": "4800000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000000b",
                  "kind": "movie",
                  "runtimeMs": "4860000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000000c",
                  "kind": "movie",
                  "runtimeMs": "3900000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000000d",
                  "kind": "movie",
                  "runtimeMs": "4560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000000e",
                  "kind": "movie",
                  "runtimeMs": "3780000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000000f",
                  "kind": "movie",
                  "runtimeMs": "5220000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000010",
                  "kind": "movie",
                  "runtimeMs": "5340000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000011",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000012",
                  "kind": "movie",
                  "runtimeMs": "4860000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000013",
                  "kind": "movie",
                  "runtimeMs": "4020000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000014",
                  "kind": "movie",
                  "runtimeMs": "4560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000015",
                  "kind": "movie",
                  "runtimeMs": "3840000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000016",
                  "kind": "movie",
                  "runtimeMs": "4800000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000017",
                  "kind": "movie",
                  "runtimeMs": "4260000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000018",
                  "kind": "movie",
                  "runtimeMs": "4080000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000019",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000001a",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000001b",
                  "kind": "movie",
                  "runtimeMs": "5340000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000001c",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000001d",
                  "kind": "movie",
                  "runtimeMs": "4320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000001e",
                  "kind": "movie",
                  "runtimeMs": "3720000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000001f",
                  "kind": "movie",
                  "runtimeMs": "4980000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000020",
                  "kind": "movie",
                  "runtimeMs": "4320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000021",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000022",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000023",
                  "kind": "movie",
                  "runtimeMs": "4320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000024",
                  "kind": "movie",
                  "runtimeMs": "5100000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000025",
                  "kind": "movie",
                  "runtimeMs": "4740000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000026",
                  "kind": "movie",
                  "runtimeMs": "4560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000027",
                  "kind": "movie",
                  "runtimeMs": "3960000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000028",
                  "kind": "movie",
                  "runtimeMs": "3660000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000029",
                  "kind": "movie",
                  "runtimeMs": "4380000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000002a",
                  "kind": "movie",
                  "runtimeMs": "4680000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000002b",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000002c",
                  "kind": "movie",
                  "runtimeMs": "4260000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000002d",
                  "kind": "movie",
                  "runtimeMs": "5160000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000002e",
                  "kind": "movie",
                  "runtimeMs": "5160000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000002f",
                  "kind": "movie",
                  "runtimeMs": "5340000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000030",
                  "kind": "movie",
                  "runtimeMs": "4740000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000031",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000032",
                  "kind": "movie",
                  "runtimeMs": "5340000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000033",
                  "kind": "movie",
                  "runtimeMs": "5340000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000034",
                  "kind": "movie",
                  "runtimeMs": "3840000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000035",
                  "kind": "movie",
                  "runtimeMs": "3720000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000036",
                  "kind": "movie",
                  "runtimeMs": "3660000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000037",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000038",
                  "kind": "movie",
                  "runtimeMs": "4860000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000039",
                  "kind": "movie",
                  "runtimeMs": "4320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000003a",
                  "kind": "movie",
                  "runtimeMs": "3660000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000003b",
                  "kind": "movie",
                  "runtimeMs": "3900000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000003c",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000003d",
                  "kind": "movie",
                  "runtimeMs": "4680000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000003e",
                  "kind": "movie",
                  "runtimeMs": "4200000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000003f",
                  "kind": "movie",
                  "runtimeMs": "4560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000040",
                  "kind": "movie",
                  "runtimeMs": "4500000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000041",
                  "kind": "movie",
                  "runtimeMs": "4200000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000042",
                  "kind": "movie",
                  "runtimeMs": "3780000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000043",
                  "kind": "movie",
                  "runtimeMs": "5340000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000044",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000045",
                  "kind": "movie",
                  "runtimeMs": "4740000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000046",
                  "kind": "movie",
                  "runtimeMs": "4440000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000047",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000048",
                  "kind": "movie",
                  "runtimeMs": "4560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000049",
                  "kind": "movie",
                  "runtimeMs": "4200000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000004a",
                  "kind": "movie",
                  "runtimeMs": "5040000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000004b",
                  "kind": "movie",
                  "runtimeMs": "4740000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000004c",
                  "kind": "movie",
                  "runtimeMs": "4020000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000004d",
                  "kind": "movie",
                  "runtimeMs": "3780000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000004e",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000004f",
                  "kind": "movie",
                  "runtimeMs": "4320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000050",
                  "kind": "movie",
                  "runtimeMs": "4320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000051",
                  "kind": "movie",
                  "runtimeMs": "5100000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000052",
                  "kind": "movie",
                  "runtimeMs": "3780000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000053",
                  "kind": "movie",
                  "runtimeMs": "4800000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000054",
                  "kind": "movie",
                  "runtimeMs": "4440000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000055",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000056",
                  "kind": "movie",
                  "runtimeMs": "4800000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000057",
                  "kind": "movie",
                  "runtimeMs": "5100000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000058",
                  "kind": "movie",
                  "runtimeMs": "4800000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000059",
                  "kind": "movie",
                  "runtimeMs": "4560000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000005a",
                  "kind": "movie",
                  "runtimeMs": "4800000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000005b",
                  "kind": "movie",
                  "runtimeMs": "4020000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000005c",
                  "kind": "movie",
                  "runtimeMs": "3900000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000005d",
                  "kind": "movie",
                  "runtimeMs": "5220000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000005e",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000005f",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000060",
                  "kind": "movie",
                  "runtimeMs": "4260000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000061",
                  "kind": "movie",
                  "runtimeMs": "5160000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000062",
                  "kind": "movie",
                  "runtimeMs": "4200000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000063",
                  "kind": "movie",
                  "runtimeMs": "4440000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000064",
                  "kind": "movie",
                  "runtimeMs": "4440000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000065",
                  "kind": "movie",
                  "runtimeMs": "5160000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000066",
                  "kind": "movie",
                  "runtimeMs": "3720000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000067",
                  "kind": "movie",
                  "runtimeMs": "4140000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000068",
                  "kind": "movie",
                  "runtimeMs": "4500000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000069",
                  "kind": "movie",
                  "runtimeMs": "3720000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000006a",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000006b",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000006c",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000006d",
                  "kind": "movie",
                  "runtimeMs": "3660000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000006e",
                  "kind": "movie",
                  "runtimeMs": "4320000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000006f",
                  "kind": "movie",
                  "runtimeMs": "5280000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000070",
                  "kind": "movie",
                  "runtimeMs": "5220000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000071",
                  "kind": "movie",
                  "runtimeMs": "4620000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000072",
                  "kind": "movie",
                  "runtimeMs": "3840000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000073",
                  "kind": "movie",
                  "runtimeMs": "3780000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000074",
                  "kind": "movie",
                  "runtimeMs": "4080000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000075",
                  "kind": "movie",
                  "runtimeMs": "3660000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000076",
                  "kind": "movie",
                  "runtimeMs": "5160000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000077",
                  "kind": "movie",
                  "runtimeMs": "5160000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000078",
                  "kind": "movie",
                  "runtimeMs": "4260000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000007000000000000000079",
                  "kind": "movie",
                  "runtimeMs": "5400000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "0000000000000700000000000000007a",
                  "kind": "movie",
                  "runtimeMs": "4920000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000008000000000000000001",
                  "kind": "movie",
                  "runtimeMs": "1500000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000008000000000000000002",
                  "kind": "movie",
                  "runtimeMs": "1740000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000008000000000000000003",
                  "kind": "movie",
                  "runtimeMs": "1500000",
                  "createdAtMs": "-1000000000000"
                }
              ],
              "n": "20828",
              "plan": {
                "passes": true,
                "length": "723600000",
                "rung": "723600000",
                "m": "9",
                "step": "2",
                "periodEpochs": "10",
                "k": "68",
                "pass": "6",
                "day": "8",
                "pos": "691200000",
                "startRun": 127,
                "passSeed": {
                  "dec": "5403667730862034348",
                  "hex": "4afdaf2bde45cdac",
                  "hi": "4afdaf2b",
                  "lo": "de45cdac"
                }
              },
              "blocks": [
                {
                  "startMs": "1799560800000",
                  "endMs": "1799566080000",
                  "itemId": "0000000000000700000000000000006f"
                },
                {
                  "startMs": "1799566080000",
                  "endMs": "1799566200000",
                  "slate": true
                },
                {
                  "startMs": "1799566200000",
                  "endMs": "1799569860000",
                  "itemId": "00000000000007000000000000000036"
                },
                {
                  "startMs": "1799569860000",
                  "endMs": "1799571600000",
                  "slate": true
                },
                {
                  "startMs": "1799571600000",
                  "endMs": "1799575320000",
                  "itemId": "00000000000007000000000000000035"
                },
                {
                  "startMs": "1799575320000",
                  "endMs": "1799577000000",
                  "slate": true
                },
                {
                  "startMs": "1799577000000",
                  "endMs": "1799581560000",
                  "itemId": "00000000000007000000000000000026"
                },
                {
                  "startMs": "1799581560000",
                  "endMs": "1799582400000",
                  "slate": true
                },
                {
                  "startMs": "1799582400000",
                  "endMs": "1799586180000",
                  "itemId": "0000000000000700000000000000004d"
                },
                {
                  "startMs": "1799586180000",
                  "endMs": "1799587800000",
                  "slate": true
                },
                {
                  "startMs": "1799587800000",
                  "endMs": "1799592420000",
                  "itemId": "00000000000007000000000000000044"
                },
                {
                  "startMs": "1799592420000",
                  "endMs": "1799593200000",
                  "slate": true
                },
                {
                  "startMs": "1799593200000",
                  "endMs": "1799594700000",
                  "itemId": "00000000000008000000000000000001"
                },
                {
                  "startMs": "1799594700000",
                  "endMs": "1799595000000",
                  "slate": true
                },
                {
                  "startMs": "1799595000000",
                  "endMs": "1799604720000",
                  "itemId": "00000000000009000000000000000005"
                },
                {
                  "startMs": "1799604720000",
                  "endMs": "1799605800000",
                  "slate": true
                },
                {
                  "startMs": "1799605800000",
                  "endMs": "1799610060000",
                  "itemId": "0000000000000700000000000000002c"
                },
                {
                  "startMs": "1799610060000",
                  "endMs": "1799611200000",
                  "slate": true
                },
                {
                  "startMs": "1799611200000",
                  "endMs": "1799616360000",
                  "itemId": "0000000000000700000000000000002e"
                },
                {
                  "startMs": "1799616360000",
                  "endMs": "1799616600000",
                  "slate": true
                },
                {
                  "startMs": "1799616600000",
                  "endMs": "1799621640000",
                  "itemId": "0000000000000700000000000000004a"
                },
                {
                  "startMs": "1799621640000",
                  "endMs": "1799622000000",
                  "slate": true
                },
                {
                  "startMs": "1799622000000",
                  "endMs": "1799627100000",
                  "itemId": "00000000000007000000000000000024"
                },
                {
                  "startMs": "1799627100000",
                  "endMs": "1799627400000",
                  "slate": true
                },
                {
                  "startMs": "1799627400000",
                  "endMs": "1799631300000",
                  "itemId": "00000000000007000000000000000004"
                },
                {
                  "startMs": "1799631300000",
                  "endMs": "1799632800000",
                  "slate": true
                },
                {
                  "startMs": "1799632800000",
                  "endMs": "1799638140000",
                  "itemId": "0000000000000700000000000000002f"
                },
                {
                  "startMs": "1799638140000",
                  "endMs": "1799638200000",
                  "slate": true
                },
                {
                  "startMs": "1799638200000",
                  "endMs": "1799642100000",
                  "itemId": "0000000000000700000000000000000c"
                },
                {
                  "startMs": "1799642100000",
                  "endMs": "1799643600000",
                  "slate": true
                },
                {
                  "startMs": "1799643600000",
                  "endMs": "1799645100000",
                  "itemId": "00000000000008000000000000000001"
                },
                {
                  "startMs": "1799645100000",
                  "endMs": "1799645400000",
                  "slate": true
                },
                {
                  "startMs": "1799645400000",
                  "endMs": "1799647140000",
                  "itemId": "00000000000008000000000000000002"
                },
                {
                  "startMs": "1799647140000",
                  "endMs": "1799647200000",
                  "break": true
                }
              ],
              "queries": [
                {
                  "t": "1799560800000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1799563440000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2640000"
                },
                {
                  "t": "1799566079999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "5279999"
                },
                {
                  "t": "1799566080000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1799566140000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1799566199999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1799592420000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [
                    12,
                    13
                  ]
                },
                {
                  "t": "1799592810000",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [
                    12,
                    13
                  ]
                },
                {
                  "t": "1799593199999",
                  "k": 2,
                  "blockIndex": 11,
                  "nextIndexes": [
                    12,
                    13
                  ]
                },
                {
                  "t": "1799610060000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ]
                },
                {
                  "t": "1799610630000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ]
                },
                {
                  "t": "1799611199999",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ]
                },
                {
                  "t": "1799622000000",
                  "k": 2,
                  "blockIndex": 22,
                  "nextIndexes": [
                    23,
                    24
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1799624550000",
                  "k": 2,
                  "blockIndex": 22,
                  "nextIndexes": [
                    23,
                    24
                  ],
                  "offsetMs": "2550000"
                },
                {
                  "t": "1799627099999",
                  "k": 2,
                  "blockIndex": 22,
                  "nextIndexes": [
                    23,
                    24
                  ],
                  "offsetMs": "5099999"
                },
                {
                  "t": "1799647140000",
                  "k": 2,
                  "blockIndex": 33,
                  "nextIndexes": []
                },
                {
                  "t": "1799647170000",
                  "k": 2,
                  "blockIndex": 33,
                  "nextIndexes": []
                },
                {
                  "t": "1799647199999",
                  "k": 2,
                  "blockIndex": 33,
                  "nextIndexes": []
                }
              ],
              "errorTimes": [
                "1799560799999",
                "1799647200000"
              ]
            }
          ]
        }
        """.trimIndent() + "\n"
}
