// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler.vectors

/**
 * The Kotlin copy of `docs/rules-format/vectors/lineup-v7.json`. `VectorFilesInSyncTest` (jvmTest) fails if it
 * differs from the published file. A test in commonTest cannot read files, because linuxX64Test cannot.
 */
@Suppress("LargeClass") // Data only: one vector file.
internal object LineupV7VectorFile {
    val text: String =
        """
        {
          "description": "Version 7 whole days: the fair walk (docs/rules-format.md, The fair walk, version 7; docs/adr/0035-curated-fair-walk-format-7.md). The case shape is lineup-v6.json's (read its description), with settings.formatVersion 7: the same pools, settings and days laid out under the fair walk, so a port can check a composed version 7 day end to end. tag, origin, ladder and inputErrors are those of lineup-v6.json. compare: cross-product compares of a / u with b / v whose products pass 2^63 and 2^64 (aTimesV and bTimesU exact, sign of aTimesV - bTimesU); above u = 2^20 a port must compare in 128 bits.",
          "source": "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md with exact fractions; the author had read the Kotlin walk first, so the independence is partial.",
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
          "compare": [
            {
              "name": "a * v and b * u both above 2^63, left larger",
              "a": "562949953421311",
              "u": "67108863",
              "b": "562949953421310",
              "v": "67108863",
              "aTimesV": "37778931300007141179393",
              "bTimesU": "37778931300007074070530",
              "sign": 1
            },
            {
              "name": "equal fractions, both products above 2^64",
              "a": "140737891008512",
              "u": "33554472",
              "b": "70368945504256",
              "v": "16777236",
              "aTimesV": "2361192811592083832832",
              "bTimesU": "2361192811592083832832",
              "sign": 0
            },
            {
              "name": "a * v above 2^63, b * u below it",
              "a": "1099511627776",
              "u": "67108863",
              "b": "5",
              "v": "7",
              "aTimesV": "7696581394432",
              "bTimesU": "335544315",
              "sign": 1
            },
            {
              "name": "neighbouring convergents, a * v - b * u = -1",
              "a": "289688433036043",
              "u": "34533551",
              "b": "462677743265270",
              "v": "55155483",
              "aTimesV": "15977905443616108073769",
              "bTimesU": "15977905443616108073770",
              "sign": -1
            },
            {
              "name": "neighbouring convergents, a * v - b * u = +1",
              "a": "172989310229227",
              "u": "20621932",
              "b": "289688433036043",
              "v": "34533551",
              "aTimesV": "5973935167255832295077",
              "bTimesU": "5973935167255832295076",
              "sign": 1
            }
          ],
          "cases": [
            {
              "name": "aligned, weights 1 to 3, ORIGIN (k = 0, p = 0)",
              "note": "n is the origin epoch: the first day of pass 0 at d = 0. [L = 5700 min, Lr = 5700 min, P = 4, k = 0, p = 0, d = 0, startRun = 0/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 7,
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
                  "endMs": "1793694180000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1793694180000",
                  "endMs": "1793695560000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1793695560000",
                  "endMs": "1793696400000",
                  "slate": true
                },
                {
                  "startMs": "1793696400000",
                  "endMs": "1793699040000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1793699040000",
                  "endMs": "1793700000000",
                  "slate": true
                },
                {
                  "startMs": "1793700000000",
                  "endMs": "1793701320000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1793701320000",
                  "endMs": "1793702640000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1793702640000",
                  "endMs": "1793703600000",
                  "slate": true
                },
                {
                  "startMs": "1793703600000",
                  "endMs": "1793706240000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1793706240000",
                  "endMs": "1793707200000",
                  "slate": true
                },
                {
                  "startMs": "1793707200000",
                  "endMs": "1793707740000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1793707740000",
                  "endMs": "1793709000000",
                  "slate": true
                },
                {
                  "startMs": "1793709000000",
                  "endMs": "1793714760000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1793714760000",
                  "endMs": "1793716200000",
                  "slate": true
                },
                {
                  "startMs": "1793716200000",
                  "endMs": "1793718060000",
                  "itemId": "00000000000000d10000000000000007"
                },
                {
                  "startMs": "1793718060000",
                  "endMs": "1793719920000",
                  "itemId": "00000000000000d10000000000000008"
                },
                {
                  "startMs": "1793719920000",
                  "endMs": "1793721600000",
                  "slate": true
                },
                {
                  "startMs": "1793721600000",
                  "endMs": "1793727540000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1793727540000",
                  "endMs": "1793728800000",
                  "slate": true
                },
                {
                  "startMs": "1793728800000",
                  "endMs": "1793731440000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1793731440000",
                  "endMs": "1793732400000",
                  "slate": true
                },
                {
                  "startMs": "1793732400000",
                  "endMs": "1793739480000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1793739480000",
                  "endMs": "1793739600000",
                  "slate": true
                },
                {
                  "startMs": "1793739600000",
                  "endMs": "1793740420000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1793740420000",
                  "endMs": "1793741400000",
                  "slate": true
                },
                {
                  "startMs": "1793741400000",
                  "endMs": "1793746800000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1793746800000",
                  "endMs": "1793749440000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1793749440000",
                  "endMs": "1793750400000",
                  "slate": true
                },
                {
                  "startMs": "1793750400000",
                  "endMs": "1793751720000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1793751720000",
                  "endMs": "1793753040000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1793753040000",
                  "endMs": "1793754000000",
                  "slate": true
                },
                {
                  "startMs": "1793754000000",
                  "endMs": "1793756640000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793756640000",
                  "endMs": "1793757600000",
                  "slate": true
                },
                {
                  "startMs": "1793757600000",
                  "endMs": "1793758980000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1793758980000",
                  "endMs": "1793760360000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1793760360000",
                  "endMs": "1793761200000",
                  "slate": true
                },
                {
                  "startMs": "1793761200000",
                  "endMs": "1793763840000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1793763840000",
                  "endMs": "1793764800000",
                  "slate": true
                },
                {
                  "startMs": "1793764800000",
                  "endMs": "1793766120000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1793766120000",
                  "endMs": "1793767440000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1793767440000",
                  "endMs": "1793768400000",
                  "slate": true
                },
                {
                  "startMs": "1793768400000",
                  "endMs": "1793771040000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1793771040000",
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
                  "t": "1793707740000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ]
                },
                {
                  "t": "1793708370000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ]
                },
                {
                  "t": "1793708999999",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ]
                },
                {
                  "t": "1793728800000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793730120000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1793731439999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1793749440000",
                  "k": 2,
                  "blockIndex": 32,
                  "nextIndexes": [
                    33,
                    34
                  ]
                },
                {
                  "t": "1793749920000",
                  "k": 2,
                  "blockIndex": 32,
                  "nextIndexes": [
                    33,
                    34
                  ]
                },
                {
                  "t": "1793750399999",
                  "k": 2,
                  "blockIndex": 32,
                  "nextIndexes": [
                    33,
                    34
                  ]
                },
                {
                  "t": "1793771040000",
                  "k": 2,
                  "blockIndex": 47,
                  "nextIndexes": []
                },
                {
                  "t": "1793771520000",
                  "k": 2,
                  "blockIndex": 47,
                  "nextIndexes": []
                },
                {
                  "t": "1793771999999",
                  "k": 2,
                  "blockIndex": 47,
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
              "note": "d = 1 of the same pass: the start moves by one epoch of airtime. [L = 5700 min, Lr = 5700 min, P = 4, k = 1, p = 0, d = 1, startRun = 21/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 7,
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
                "startRun": 21,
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
                  "endMs": "1793778660000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1793778660000",
                  "endMs": "1793779200000",
                  "slate": true
                },
                {
                  "startMs": "1793779200000",
                  "endMs": "1793781840000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1793781840000",
                  "endMs": "1793782800000",
                  "slate": true
                },
                {
                  "startMs": "1793782800000",
                  "endMs": "1793783660000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1793783660000",
                  "endMs": "1793784600000",
                  "slate": true
                },
                {
                  "startMs": "1793784600000",
                  "endMs": "1793785920000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1793785920000",
                  "endMs": "1793787240000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1793787240000",
                  "endMs": "1793788200000",
                  "slate": true
                },
                {
                  "startMs": "1793788200000",
                  "endMs": "1793790840000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1793790840000",
                  "endMs": "1793791800000",
                  "slate": true
                },
                {
                  "startMs": "1793791800000",
                  "endMs": "1793797080000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1793797080000",
                  "endMs": "1793797200000",
                  "slate": true
                },
                {
                  "startMs": "1793797200000",
                  "endMs": "1793803620000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1793803620000",
                  "endMs": "1793804400000",
                  "slate": true
                },
                {
                  "startMs": "1793804400000",
                  "endMs": "1793809980000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1793809980000",
                  "endMs": "1793811600000",
                  "slate": true
                },
                {
                  "startMs": "1793811600000",
                  "endMs": "1793814240000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1793814240000",
                  "endMs": "1793815200000",
                  "slate": true
                },
                {
                  "startMs": "1793815200000",
                  "endMs": "1793817060000",
                  "itemId": "00000000000000d10000000000000001"
                },
                {
                  "startMs": "1793817060000",
                  "endMs": "1793818920000",
                  "itemId": "00000000000000d10000000000000002"
                },
                {
                  "startMs": "1793818920000",
                  "endMs": "1793820600000",
                  "slate": true
                },
                {
                  "startMs": "1793820600000",
                  "endMs": "1793821920000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1793821920000",
                  "endMs": "1793823240000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1793823240000",
                  "endMs": "1793824200000",
                  "slate": true
                },
                {
                  "startMs": "1793824200000",
                  "endMs": "1793830020000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1793830020000",
                  "endMs": "1793831400000",
                  "slate": true
                },
                {
                  "startMs": "1793831400000",
                  "endMs": "1793831820000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793831820000",
                  "endMs": "1793833200000",
                  "slate": true
                },
                {
                  "startMs": "1793833200000",
                  "endMs": "1793835840000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1793835840000",
                  "endMs": "1793836800000",
                  "slate": true
                },
                {
                  "startMs": "1793836800000",
                  "endMs": "1793844060000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1793844060000",
                  "endMs": "1793845800000",
                  "slate": true
                },
                {
                  "startMs": "1793845800000",
                  "endMs": "1793848440000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1793848440000",
                  "endMs": "1793849400000",
                  "slate": true
                },
                {
                  "startMs": "1793849400000",
                  "endMs": "1793850720000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1793850720000",
                  "endMs": "1793852040000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1793852040000",
                  "endMs": "1793853000000",
                  "slate": true
                },
                {
                  "startMs": "1793853000000",
                  "endMs": "1793854380000",
                  "itemId": "00000000000000c10000000000000009"
                },
                {
                  "startMs": "1793854380000",
                  "endMs": "1793854800000",
                  "slate": true
                },
                {
                  "startMs": "1793854800000",
                  "endMs": "1793857440000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1793857440000",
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
                  "t": "1793775330000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3330000"
                },
                {
                  "t": "1793778659999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "6659999"
                },
                {
                  "t": "1793778660000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793778930000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793779199999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793803620000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ]
                },
                {
                  "t": "1793804010000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ]
                },
                {
                  "t": "1793804399999",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ]
                },
                {
                  "t": "1793818920000",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ]
                },
                {
                  "t": "1793819760000",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ]
                },
                {
                  "t": "1793820599999",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ]
                },
                {
                  "t": "1793831820000",
                  "k": 2,
                  "blockIndex": 28,
                  "nextIndexes": [
                    29,
                    30
                  ]
                },
                {
                  "t": "1793832510000",
                  "k": 2,
                  "blockIndex": 28,
                  "nextIndexes": [
                    29,
                    30
                  ]
                },
                {
                  "t": "1793833199999",
                  "k": 2,
                  "blockIndex": 28,
                  "nextIndexes": [
                    29,
                    30
                  ]
                },
                {
                  "t": "1793857440000",
                  "k": 2,
                  "blockIndex": 41,
                  "nextIndexes": []
                },
                {
                  "t": "1793857920000",
                  "k": 2,
                  "blockIndex": 41,
                  "nextIndexes": []
                },
                {
                  "t": "1793858399999",
                  "k": 2,
                  "blockIndex": 41,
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
              "note": "A negative k: floorDiv and floorMod round down, so p = -1 and d = P - 1. [L = 5700 min, Lr = 5700 min, P = 4, k = -1, p = -1, d = 3, startRun = 58/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 7,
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
                "startRun": 58,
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
                  "endMs": "1793605620000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1793605620000",
                  "endMs": "1793606400000",
                  "slate": true
                },
                {
                  "startMs": "1793606400000",
                  "endMs": "1793609040000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1793609040000",
                  "endMs": "1793610000000",
                  "slate": true
                },
                {
                  "startMs": "1793610000000",
                  "endMs": "1793611320000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1793611320000",
                  "endMs": "1793612640000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1793612640000",
                  "endMs": "1793613600000",
                  "slate": true
                },
                {
                  "startMs": "1793613600000",
                  "endMs": "1793616240000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1793616240000",
                  "endMs": "1793617200000",
                  "slate": true
                },
                {
                  "startMs": "1793617200000",
                  "endMs": "1793624280000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1793624280000",
                  "endMs": "1793624400000",
                  "slate": true
                },
                {
                  "startMs": "1793624400000",
                  "endMs": "1793627040000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793627040000",
                  "endMs": "1793628000000",
                  "slate": true
                },
                {
                  "startMs": "1793628000000",
                  "endMs": "1793629860000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1793629860000",
                  "endMs": "1793631720000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1793631720000",
                  "endMs": "1793633400000",
                  "slate": true
                },
                {
                  "startMs": "1793633400000",
                  "endMs": "1793636040000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1793636040000",
                  "endMs": "1793637000000",
                  "slate": true
                },
                {
                  "startMs": "1793637000000",
                  "endMs": "1793638320000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1793638320000",
                  "endMs": "1793639640000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1793639640000",
                  "endMs": "1793640600000",
                  "slate": true
                },
                {
                  "startMs": "1793640600000",
                  "endMs": "1793643240000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1793643240000",
                  "endMs": "1793644200000",
                  "slate": true
                },
                {
                  "startMs": "1793644200000",
                  "endMs": "1793644620000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793644620000",
                  "endMs": "1793646000000",
                  "slate": true
                },
                {
                  "startMs": "1793646000000",
                  "endMs": "1793652240000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1793652240000",
                  "endMs": "1793653200000",
                  "slate": true
                },
                {
                  "startMs": "1793653200000",
                  "endMs": "1793658480000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1793658480000",
                  "endMs": "1793658600000",
                  "slate": true
                },
                {
                  "startMs": "1793658600000",
                  "endMs": "1793661240000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1793661240000",
                  "endMs": "1793662200000",
                  "slate": true
                },
                {
                  "startMs": "1793662200000",
                  "endMs": "1793663520000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1793663520000",
                  "endMs": "1793664840000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1793664840000",
                  "endMs": "1793665800000",
                  "slate": true
                },
                {
                  "startMs": "1793665800000",
                  "endMs": "1793666480000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1793666480000",
                  "endMs": "1793667600000",
                  "slate": true
                },
                {
                  "startMs": "1793667600000",
                  "endMs": "1793668980000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1793668980000",
                  "endMs": "1793670360000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1793670360000",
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
                  "endMs": "1793676120000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1793676120000",
                  "endMs": "1793677440000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1793677440000",
                  "endMs": "1793678400000",
                  "slate": true
                },
                {
                  "startMs": "1793678400000",
                  "endMs": "1793681040000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1793681040000",
                  "endMs": "1793682000000",
                  "slate": true
                },
                {
                  "startMs": "1793682000000",
                  "endMs": "1793684640000",
                  "itemId": "00000000000000b10000000000000009"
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
                  "t": "1793602410000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3210000"
                },
                {
                  "t": "1793605619999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "6419999"
                },
                {
                  "t": "1793605620000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793606010000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793606399999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793633400000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793634720000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1793636039999",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1793644620000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ]
                },
                {
                  "t": "1793645310000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ]
                },
                {
                  "t": "1793645999999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ]
                },
                {
                  "t": "1793663520000",
                  "k": 2,
                  "blockIndex": 32,
                  "nextIndexes": [
                    33,
                    34
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793664180000",
                  "k": 2,
                  "blockIndex": 32,
                  "nextIndexes": [
                    33,
                    34
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793664839999",
                  "k": 2,
                  "blockIndex": 32,
                  "nextIndexes": [
                    33,
                    34
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1793684640000",
                  "k": 2,
                  "blockIndex": 47,
                  "nextIndexes": []
                },
                {
                  "t": "1793685120000",
                  "k": 2,
                  "blockIndex": 47,
                  "nextIndexes": []
                },
                {
                  "t": "1793685599999",
                  "k": 2,
                  "blockIndex": 47,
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
                "formatVersion": 7,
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
                  "endMs": "1796366640000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1796366640000",
                  "endMs": "1796367600000",
                  "slate": true
                },
                {
                  "startMs": "1796367600000",
                  "endMs": "1796368280000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796368280000",
                  "endMs": "1796369400000",
                  "slate": true
                },
                {
                  "startMs": "1796369400000",
                  "endMs": "1796370720000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796370720000",
                  "endMs": "1796372040000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796372040000",
                  "endMs": "1796373000000",
                  "slate": true
                },
                {
                  "startMs": "1796373000000",
                  "endMs": "1796375640000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796375640000",
                  "endMs": "1796376600000",
                  "slate": true
                },
                {
                  "startMs": "1796376600000",
                  "endMs": "1796377000000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1796377000000",
                  "endMs": "1796378400000",
                  "slate": true
                },
                {
                  "startMs": "1796378400000",
                  "endMs": "1796380260000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1796380260000",
                  "endMs": "1796382120000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1796382120000",
                  "endMs": "1796383800000",
                  "slate": true
                },
                {
                  "startMs": "1796383800000",
                  "endMs": "1796386440000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796386440000",
                  "endMs": "1796387400000",
                  "slate": true
                },
                {
                  "startMs": "1796387400000",
                  "endMs": "1796388720000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796388720000",
                  "endMs": "1796390040000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796390040000",
                  "endMs": "1796391000000",
                  "slate": true
                },
                {
                  "startMs": "1796391000000",
                  "endMs": "1796393640000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796393640000",
                  "endMs": "1796394600000",
                  "slate": true
                },
                {
                  "startMs": "1796394600000",
                  "endMs": "1796399880000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796399880000",
                  "endMs": "1796400000000",
                  "slate": true
                },
                {
                  "startMs": "1796400000000",
                  "endMs": "1796402640000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796402640000",
                  "endMs": "1796403600000",
                  "slate": true
                },
                {
                  "startMs": "1796403600000",
                  "endMs": "1796404420000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1796404420000",
                  "endMs": "1796405400000",
                  "slate": true
                },
                {
                  "startMs": "1796405400000",
                  "endMs": "1796411640000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1796411640000",
                  "endMs": "1796412600000",
                  "slate": true
                },
                {
                  "startMs": "1796412600000",
                  "endMs": "1796415240000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796415240000",
                  "endMs": "1796416200000",
                  "slate": true
                },
                {
                  "startMs": "1796416200000",
                  "endMs": "1796417580000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796417580000",
                  "endMs": "1796418960000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796418960000",
                  "endMs": "1796419800000",
                  "slate": true
                },
                {
                  "startMs": "1796419800000",
                  "endMs": "1796421120000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796421120000",
                  "endMs": "1796422440000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796422440000",
                  "endMs": "1796423400000",
                  "slate": true
                },
                {
                  "startMs": "1796423400000",
                  "endMs": "1796426040000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796426040000",
                  "endMs": "1796427000000",
                  "slate": true
                },
                {
                  "startMs": "1796427000000",
                  "endMs": "1796432820000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1796432820000",
                  "endMs": "1796434200000",
                  "slate": true
                },
                {
                  "startMs": "1796434200000",
                  "endMs": "1796436840000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796436840000",
                  "endMs": "1796437800000",
                  "slate": true
                },
                {
                  "startMs": "1796437800000",
                  "endMs": "1796439120000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796439120000",
                  "endMs": "1796440440000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796440440000",
                  "endMs": "1796441400000",
                  "slate": true
                },
                {
                  "startMs": "1796441400000",
                  "endMs": "1796444040000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796444040000",
                  "endMs": "1796445000000",
                  "slate": true
                },
                {
                  "startMs": "1796445000000",
                  "endMs": "1796447640000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796447640000",
                  "endMs": "1796448600000",
                  "slate": true
                },
                {
                  "startMs": "1796448600000",
                  "endMs": "1796449920000",
                  "itemId": "00000000000000a10000000000000005"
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
                  ]
                },
                {
                  "t": "1796367120000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1796367599999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1796388720000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796389380000",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796390039999",
                  "k": 2,
                  "blockIndex": 17,
                  "nextIndexes": [
                    18,
                    19
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796404420000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ]
                },
                {
                  "t": "1796404910000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ]
                },
                {
                  "t": "1796405399999",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ]
                },
                {
                  "t": "1796419800000",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796420460000",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796421119999",
                  "k": 2,
                  "blockIndex": 34,
                  "nextIndexes": [
                    35,
                    36
                  ],
                  "offsetMs": "1319999"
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
              "note": "Not aligned: the end of the day is spread as breaks. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 76/79]",
              "settings": {
                "seed": "5",
                "formatVersion": 7,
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
                "startRun": 76,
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
                  "endMs": "1796369280000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796369280000",
                  "endMs": "1796370140000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1796370140000",
                  "endMs": "1796372780000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796372780000",
                  "endMs": "1796374100000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1796374100000",
                  "endMs": "1796375420000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1796375420000",
                  "endMs": "1796378060000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1796378060000",
                  "endMs": "1796378720000",
                  "break": true
                },
                {
                  "startMs": "1796378720000",
                  "endMs": "1796384300000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1796384300000",
                  "endMs": "1796386940000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796386940000",
                  "endMs": "1796388260000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796388260000",
                  "endMs": "1796389580000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796389580000",
                  "endMs": "1796390960000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796390960000",
                  "endMs": "1796392340000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796392340000",
                  "endMs": "1796393000000",
                  "break": true
                },
                {
                  "startMs": "1796393000000",
                  "endMs": "1796395640000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796395640000",
                  "endMs": "1796401580000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1796401580000",
                  "endMs": "1796404220000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796404220000",
                  "endMs": "1796404620000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1796404620000",
                  "endMs": "1796405280000",
                  "break": true
                },
                {
                  "startMs": "1796405280000",
                  "endMs": "1796406600000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796406600000",
                  "endMs": "1796407920000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796407920000",
                  "endMs": "1796409780000",
                  "itemId": "00000000000000d10000000000000001"
                },
                {
                  "startMs": "1796409780000",
                  "endMs": "1796411640000",
                  "itemId": "00000000000000d10000000000000002"
                },
                {
                  "startMs": "1796411640000",
                  "endMs": "1796414280000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796414280000",
                  "endMs": "1796421360000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1796421360000",
                  "endMs": "1796422020000",
                  "break": true
                },
                {
                  "startMs": "1796422020000",
                  "endMs": "1796424660000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796424660000",
                  "endMs": "1796425980000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796425980000",
                  "endMs": "1796427300000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796427300000",
                  "endMs": "1796428680000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796428680000",
                  "endMs": "1796430060000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796430060000",
                  "endMs": "1796432700000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796432700000",
                  "endMs": "1796433360000",
                  "break": true
                },
                {
                  "startMs": "1796433360000",
                  "endMs": "1796438640000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796438640000",
                  "endMs": "1796441280000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796441280000",
                  "endMs": "1796442600000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796442600000",
                  "endMs": "1796443920000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796443920000",
                  "endMs": "1796444340000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796444340000",
                  "endMs": "1796446980000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796446980000",
                  "endMs": "1796448360000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1796448360000",
                  "endMs": "1796449740000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1796449740000",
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
                  "t": "1796366640000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2640000"
                },
                {
                  "t": "1796369279999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "5279999"
                },
                {
                  "t": "1796369280000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796369710000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "430000"
                },
                {
                  "t": "1796370139999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "859999"
                },
                {
                  "t": "1796393000000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796394320000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1796395639999",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1796407920000",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796408850000",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1796409779999",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1796425980000",
                  "k": 2,
                  "blockIndex": 28,
                  "nextIndexes": [
                    29,
                    30
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796426640000",
                  "k": 2,
                  "blockIndex": 28,
                  "nextIndexes": [
                    29,
                    30
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1796427299999",
                  "k": 2,
                  "blockIndex": 28,
                  "nextIndexes": [
                    29,
                    30
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1796449740000",
                  "k": 2,
                  "blockIndex": 41,
                  "nextIndexes": []
                },
                {
                  "t": "1796450070000",
                  "k": 2,
                  "blockIndex": 41,
                  "nextIndexes": []
                },
                {
                  "t": "1796450399999",
                  "k": 2,
                  "blockIndex": 41,
                  "nextIndexes": []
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
                "formatVersion": 7,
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
                  "endMs": "1796456760000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796456760000",
                  "endMs": "1796464260000",
                  "itemId": "00000000000000f10000000000000004"
                },
                {
                  "startMs": "1796464260000",
                  "endMs": "1796466900000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796466900000",
                  "endMs": "1796468220000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1796468220000",
                  "endMs": "1796469540000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1796469540000",
                  "endMs": "1796470920000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796470920000",
                  "endMs": "1796472300000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796472300000",
                  "endMs": "1796474940000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796474940000",
                  "endMs": "1796475360000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796475360000",
                  "endMs": "1796475760000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1796475760000",
                  "endMs": "1796476620000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1796476620000",
                  "endMs": "1796478480000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1796478480000",
                  "endMs": "1796480340000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1796480340000",
                  "endMs": "1796482980000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1796482980000",
                  "endMs": "1796484300000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1796484300000",
                  "endMs": "1796485620000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1796485620000",
                  "endMs": "1796493300000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1796493300000",
                  "endMs": "1796495940000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796495940000",
                  "endMs": "1796497260000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796497260000",
                  "endMs": "1796498580000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796498580000",
                  "endMs": "1796503860000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796503860000",
                  "endMs": "1796506500000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796506500000",
                  "endMs": "1796506920000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796506920000",
                  "endMs": "1796508300000",
                  "itemId": "00000000000000c10000000000000009"
                },
                {
                  "startMs": "1796508300000",
                  "endMs": "1796509620000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796509620000",
                  "endMs": "1796510940000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796510940000",
                  "endMs": "1796513580000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796513580000",
                  "endMs": "1796519700000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1796519700000",
                  "endMs": "1796522340000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796522340000",
                  "endMs": "1796528760000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1796528760000",
                  "endMs": "1796531400000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796531400000",
                  "endMs": "1796532720000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796532720000",
                  "endMs": "1796534040000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796534040000",
                  "endMs": "1796535420000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796535420000",
                  "endMs": "1796536800000",
                  "itemId": "00000000000000c10000000000000006"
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
                  "t": "1796475760000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796476190000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "430000"
                },
                {
                  "t": "1796476619999",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "859999"
                },
                {
                  "t": "1796485620000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796489460000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "3840000"
                },
                {
                  "t": "1796493299999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "7679999"
                },
                {
                  "t": "1796506500000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1796506710000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "210000"
                },
                {
                  "t": "1796506919999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "419999"
                },
                {
                  "t": "1796535420000",
                  "k": 2,
                  "blockIndex": 36,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1796536110000",
                  "k": 2,
                  "blockIndex": 36,
                  "nextIndexes": [],
                  "offsetMs": "690000"
                },
                {
                  "t": "1796536799999",
                  "k": 2,
                  "blockIndex": 36,
                  "nextIndexes": [],
                  "offsetMs": "1379999"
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
                "formatVersion": 7,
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
                  "endMs": "1793958660000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1793958660000",
                  "endMs": "1793959980000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1793959980000",
                  "endMs": "1793961300000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1793961300000",
                  "endMs": "1793963160000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1793963160000",
                  "endMs": "1793965020000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1793965020000",
                  "endMs": "1793971140000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1793971140000",
                  "endMs": "1793973780000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1793973780000",
                  "endMs": "1793981460000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1793981460000",
                  "endMs": "1793984100000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1793984100000",
                  "endMs": "1793984520000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793984520000",
                  "endMs": "1793985840000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1793985840000",
                  "endMs": "1793987160000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1793987160000",
                  "endMs": "1793994420000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1793994420000",
                  "endMs": "1793995800000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1793995800000",
                  "endMs": "1793997180000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1793997180000",
                  "endMs": "1793999820000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1793999820000",
                  "endMs": "1794006240000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1794006240000",
                  "endMs": "1794008880000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1794008880000",
                  "endMs": "1794014460000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794014460000",
                  "endMs": "1794015780000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794015780000",
                  "endMs": "1794017100000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794017100000",
                  "endMs": "1794019740000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1794019740000",
                  "endMs": "1794020420000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794020420000",
                  "endMs": "1794025460000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794025460000",
                  "endMs": "1794028100000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1794028100000",
                  "endMs": "1794029420000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1794029420000",
                  "endMs": "1794030740000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1794030740000",
                  "endMs": "1794031160000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794031160000",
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
                  "t": "1793973780000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793977620000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "3840000"
                },
                {
                  "t": "1793981459999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "7679999"
                },
                {
                  "t": "1793994420000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793995110000",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "1793995799999",
                  "k": 2,
                  "blockIndex": 16,
                  "nextIndexes": [
                    17,
                    18
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "1794008880000",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794011670000",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ],
                  "offsetMs": "2790000"
                },
                {
                  "t": "1794014459999",
                  "k": 2,
                  "blockIndex": 21,
                  "nextIndexes": [
                    22,
                    23
                  ],
                  "offsetMs": "5579999"
                },
                {
                  "t": "1794031160000",
                  "k": 2,
                  "blockIndex": 31,
                  "nextIndexes": []
                },
                {
                  "t": "1794031180000",
                  "k": 2,
                  "blockIndex": 31,
                  "nextIndexes": []
                },
                {
                  "t": "1794031199999",
                  "k": 2,
                  "blockIndex": 31,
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
                "formatVersion": 7,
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
                  "endMs": "1794035220000",
                  "itemId": "00000000000000c10000000000000001"
                },
                {
                  "startMs": "1794035220000",
                  "endMs": "1794036600000",
                  "itemId": "00000000000000c10000000000000002"
                },
                {
                  "startMs": "1794036600000",
                  "endMs": "1794039240000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1794039240000",
                  "endMs": "1794040560000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794040560000",
                  "endMs": "1794041880000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794041880000",
                  "endMs": "1794047280000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1794047280000",
                  "endMs": "1794049920000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1794049920000",
                  "endMs": "1794055500000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794055500000",
                  "endMs": "1794058140000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1794058140000",
                  "endMs": "1794059460000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1794059460000",
                  "endMs": "1794060780000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1794060780000",
                  "endMs": "1794066540000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1794066540000",
                  "endMs": "1794069180000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1794069180000",
                  "endMs": "1794071040000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1794071040000",
                  "endMs": "1794072900000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1794072900000",
                  "endMs": "1794079800000",
                  "itemId": "00000000000000f2000000000000000a"
                },
                {
                  "startMs": "1794079800000",
                  "endMs": "1794082440000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794082440000",
                  "endMs": "1794088380000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1794088380000",
                  "endMs": "1794089700000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1794089700000",
                  "endMs": "1794091020000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1794091020000",
                  "endMs": "1794093660000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1794093660000",
                  "endMs": "1794098940000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794098940000",
                  "endMs": "1794105060000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1794105060000",
                  "endMs": "1794112320000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1794112320000",
                  "endMs": "1794114960000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1794114960000",
                  "endMs": "1794116280000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1794116280000",
                  "endMs": "1794117600000",
                  "itemId": "00000000000000a10000000000000001"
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
                  "t": "1794034530000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "690000"
                },
                {
                  "t": "1794035219999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1379999"
                },
                {
                  "t": "1794055500000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794056820000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794058139999",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794069180000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794070110000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1794071039999",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1794082440000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794085410000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "2970000"
                },
                {
                  "t": "1794088379999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "5939999"
                },
                {
                  "t": "1794116280000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1794116940000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "660000"
                },
                {
                  "t": "1794117599999",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "1319999"
                }
              ],
              "errorTimes": [
                "1794031199999",
                "1794117600000"
              ]
            },
            {
              "name": "aligned, last day of the period (head replay)",
              "note": "d = P - 1 on a grid: the day wraps inside the cycle. [L = 5700 min, Lr = 5700 min, P = 4, k = 3, p = 0, d = 3, startRun = 59/79]",
              "settings": {
                "seed": "20791",
                "formatVersion": 7,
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
                "startRun": 59,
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
                  "endMs": "1793952480000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1793952480000",
                  "endMs": "1793953800000",
                  "slate": true
                },
                {
                  "startMs": "1793953800000",
                  "endMs": "1793956440000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1793956440000",
                  "endMs": "1793957400000",
                  "slate": true
                },
                {
                  "startMs": "1793957400000",
                  "endMs": "1793958720000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1793958720000",
                  "endMs": "1793960040000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1793960040000",
                  "endMs": "1793961000000",
                  "slate": true
                },
                {
                  "startMs": "1793961000000",
                  "endMs": "1793963640000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1793963640000",
                  "endMs": "1793964600000",
                  "slate": true
                },
                {
                  "startMs": "1793964600000",
                  "endMs": "1793970180000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1793970180000",
                  "endMs": "1793971800000",
                  "slate": true
                },
                {
                  "startMs": "1793971800000",
                  "endMs": "1793974440000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1793974440000",
                  "endMs": "1793975400000",
                  "slate": true
                },
                {
                  "startMs": "1793975400000",
                  "endMs": "1793976780000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1793976780000",
                  "endMs": "1793978160000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1793978160000",
                  "endMs": "1793979000000",
                  "slate": true
                },
                {
                  "startMs": "1793979000000",
                  "endMs": "1793981640000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1793981640000",
                  "endMs": "1793982600000",
                  "slate": true
                },
                {
                  "startMs": "1793982600000",
                  "endMs": "1793984460000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1793984460000",
                  "endMs": "1793986320000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1793986320000",
                  "endMs": "1793988000000",
                  "slate": true
                },
                {
                  "startMs": "1793988000000",
                  "endMs": "1793989320000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1793989320000",
                  "endMs": "1793990640000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1793990640000",
                  "endMs": "1793991600000",
                  "slate": true
                },
                {
                  "startMs": "1793991600000",
                  "endMs": "1793997720000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1793997720000",
                  "endMs": "1793998800000",
                  "slate": true
                },
                {
                  "startMs": "1793998800000",
                  "endMs": "1793999220000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1793999220000",
                  "endMs": "1794000600000",
                  "slate": true
                },
                {
                  "startMs": "1794000600000",
                  "endMs": "1794003240000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1794003240000",
                  "endMs": "1794004200000",
                  "slate": true
                },
                {
                  "startMs": "1794004200000",
                  "endMs": "1794009240000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794009240000",
                  "endMs": "1794009600000",
                  "slate": true
                },
                {
                  "startMs": "1794009600000",
                  "endMs": "1794012240000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1794012240000",
                  "endMs": "1794013200000",
                  "slate": true
                },
                {
                  "startMs": "1794013200000",
                  "endMs": "1794014520000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794014520000",
                  "endMs": "1794015840000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1794015840000",
                  "endMs": "1794016800000",
                  "slate": true
                },
                {
                  "startMs": "1794016800000",
                  "endMs": "1794017480000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794017480000",
                  "endMs": "1794018600000",
                  "slate": true
                },
                {
                  "startMs": "1794018600000",
                  "endMs": "1794021240000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794021240000",
                  "endMs": "1794022200000",
                  "slate": true
                },
                {
                  "startMs": "1794022200000",
                  "endMs": "1794027480000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794027480000",
                  "endMs": "1794027600000",
                  "slate": true
                },
                {
                  "startMs": "1794027600000",
                  "endMs": "1794030240000",
                  "itemId": "00000000000000b10000000000000007"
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
                  "t": "1793948640000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3840000"
                },
                {
                  "t": "1793952479999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "7679999"
                },
                {
                  "t": "1793952480000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793953140000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793953799999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793978160000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1793978580000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1793978999999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1793989320000",
                  "k": 2,
                  "blockIndex": 22,
                  "nextIndexes": [
                    23,
                    24
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793989980000",
                  "k": 2,
                  "blockIndex": 22,
                  "nextIndexes": [
                    23,
                    24
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1793990639999",
                  "k": 2,
                  "blockIndex": 22,
                  "nextIndexes": [
                    23,
                    24
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1794004200000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [
                    31,
                    32
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794006720000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [
                    31,
                    32
                  ],
                  "offsetMs": "2520000"
                },
                {
                  "t": "1794009239999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [
                    31,
                    32
                  ],
                  "offsetMs": "5039999"
                },
                {
                  "t": "1794030240000",
                  "k": 2,
                  "blockIndex": 44,
                  "nextIndexes": []
                },
                {
                  "t": "1794030720000",
                  "k": 2,
                  "blockIndex": 44,
                  "nextIndexes": []
                },
                {
                  "t": "1794031199999",
                  "k": 2,
                  "blockIndex": 44,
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
                "formatVersion": 7,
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
                  "endMs": "1794033840000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794033840000",
                  "endMs": "1794034800000",
                  "slate": true
                },
                {
                  "startMs": "1794034800000",
                  "endMs": "1794036120000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1794036120000",
                  "endMs": "1794037440000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1794037440000",
                  "endMs": "1794038400000",
                  "slate": true
                },
                {
                  "startMs": "1794038400000",
                  "endMs": "1794046080000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1794046080000",
                  "endMs": "1794047400000",
                  "slate": true
                },
                {
                  "startMs": "1794047400000",
                  "endMs": "1794050040000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1794050040000",
                  "endMs": "1794051000000",
                  "slate": true
                },
                {
                  "startMs": "1794051000000",
                  "endMs": "1794052380000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1794052380000",
                  "endMs": "1794053760000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1794053760000",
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
                  "endMs": "1794059040000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1794059040000",
                  "endMs": "1794060000000",
                  "slate": true
                },
                {
                  "startMs": "1794060000000",
                  "endMs": "1794066660000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1794066660000",
                  "endMs": "1794067200000",
                  "slate": true
                },
                {
                  "startMs": "1794067200000",
                  "endMs": "1794073320000",
                  "itemId": "00000000000000f10000000000000001"
                },
                {
                  "startMs": "1794073320000",
                  "endMs": "1794074400000",
                  "slate": true
                },
                {
                  "startMs": "1794074400000",
                  "endMs": "1794079680000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794079680000",
                  "endMs": "1794079800000",
                  "slate": true
                },
                {
                  "startMs": "1794079800000",
                  "endMs": "1794081120000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794081120000",
                  "endMs": "1794082440000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1794082440000",
                  "endMs": "1794083400000",
                  "slate": true
                },
                {
                  "startMs": "1794083400000",
                  "endMs": "1794085260000",
                  "itemId": "00000000000000d10000000000000007"
                },
                {
                  "startMs": "1794085260000",
                  "endMs": "1794087120000",
                  "itemId": "00000000000000d10000000000000008"
                },
                {
                  "startMs": "1794087120000",
                  "endMs": "1794088800000",
                  "slate": true
                },
                {
                  "startMs": "1794088800000",
                  "endMs": "1794091440000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1794091440000",
                  "endMs": "1794092400000",
                  "slate": true
                },
                {
                  "startMs": "1794092400000",
                  "endMs": "1794093720000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794093720000",
                  "endMs": "1794095040000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794095040000",
                  "endMs": "1794096000000",
                  "slate": true
                },
                {
                  "startMs": "1794096000000",
                  "endMs": "1794098640000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1794098640000",
                  "endMs": "1794099600000",
                  "slate": true
                },
                {
                  "startMs": "1794099600000",
                  "endMs": "1794106020000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1794106020000",
                  "endMs": "1794106800000",
                  "slate": true
                },
                {
                  "startMs": "1794106800000",
                  "endMs": "1794109440000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1794109440000",
                  "endMs": "1794110400000",
                  "slate": true
                },
                {
                  "startMs": "1794110400000",
                  "endMs": "1794111080000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794111080000",
                  "endMs": "1794112200000",
                  "slate": true
                },
                {
                  "startMs": "1794112200000",
                  "endMs": "1794113520000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1794113520000",
                  "endMs": "1794114840000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1794114840000",
                  "endMs": "1794115800000",
                  "slate": true
                },
                {
                  "startMs": "1794115800000",
                  "endMs": "1794117120000",
                  "itemId": "00000000000000a1000000000000000b"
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
                  ]
                },
                {
                  "t": "1794034320000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1794034799999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1794059040000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1794059520000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1794059999999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1794081120000",
                  "k": 2,
                  "blockIndex": 23,
                  "nextIndexes": [
                    24,
                    25
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794081780000",
                  "k": 2,
                  "blockIndex": 23,
                  "nextIndexes": [
                    24,
                    25
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1794082439999",
                  "k": 2,
                  "blockIndex": 23,
                  "nextIndexes": [
                    24,
                    25
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1794092400000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [
                    31,
                    32
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794093060000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [
                    31,
                    32
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1794093719999",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [
                    31,
                    32
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1794117120000",
                  "k": 2,
                  "blockIndex": 45,
                  "nextIndexes": []
                },
                {
                  "t": "1794117360000",
                  "k": 2,
                  "blockIndex": 45,
                  "nextIndexes": []
                },
                {
                  "t": "1794117599999",
                  "k": 2,
                  "blockIndex": 45,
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
                "formatVersion": 7,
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
                  "endMs": "1794471660000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1794471660000",
                  "endMs": "1794472980000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1794472980000",
                  "endMs": "1794474300000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1794474300000",
                  "endMs": "1794475680000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1794475680000",
                  "endMs": "1794477060000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1794477060000",
                  "endMs": "1794477600000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1794477600000",
                  "endMs": "1794484260000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1794484260000",
                  "endMs": "1794485580000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794485580000",
                  "endMs": "1794486900000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1794486900000",
                  "endMs": "1794492300000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1794492300000",
                  "endMs": "1794494160000",
                  "itemId": "00000000000000d10000000000000007"
                },
                {
                  "startMs": "1794494160000",
                  "endMs": "1794496020000",
                  "itemId": "00000000000000d10000000000000008"
                },
                {
                  "startMs": "1794496020000",
                  "endMs": "1794501300000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794501300000",
                  "endMs": "1794502160000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1794502160000",
                  "endMs": "1794503480000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794503480000",
                  "endMs": "1794504800000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794504800000",
                  "endMs": "1794510380000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794510380000",
                  "endMs": "1794510780000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1794510780000",
                  "endMs": "1794515820000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794515820000",
                  "endMs": "1794516680000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1794516680000",
                  "endMs": "1794518000000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1794518000000",
                  "endMs": "1794519320000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1794519320000",
                  "endMs": "1794520700000",
                  "itemId": "00000000000000c10000000000000009"
                },
                {
                  "startMs": "1794520700000",
                  "endMs": "1794521120000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794521120000",
                  "endMs": "1794528620000",
                  "itemId": "00000000000000f10000000000000004"
                },
                {
                  "startMs": "1794528620000",
                  "endMs": "1794529940000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1794529940000",
                  "endMs": "1794531260000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1794531260000",
                  "endMs": "1794531660000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1794531660000",
                  "endMs": "1794532480000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1794532480000",
                  "endMs": "1794534340000",
                  "itemId": "00000000000000d10000000000000001"
                },
                {
                  "startMs": "1794534340000",
                  "endMs": "1794536200000",
                  "itemId": "00000000000000d10000000000000002"
                },
                {
                  "startMs": "1794536200000",
                  "endMs": "1794543100000",
                  "itemId": "00000000000000f2000000000000000a"
                },
                {
                  "startMs": "1794543100000",
                  "endMs": "1794544420000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1794544420000",
                  "endMs": "1794545740000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1794545740000",
                  "endMs": "1794547120000",
                  "itemId": "00000000000000c10000000000000001"
                },
                {
                  "startMs": "1794547120000",
                  "endMs": "1794548500000",
                  "itemId": "00000000000000c10000000000000002"
                },
                {
                  "startMs": "1794548500000",
                  "endMs": "1794548920000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794548920000",
                  "endMs": "1794549600000",
                  "itemId": "00000000000000f30000000000000002"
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
                  "t": "1794494160000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794495090000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1794496019999",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1794510780000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794513300000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "2520000"
                },
                {
                  "t": "1794515819999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "5039999"
                },
                {
                  "t": "1794521120000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794524870000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "3750000"
                },
                {
                  "t": "1794528619999",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "7499999"
                },
                {
                  "t": "1794548920000",
                  "k": 2,
                  "blockIndex": 39,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1794549260000",
                  "k": 2,
                  "blockIndex": 39,
                  "nextIndexes": [],
                  "offsetMs": "340000"
                },
                {
                  "t": "1794549599999",
                  "k": 2,
                  "blockIndex": 39,
                  "nextIndexes": [],
                  "offsetMs": "679999"
                }
              ],
              "errorTimes": [
                "1794463199999",
                "1794549600000"
              ]
            },
            {
              "name": "off the grid, the same day with the full pool",
              "note": "The same n as the case before, with B back. [L = 4407 min, Lr = 4407 min, P = 4, k = 9, p = 2, d = 1, startRun = 26/79]",
              "settings": {
                "seed": "5",
                "formatVersion": 7,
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
                "startRun": 26,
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
                  "endMs": "1794465840000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1794465840000",
                  "endMs": "1794467700000",
                  "itemId": "00000000000000d10000000000000003"
                },
                {
                  "startMs": "1794467700000",
                  "endMs": "1794469560000",
                  "itemId": "00000000000000d10000000000000004"
                },
                {
                  "startMs": "1794469560000",
                  "endMs": "1794472200000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794472200000",
                  "endMs": "1794472880000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794472880000",
                  "endMs": "1794474200000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794474200000",
                  "endMs": "1794475520000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794475520000",
                  "endMs": "1794478160000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1794478160000",
                  "endMs": "1794484580000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1794484580000",
                  "endMs": "1794487220000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1794487220000",
                  "endMs": "1794493880000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1794493880000",
                  "endMs": "1794496520000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1794496520000",
                  "endMs": "1794497840000",
                  "itemId": "00000000000000a10000000000000009"
                },
                {
                  "startMs": "1794497840000",
                  "endMs": "1794499160000",
                  "itemId": "00000000000000a1000000000000000a"
                },
                {
                  "startMs": "1794499160000",
                  "endMs": "1794506240000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1794506240000",
                  "endMs": "1794508880000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1794508880000",
                  "endMs": "1794510260000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1794510260000",
                  "endMs": "1794511640000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1794511640000",
                  "endMs": "1794514280000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1794514280000",
                  "endMs": "1794515600000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1794515600000",
                  "endMs": "1794516920000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1794516920000",
                  "endMs": "1794518780000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1794518780000",
                  "endMs": "1794520640000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1794520640000",
                  "endMs": "1794523280000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1794523280000",
                  "endMs": "1794530180000",
                  "itemId": "00000000000000f2000000000000000a"
                },
                {
                  "startMs": "1794530180000",
                  "endMs": "1794532820000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1794532820000",
                  "endMs": "1794534140000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1794534140000",
                  "endMs": "1794535460000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1794535460000",
                  "endMs": "1794535880000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794535880000",
                  "endMs": "1794538520000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1794538520000",
                  "endMs": "1794543800000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794543800000",
                  "endMs": "1794546440000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1794546440000",
                  "endMs": "1794547760000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1794547760000",
                  "endMs": "1794549080000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1794549080000",
                  "endMs": "1794549500000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794549500000",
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
                  "t": "1794464520000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794465839999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794465840000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794466770000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "930000"
                },
                {
                  "t": "1794467699999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1859999"
                },
                {
                  "t": "1794496520000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794497180000",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "660000"
                },
                {
                  "t": "1794497839999",
                  "k": 2,
                  "blockIndex": 12,
                  "nextIndexes": [
                    13,
                    14
                  ],
                  "offsetMs": "1319999"
                },
                {
                  "t": "1794511640000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794512960000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "1320000"
                },
                {
                  "t": "1794514279999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "2639999"
                },
                {
                  "t": "1794523280000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1794526730000",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "3450000"
                },
                {
                  "t": "1794530179999",
                  "k": 2,
                  "blockIndex": 24,
                  "nextIndexes": [
                    25,
                    26
                  ],
                  "offsetMs": "6899999"
                },
                {
                  "t": "1794549500000",
                  "k": 2,
                  "blockIndex": 35,
                  "nextIndexes": []
                },
                {
                  "t": "1794549550000",
                  "k": 2,
                  "blockIndex": 35,
                  "nextIndexes": []
                },
                {
                  "t": "1794549599999",
                  "k": 2,
                  "blockIndex": 35,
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
                "formatVersion": 7,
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
                  "endMs": "1797146960000",
                  "break": true
                },
                {
                  "startMs": "1797146960000",
                  "endMs": "1797148160000",
                  "itemId": "00000000000000770000000000000007"
                },
                {
                  "startMs": "1797148160000",
                  "endMs": "1797153800000",
                  "itemId": "00000000000000780000000000000011"
                },
                {
                  "startMs": "1797153800000",
                  "endMs": "1797153940000",
                  "break": true
                },
                {
                  "startMs": "1797153940000",
                  "endMs": "1797160600000",
                  "itemId": "00000000000000780000000000000015"
                },
                {
                  "startMs": "1797160600000",
                  "endMs": "1797161800000",
                  "itemId": "00000000000000770000000000000001"
                },
                {
                  "startMs": "1797161800000",
                  "endMs": "1797163000000",
                  "itemId": "00000000000000770000000000000002"
                },
                {
                  "startMs": "1797163000000",
                  "endMs": "1797163140000",
                  "break": true
                },
                {
                  "startMs": "1797163140000",
                  "endMs": "1797169200000",
                  "itemId": "00000000000000780000000000000002"
                },
                {
                  "startMs": "1797169200000",
                  "endMs": "1797175680000",
                  "itemId": "00000000000000780000000000000012"
                },
                {
                  "startMs": "1797175680000",
                  "endMs": "1797175820000",
                  "break": true
                },
                {
                  "startMs": "1797175820000",
                  "endMs": "1797182060000",
                  "itemId": "00000000000000780000000000000008"
                },
                {
                  "startMs": "1797182060000",
                  "endMs": "1797183260000",
                  "itemId": "00000000000000770000000000000003"
                },
                {
                  "startMs": "1797183260000",
                  "endMs": "1797184460000",
                  "itemId": "00000000000000770000000000000004"
                },
                {
                  "startMs": "1797184460000",
                  "endMs": "1797184600000",
                  "break": true
                },
                {
                  "startMs": "1797184600000",
                  "endMs": "1797190960000",
                  "itemId": "0000000000000078000000000000000d"
                },
                {
                  "startMs": "1797190960000",
                  "endMs": "1797196780000",
                  "itemId": "0000000000000078000000000000000c"
                },
                {
                  "startMs": "1797196780000",
                  "endMs": "1797196920000",
                  "break": true
                },
                {
                  "startMs": "1797196920000",
                  "endMs": "1797198120000",
                  "itemId": "00000000000000770000000000000005"
                },
                {
                  "startMs": "1797198120000",
                  "endMs": "1797199320000",
                  "itemId": "00000000000000770000000000000006"
                },
                {
                  "startMs": "1797199320000",
                  "endMs": "1797204900000",
                  "itemId": "00000000000000780000000000000005"
                },
                {
                  "startMs": "1797204900000",
                  "endMs": "1797205040000",
                  "break": true
                },
                {
                  "startMs": "1797205040000",
                  "endMs": "1797210740000",
                  "itemId": "00000000000000780000000000000001"
                },
                {
                  "startMs": "1797210740000",
                  "endMs": "1797211940000",
                  "itemId": "00000000000000770000000000000007"
                },
                {
                  "startMs": "1797211940000",
                  "endMs": "1797212080000",
                  "break": true
                },
                {
                  "startMs": "1797212080000",
                  "endMs": "1797218260000",
                  "itemId": "00000000000000780000000000000014"
                },
                {
                  "startMs": "1797218260000",
                  "endMs": "1797225460000",
                  "itemId": "0000000000000078000000000000000a"
                },
                {
                  "startMs": "1797225460000",
                  "endMs": "1797226660000",
                  "itemId": "00000000000000770000000000000001"
                },
                {
                  "startMs": "1797226660000",
                  "endMs": "1797227860000",
                  "itemId": "00000000000000770000000000000002"
                },
                {
                  "startMs": "1797227860000",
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
                  ]
                },
                {
                  "t": "1797146890000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1797146959999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1797169200000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797172440000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "3240000"
                },
                {
                  "t": "1797175679999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "6479999"
                },
                {
                  "t": "1797184460000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1797184530000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1797184599999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ]
                },
                {
                  "t": "1797198120000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797198720000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "600000"
                },
                {
                  "t": "1797199319999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "1199999"
                },
                {
                  "t": "1797227860000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                },
                {
                  "t": "1797227930000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": []
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 30,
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
                "formatVersion": 7,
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
                "formatVersion": 7,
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
                "formatVersion": 7,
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
                "formatVersion": 7,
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
              "note": "The 45-minute series is trimmed to 26 of 40 episodes (19.5 h) by a 20 h cap; the rung counts it at 20 h, so Lr is 48.25 h while L is 47.75 h: m = 3 where plain L gives 2. [L = 2865 min, Lr = 2895 min, P = 3, k = 40, p = 13, d = 1, startRun = 28/55]",
              "settings": {
                "seed": "5",
                "formatVersion": 7,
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
                "startRun": 28,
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
                  "itemId": "00000000000000cb0000000000000007"
                },
                {
                  "startMs": "1797145200000",
                  "endMs": "1797147900000",
                  "itemId": "00000000000000ca0000000000000011"
                },
                {
                  "startMs": "1797147900000",
                  "endMs": "1797151500000",
                  "itemId": "00000000000000cb0000000000000019"
                },
                {
                  "startMs": "1797151500000",
                  "endMs": "1797154200000",
                  "itemId": "00000000000000ca0000000000000012"
                },
                {
                  "startMs": "1797154200000",
                  "endMs": "1797157800000",
                  "itemId": "00000000000000cb0000000000000006"
                },
                {
                  "startMs": "1797157800000",
                  "endMs": "1797160500000",
                  "itemId": "00000000000000ca0000000000000013"
                },
                {
                  "startMs": "1797160500000",
                  "endMs": "1797164100000",
                  "itemId": "00000000000000cb0000000000000017"
                },
                {
                  "startMs": "1797164100000",
                  "endMs": "1797166800000",
                  "itemId": "00000000000000ca0000000000000014"
                },
                {
                  "startMs": "1797166800000",
                  "endMs": "1797170400000",
                  "itemId": "00000000000000cb0000000000000010"
                },
                {
                  "startMs": "1797170400000",
                  "endMs": "1797173100000",
                  "itemId": "00000000000000ca0000000000000015"
                },
                {
                  "startMs": "1797173100000",
                  "endMs": "1797176700000",
                  "itemId": "00000000000000cb000000000000000b"
                },
                {
                  "startMs": "1797176700000",
                  "endMs": "1797179400000",
                  "itemId": "00000000000000ca0000000000000016"
                },
                {
                  "startMs": "1797179400000",
                  "endMs": "1797183000000",
                  "itemId": "00000000000000cb0000000000000018"
                },
                {
                  "startMs": "1797183000000",
                  "endMs": "1797185700000",
                  "itemId": "00000000000000ca0000000000000017"
                },
                {
                  "startMs": "1797185700000",
                  "endMs": "1797189300000",
                  "itemId": "00000000000000cb000000000000000d"
                },
                {
                  "startMs": "1797189300000",
                  "endMs": "1797192000000",
                  "itemId": "00000000000000ca0000000000000018"
                },
                {
                  "startMs": "1797192000000",
                  "endMs": "1797195600000",
                  "itemId": "00000000000000cb0000000000000015"
                },
                {
                  "startMs": "1797195600000",
                  "endMs": "1797198300000",
                  "itemId": "00000000000000ca0000000000000019"
                },
                {
                  "startMs": "1797198300000",
                  "endMs": "1797201900000",
                  "itemId": "00000000000000cb000000000000001b"
                },
                {
                  "startMs": "1797201900000",
                  "endMs": "1797204600000",
                  "itemId": "00000000000000ca000000000000001a"
                },
                {
                  "startMs": "1797204600000",
                  "endMs": "1797208200000",
                  "itemId": "00000000000000cb0000000000000014"
                },
                {
                  "startMs": "1797208200000",
                  "endMs": "1797210900000",
                  "itemId": "00000000000000ca0000000000000001"
                },
                {
                  "startMs": "1797210900000",
                  "endMs": "1797214500000",
                  "itemId": "00000000000000cb0000000000000016"
                },
                {
                  "startMs": "1797214500000",
                  "endMs": "1797218100000",
                  "itemId": "00000000000000cb000000000000000f"
                },
                {
                  "startMs": "1797218100000",
                  "endMs": "1797220800000",
                  "itemId": "00000000000000ca0000000000000002"
                },
                {
                  "startMs": "1797220800000",
                  "endMs": "1797224400000",
                  "itemId": "00000000000000cb0000000000000001"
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
                  "t": "1797146550000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797147899999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797170400000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797171750000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797173099999",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797185700000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797187500000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797189299999",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797198300000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797200100000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797201899999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797227100000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797227550000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "450000"
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 27,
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
                "formatVersion": 7,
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
                  "endMs": "1797230700000",
                  "itemId": "00000000000000ca0000000000000004"
                },
                {
                  "startMs": "1797230700000",
                  "endMs": "1797234300000",
                  "itemId": "00000000000000cb000000000000001a"
                },
                {
                  "startMs": "1797234300000",
                  "endMs": "1797237900000",
                  "itemId": "00000000000000cb0000000000000009"
                },
                {
                  "startMs": "1797237900000",
                  "endMs": "1797241500000",
                  "itemId": "00000000000000cb0000000000000011"
                },
                {
                  "startMs": "1797241500000",
                  "endMs": "1797244200000",
                  "itemId": "00000000000000ca0000000000000005"
                },
                {
                  "startMs": "1797244200000",
                  "endMs": "1797247800000",
                  "itemId": "00000000000000cb000000000000000e"
                },
                {
                  "startMs": "1797247800000",
                  "endMs": "1797250500000",
                  "itemId": "00000000000000ca0000000000000006"
                },
                {
                  "startMs": "1797250500000",
                  "endMs": "1797254100000",
                  "itemId": "00000000000000cb000000000000000a"
                },
                {
                  "startMs": "1797254100000",
                  "endMs": "1797256800000",
                  "itemId": "00000000000000ca0000000000000007"
                },
                {
                  "startMs": "1797256800000",
                  "endMs": "1797260400000",
                  "itemId": "00000000000000cb000000000000001c"
                },
                {
                  "startMs": "1797260400000",
                  "endMs": "1797263100000",
                  "itemId": "00000000000000ca0000000000000008"
                },
                {
                  "startMs": "1797263100000",
                  "endMs": "1797266700000",
                  "itemId": "00000000000000cb0000000000000013"
                },
                {
                  "startMs": "1797266700000",
                  "endMs": "1797269400000",
                  "itemId": "00000000000000ca0000000000000009"
                },
                {
                  "startMs": "1797269400000",
                  "endMs": "1797270300000",
                  "itemId": "00000000000000cb000000000000001d"
                },
                {
                  "startMs": "1797270300000",
                  "endMs": "1797273900000",
                  "itemId": "00000000000000cb0000000000000005"
                },
                {
                  "startMs": "1797273900000",
                  "endMs": "1797276600000",
                  "itemId": "00000000000000ca000000000000000a"
                },
                {
                  "startMs": "1797276600000",
                  "endMs": "1797280200000",
                  "itemId": "00000000000000cb0000000000000003"
                },
                {
                  "startMs": "1797280200000",
                  "endMs": "1797282900000",
                  "itemId": "00000000000000ca000000000000000b"
                },
                {
                  "startMs": "1797282900000",
                  "endMs": "1797286500000",
                  "itemId": "00000000000000cb0000000000000012"
                },
                {
                  "startMs": "1797286500000",
                  "endMs": "1797289200000",
                  "itemId": "00000000000000ca000000000000000c"
                },
                {
                  "startMs": "1797289200000",
                  "endMs": "1797292800000",
                  "itemId": "00000000000000cb0000000000000004"
                },
                {
                  "startMs": "1797292800000",
                  "endMs": "1797295500000",
                  "itemId": "00000000000000ca000000000000001b"
                },
                {
                  "startMs": "1797295500000",
                  "endMs": "1797299100000",
                  "itemId": "00000000000000cb0000000000000008"
                },
                {
                  "startMs": "1797299100000",
                  "endMs": "1797301800000",
                  "itemId": "00000000000000ca000000000000001c"
                },
                {
                  "startMs": "1797301800000",
                  "endMs": "1797305400000",
                  "itemId": "00000000000000cb0000000000000002"
                },
                {
                  "startMs": "1797305400000",
                  "endMs": "1797308100000",
                  "itemId": "00000000000000ca000000000000001d"
                },
                {
                  "startMs": "1797308100000",
                  "endMs": "1797311700000",
                  "itemId": "00000000000000cb000000000000000c"
                },
                {
                  "startMs": "1797311700000",
                  "endMs": "1797314400000",
                  "itemId": "00000000000000ca000000000000001e"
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
                  "t": "1797229350000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797230699999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797230700000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797232500000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797234299999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797256800000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797258600000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797260399999",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797270300000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797272100000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797273899999",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797282900000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797284700000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797286499999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797311700000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797313050000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797314399999",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "2699999"
                }
              ],
              "errorTimes": [
                "1797227999999",
                "1797314400000"
              ]
            },
            {
              "name": "the capped series without its keeps",
              "note": "The same pool with no keeps: the trim window does not apply and L = Lr. [L = 3495 min, Lr = 3495 min, P = 3, k = 40, p = 13, d = 1, startRun = 28/69]",
              "settings": {
                "seed": "5",
                "formatVersion": 7,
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
                "startRun": 28,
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
                  "itemId": "00000000000000cb000000000000000c"
                },
                {
                  "startMs": "1797145200000",
                  "endMs": "1797147900000",
                  "itemId": "00000000000000ca0000000000000013"
                },
                {
                  "startMs": "1797147900000",
                  "endMs": "1797151500000",
                  "itemId": "00000000000000cb0000000000000007"
                },
                {
                  "startMs": "1797151500000",
                  "endMs": "1797154200000",
                  "itemId": "00000000000000ca0000000000000014"
                },
                {
                  "startMs": "1797154200000",
                  "endMs": "1797157800000",
                  "itemId": "00000000000000cb0000000000000019"
                },
                {
                  "startMs": "1797157800000",
                  "endMs": "1797160500000",
                  "itemId": "00000000000000ca0000000000000015"
                },
                {
                  "startMs": "1797160500000",
                  "endMs": "1797164100000",
                  "itemId": "00000000000000cb0000000000000006"
                },
                {
                  "startMs": "1797164100000",
                  "endMs": "1797166800000",
                  "itemId": "00000000000000ca0000000000000016"
                },
                {
                  "startMs": "1797166800000",
                  "endMs": "1797170400000",
                  "itemId": "00000000000000cb0000000000000017"
                },
                {
                  "startMs": "1797170400000",
                  "endMs": "1797173100000",
                  "itemId": "00000000000000ca0000000000000017"
                },
                {
                  "startMs": "1797173100000",
                  "endMs": "1797176700000",
                  "itemId": "00000000000000cb0000000000000010"
                },
                {
                  "startMs": "1797176700000",
                  "endMs": "1797179400000",
                  "itemId": "00000000000000ca0000000000000018"
                },
                {
                  "startMs": "1797179400000",
                  "endMs": "1797183000000",
                  "itemId": "00000000000000cb000000000000000b"
                },
                {
                  "startMs": "1797183000000",
                  "endMs": "1797185700000",
                  "itemId": "00000000000000ca0000000000000019"
                },
                {
                  "startMs": "1797185700000",
                  "endMs": "1797189300000",
                  "itemId": "00000000000000cb0000000000000018"
                },
                {
                  "startMs": "1797189300000",
                  "endMs": "1797192000000",
                  "itemId": "00000000000000ca000000000000001a"
                },
                {
                  "startMs": "1797192000000",
                  "endMs": "1797195600000",
                  "itemId": "00000000000000cb000000000000000d"
                },
                {
                  "startMs": "1797195600000",
                  "endMs": "1797198300000",
                  "itemId": "00000000000000ca000000000000001b"
                },
                {
                  "startMs": "1797198300000",
                  "endMs": "1797201900000",
                  "itemId": "00000000000000cb0000000000000015"
                },
                {
                  "startMs": "1797201900000",
                  "endMs": "1797204600000",
                  "itemId": "00000000000000ca000000000000001c"
                },
                {
                  "startMs": "1797204600000",
                  "endMs": "1797208200000",
                  "itemId": "00000000000000cb000000000000001b"
                },
                {
                  "startMs": "1797208200000",
                  "endMs": "1797210900000",
                  "itemId": "00000000000000ca000000000000001d"
                },
                {
                  "startMs": "1797210900000",
                  "endMs": "1797214500000",
                  "itemId": "00000000000000cb0000000000000014"
                },
                {
                  "startMs": "1797214500000",
                  "endMs": "1797217200000",
                  "itemId": "00000000000000ca000000000000001e"
                },
                {
                  "startMs": "1797217200000",
                  "endMs": "1797220800000",
                  "itemId": "00000000000000cb0000000000000016"
                },
                {
                  "startMs": "1797220800000",
                  "endMs": "1797223500000",
                  "itemId": "00000000000000ca000000000000001f"
                },
                {
                  "startMs": "1797223500000",
                  "endMs": "1797227100000",
                  "itemId": "00000000000000cb000000000000000f"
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
                  "t": "1797146550000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797147899999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797170400000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797171750000",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797173099999",
                  "k": 2,
                  "blockIndex": 9,
                  "nextIndexes": [
                    10,
                    11
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797185700000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797187500000",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797189299999",
                  "k": 2,
                  "blockIndex": 14,
                  "nextIndexes": [
                    15,
                    16
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797198300000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797200100000",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797201899999",
                  "k": 2,
                  "blockIndex": 18,
                  "nextIndexes": [
                    19,
                    20
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797227100000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797227550000",
                  "k": 2,
                  "blockIndex": 27,
                  "nextIndexes": [],
                  "offsetMs": "450000"
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 27,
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
                "formatVersion": 7,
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
                  "endMs": "1797147900000",
                  "itemId": "00000000000000cc000000000000000d"
                },
                {
                  "startMs": "1797147900000",
                  "endMs": "1797148800000",
                  "slate": true
                },
                {
                  "startMs": "1797148800000",
                  "endMs": "1797152400000",
                  "itemId": "00000000000000cd000000000000001d"
                },
                {
                  "startMs": "1797152400000",
                  "endMs": "1797156000000",
                  "itemId": "00000000000000cd000000000000000b"
                },
                {
                  "startMs": "1797156000000",
                  "endMs": "1797158700000",
                  "itemId": "00000000000000cc000000000000000e"
                },
                {
                  "startMs": "1797158700000",
                  "endMs": "1797159600000",
                  "slate": true
                },
                {
                  "startMs": "1797159600000",
                  "endMs": "1797163200000",
                  "itemId": "00000000000000cd0000000000000001"
                },
                {
                  "startMs": "1797163200000",
                  "endMs": "1797165900000",
                  "itemId": "00000000000000cc000000000000000f"
                },
                {
                  "startMs": "1797165900000",
                  "endMs": "1797166800000",
                  "slate": true
                },
                {
                  "startMs": "1797166800000",
                  "endMs": "1797170400000",
                  "itemId": "00000000000000cd0000000000000011"
                },
                {
                  "startMs": "1797170400000",
                  "endMs": "1797173100000",
                  "itemId": "00000000000000cc0000000000000010"
                },
                {
                  "startMs": "1797173100000",
                  "endMs": "1797174000000",
                  "slate": true
                },
                {
                  "startMs": "1797174000000",
                  "endMs": "1797177600000",
                  "itemId": "00000000000000cd000000000000000d"
                },
                {
                  "startMs": "1797177600000",
                  "endMs": "1797181200000",
                  "itemId": "00000000000000cd000000000000000a"
                },
                {
                  "startMs": "1797181200000",
                  "endMs": "1797184800000",
                  "itemId": "00000000000000cd000000000000001c"
                },
                {
                  "startMs": "1797184800000",
                  "endMs": "1797188400000",
                  "itemId": "00000000000000cd0000000000000012"
                },
                {
                  "startMs": "1797188400000",
                  "endMs": "1797191100000",
                  "itemId": "00000000000000cc0000000000000011"
                },
                {
                  "startMs": "1797191100000",
                  "endMs": "1797192000000",
                  "slate": true
                },
                {
                  "startMs": "1797192000000",
                  "endMs": "1797195600000",
                  "itemId": "00000000000000cd0000000000000006"
                },
                {
                  "startMs": "1797195600000",
                  "endMs": "1797199200000",
                  "itemId": "00000000000000cd0000000000000018"
                },
                {
                  "startMs": "1797199200000",
                  "endMs": "1797202800000",
                  "itemId": "00000000000000cd0000000000000007"
                },
                {
                  "startMs": "1797202800000",
                  "endMs": "1797205500000",
                  "itemId": "00000000000000cc0000000000000012"
                },
                {
                  "startMs": "1797205500000",
                  "endMs": "1797206400000",
                  "slate": true
                },
                {
                  "startMs": "1797206400000",
                  "endMs": "1797210000000",
                  "itemId": "00000000000000cd0000000000000008"
                },
                {
                  "startMs": "1797210000000",
                  "endMs": "1797213600000",
                  "itemId": "00000000000000cd0000000000000017"
                },
                {
                  "startMs": "1797213600000",
                  "endMs": "1797217200000",
                  "itemId": "00000000000000cd000000000000000e"
                },
                {
                  "startMs": "1797217200000",
                  "endMs": "1797220800000",
                  "itemId": "00000000000000cd0000000000000013"
                },
                {
                  "startMs": "1797220800000",
                  "endMs": "1797223500000",
                  "itemId": "00000000000000cc0000000000000013"
                },
                {
                  "startMs": "1797223500000",
                  "endMs": "1797224400000",
                  "slate": true
                },
                {
                  "startMs": "1797224400000",
                  "endMs": "1797228000000",
                  "itemId": "00000000000000cd000000000000000c"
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
                  "t": "1797146550000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "1350000"
                },
                {
                  "t": "1797147899999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ],
                  "offsetMs": "2699999"
                },
                {
                  "t": "1797166800000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797168600000",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797170399999",
                  "k": 2,
                  "blockIndex": 10,
                  "nextIndexes": [
                    11,
                    12
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797181200000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797183000000",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797184799999",
                  "k": 2,
                  "blockIndex": 15,
                  "nextIndexes": [
                    16,
                    17
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797195600000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1797197400000",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797199199999",
                  "k": 2,
                  "blockIndex": 20,
                  "nextIndexes": [
                    21,
                    22
                  ],
                  "offsetMs": "3599999"
                },
                {
                  "t": "1797224400000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "0"
                },
                {
                  "t": "1797226200000",
                  "k": 2,
                  "blockIndex": 30,
                  "nextIndexes": [],
                  "offsetMs": "1800000"
                },
                {
                  "t": "1797227999999",
                  "k": 2,
                  "blockIndex": 30,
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
                "formatVersion": 7,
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
                "formatVersion": 7,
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
              "name": "shuffle at 7, off the grid: the layout of version 5",
              "note": "A file that says 7 lays shuffle out as version 5 does, with a pool above 1.5 epochs: no passes, and the end of the day is spread. [format 5 layout, L = 2943 min]",
              "settings": {
                "seed": "11",
                "formatVersion": 7,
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
              "name": "chronological at 7, off the grid: the layout of version 5",
              "note": "A file that says 7 lays chronological out as version 5 does, with a pool above 1.5 epochs: no passes, and the end of the day is spread. [format 5 layout, L = 2943 min]",
              "settings": {
                "seed": "11",
                "formatVersion": 7,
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
              "name": "shuffle at 7, aligned: the layout of version 5",
              "note": "Shuffle on a grid at 7: the version 5 layout and the best fit at the end. [format 5 layout, L = 3870 min]",
              "settings": {
                "seed": "11",
                "formatVersion": 7,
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
              "note": "The fill places several episodes of one series as one unit; they lie on both sides of the wrap of the rotated list, and the unit's order is the order of their indexes in that list (0 = the start run), not the order from the fill's start. [format 5 layout, L = 861 min]",
              "settings": {
                "seed": "804424",
                "formatVersion": 7,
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
                  "000000000000005e000000000000000a": 3
                }
              },
              "items": [
                {
                  "id": "00000000000001000000000000000001",
                  "kind": "episode",
                  "runtimeMs": "480000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-01-01",
                  "seriesId": "000000000000005e000000000000000a",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000001000000000000000002",
                  "kind": "episode",
                  "runtimeMs": "480000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-01-02",
                  "seriesId": "000000000000005e000000000000000a",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000001000000000000000003",
                  "kind": "episode",
                  "runtimeMs": "480000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2010-01-03",
                  "seriesId": "000000000000005e000000000000000a",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000002000000000000000001",
                  "kind": "episode",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-01",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 1
                },
                {
                  "id": "00000000000002000000000000000002",
                  "kind": "episode",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-02",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 2
                },
                {
                  "id": "00000000000002000000000000000003",
                  "kind": "episode",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-03",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 3
                },
                {
                  "id": "00000000000002000000000000000004",
                  "kind": "episode",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-04",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 4
                },
                {
                  "id": "00000000000002000000000000000005",
                  "kind": "episode",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-05",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 5
                },
                {
                  "id": "00000000000002000000000000000006",
                  "kind": "episode",
                  "runtimeMs": "540000",
                  "createdAtMs": "-1000000000000",
                  "premiereDate": "2011-01-06",
                  "seriesId": "000000000000005e000000000000000b",
                  "season": 1,
                  "episode": 6
                },
                {
                  "id": "00000000000009000000000000000001",
                  "kind": "movie",
                  "runtimeMs": "5160000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000002",
                  "kind": "movie",
                  "runtimeMs": "6660000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000003",
                  "kind": "movie",
                  "runtimeMs": "4860000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000004",
                  "kind": "movie",
                  "runtimeMs": "6240000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000005",
                  "kind": "movie",
                  "runtimeMs": "6420000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000006",
                  "kind": "movie",
                  "runtimeMs": "7080000",
                  "createdAtMs": "-1000000000000"
                },
                {
                  "id": "00000000000009000000000000000007",
                  "kind": "movie",
                  "runtimeMs": "7680000",
                  "createdAtMs": "-1000000000000"
                }
              ],
              "n": "20760",
              "plan": {
                "passes": false,
                "length": "51660000"
              },
              "blocks": [
                {
                  "startMs": "1793685600000",
                  "endMs": "1793691840000",
                  "itemId": "00000000000009000000000000000004"
                },
                {
                  "startMs": "1793691840000",
                  "endMs": "1793691926000",
                  "break": true
                },
                {
                  "startMs": "1793691926000",
                  "endMs": "1793699606000",
                  "itemId": "00000000000009000000000000000007"
                },
                {
                  "startMs": "1793699606000",
                  "endMs": "1793700086000",
                  "itemId": "00000000000001000000000000000002"
                },
                {
                  "startMs": "1793700086000",
                  "endMs": "1793700566000",
                  "itemId": "00000000000001000000000000000003"
                },
                {
                  "startMs": "1793700566000",
                  "endMs": "1793707226000",
                  "itemId": "00000000000009000000000000000002"
                },
                {
                  "startMs": "1793707226000",
                  "endMs": "1793707312000",
                  "break": true
                },
                {
                  "startMs": "1793707312000",
                  "endMs": "1793712472000",
                  "itemId": "00000000000009000000000000000001"
                },
                {
                  "startMs": "1793712472000",
                  "endMs": "1793712952000",
                  "itemId": "00000000000001000000000000000001"
                },
                {
                  "startMs": "1793712952000",
                  "endMs": "1793713038000",
                  "break": true
                },
                {
                  "startMs": "1793713038000",
                  "endMs": "1793719458000",
                  "itemId": "00000000000009000000000000000005"
                },
                {
                  "startMs": "1793719458000",
                  "endMs": "1793726538000",
                  "itemId": "00000000000009000000000000000006"
                },
                {
                  "startMs": "1793726538000",
                  "endMs": "1793726624000",
                  "break": true
                },
                {
                  "startMs": "1793726624000",
                  "endMs": "1793727164000",
                  "itemId": "00000000000002000000000000000006"
                },
                {
                  "startMs": "1793727164000",
                  "endMs": "1793727704000",
                  "itemId": "00000000000002000000000000000001"
                },
                {
                  "startMs": "1793727704000",
                  "endMs": "1793732564000",
                  "itemId": "00000000000009000000000000000003"
                },
                {
                  "startMs": "1793732564000",
                  "endMs": "1793732650000",
                  "break": true
                },
                {
                  "startMs": "1793732650000",
                  "endMs": "1793733190000",
                  "itemId": "00000000000002000000000000000002"
                },
                {
                  "startMs": "1793733190000",
                  "endMs": "1793733730000",
                  "itemId": "00000000000002000000000000000003"
                },
                {
                  "startMs": "1793733730000",
                  "endMs": "1793734270000",
                  "itemId": "00000000000002000000000000000004"
                },
                {
                  "startMs": "1793734270000",
                  "endMs": "1793734810000",
                  "itemId": "00000000000002000000000000000005"
                },
                {
                  "startMs": "1793734810000",
                  "endMs": "1793741050000",
                  "itemId": "00000000000009000000000000000004"
                },
                {
                  "startMs": "1793741050000",
                  "endMs": "1793741136000",
                  "break": true
                },
                {
                  "startMs": "1793741136000",
                  "endMs": "1793748816000",
                  "itemId": "00000000000009000000000000000007"
                },
                {
                  "startMs": "1793748816000",
                  "endMs": "1793749296000",
                  "itemId": "00000000000001000000000000000002"
                },
                {
                  "startMs": "1793749296000",
                  "endMs": "1793749776000",
                  "itemId": "00000000000001000000000000000003"
                },
                {
                  "startMs": "1793749776000",
                  "endMs": "1793750316000",
                  "itemId": "00000000000002000000000000000006"
                },
                {
                  "startMs": "1793750316000",
                  "endMs": "1793750856000",
                  "itemId": "00000000000002000000000000000001"
                },
                {
                  "startMs": "1793750856000",
                  "endMs": "1793751396000",
                  "itemId": "00000000000002000000000000000002"
                },
                {
                  "startMs": "1793751396000",
                  "endMs": "1793751936000",
                  "itemId": "00000000000002000000000000000003"
                },
                {
                  "startMs": "1793751936000",
                  "endMs": "1793752476000",
                  "itemId": "00000000000002000000000000000004"
                },
                {
                  "startMs": "1793752476000",
                  "endMs": "1793753016000",
                  "itemId": "00000000000002000000000000000005"
                },
                {
                  "startMs": "1793753016000",
                  "endMs": "1793753102000",
                  "break": true
                },
                {
                  "startMs": "1793753102000",
                  "endMs": "1793759762000",
                  "itemId": "00000000000009000000000000000002"
                },
                {
                  "startMs": "1793759762000",
                  "endMs": "1793764922000",
                  "itemId": "00000000000009000000000000000001"
                },
                {
                  "startMs": "1793764922000",
                  "endMs": "1793765008000",
                  "break": true
                },
                {
                  "startMs": "1793765008000",
                  "endMs": "1793765488000",
                  "itemId": "00000000000001000000000000000001"
                },
                {
                  "startMs": "1793765488000",
                  "endMs": "1793771908000",
                  "itemId": "00000000000009000000000000000005"
                },
                {
                  "startMs": "1793771908000",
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
                  "t": "1793688720000",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "3120000"
                },
                {
                  "t": "1793691839999",
                  "k": 2,
                  "blockIndex": 0,
                  "nextIndexes": [
                    1,
                    2
                  ],
                  "offsetMs": "6239999"
                },
                {
                  "t": "1793691840000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793691883000",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793691925999",
                  "k": 2,
                  "blockIndex": 1,
                  "nextIndexes": [
                    2,
                    3
                  ]
                },
                {
                  "t": "1793726624000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793726894000",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "270000"
                },
                {
                  "t": "1793727163999",
                  "k": 2,
                  "blockIndex": 13,
                  "nextIndexes": [
                    14,
                    15
                  ],
                  "offsetMs": "539999"
                },
                {
                  "t": "1793733730000",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793734000000",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ],
                  "offsetMs": "270000"
                },
                {
                  "t": "1793734269999",
                  "k": 2,
                  "blockIndex": 19,
                  "nextIndexes": [
                    20,
                    21
                  ],
                  "offsetMs": "539999"
                },
                {
                  "t": "1793749776000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "0"
                },
                {
                  "t": "1793750046000",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "270000"
                },
                {
                  "t": "1793750315999",
                  "k": 2,
                  "blockIndex": 26,
                  "nextIndexes": [
                    27,
                    28
                  ],
                  "offsetMs": "539999"
                },
                {
                  "t": "1793771908000",
                  "k": 2,
                  "blockIndex": 38,
                  "nextIndexes": []
                },
                {
                  "t": "1793771954000",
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
              "name": "aligned, a weight-2 short and 30 minutes left at the end of the day",
              "note": "The grid day of lineup-v6.json's pinned case under the fair walk: every reading of the extra item gives this day (no seed searched pins the question under the fair walk), so the case pins nothing and keeps the day under test. [L = 12060 min, Lr = 12060 min, P = 10, k = 68, p = 6, d = 8, startRun = 127/133]",
              "settings": {
                "seed": "712525",
                "formatVersion": 7,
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
                  "endMs": "1799642820000",
                  "itemId": "00000000000007000000000000000019"
                },
                {
                  "startMs": "1799642820000",
                  "endMs": "1799643600000",
                  "slate": true
                },
                {
                  "startMs": "1799643600000",
                  "endMs": "1799645340000",
                  "itemId": "00000000000008000000000000000002"
                },
                {
                  "startMs": "1799645340000",
                  "endMs": "1799645400000",
                  "slate": true
                },
                {
                  "startMs": "1799645400000",
                  "endMs": "1799646900000",
                  "itemId": "00000000000008000000000000000003"
                },
                {
                  "startMs": "1799646900000",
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
                  "t": "1799646900000",
                  "k": 2,
                  "blockIndex": 33,
                  "nextIndexes": []
                },
                {
                  "t": "1799647050000",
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
