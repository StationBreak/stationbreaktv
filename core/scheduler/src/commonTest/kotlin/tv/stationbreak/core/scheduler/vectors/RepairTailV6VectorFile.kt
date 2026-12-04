// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler.vectors

/**
 * The Kotlin copy of `docs/rules-format/vectors/repair-tail-v6.json`. `VectorFilesInSyncTest` (jvmTest) fails if it
 * differs from the published file. A test in commonTest cannot read files, because linuxX64Test cannot.
 */
@Suppress("LargeClass") // Data only: one vector file.
internal object RepairTailV6VectorFile {
    val text: String =
        """
        {
          "description": "Version 6 tails: the rest of a day from fromMs, as a repair lays it out (layoutTail; docs/rules-format.md, Curated passes, version 6, Tails). pool is the day pool (the trim window already applied); settings.keeps count the capped series at their cap in the period only. aired is the set of item IDs the leave-out rule reads and pastAirings what aired before fromMs, each with its real end. sameAsDay: nothing aired and fromMs is the day start, so the tail is the day. blocks cover [fromMs, end of day).",
          "source": "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md; the author had read the PR 2 scheduler first, so the independence is partial.",
          "cases": [
            {
              "name": "from the day start, off the grid",
              "note": "Nothing aired: the tail is the day. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 77/79]",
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
              "pool": [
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
              "fromMs": "1796364000000",
              "aired": [],
              "pastAirings": [],
              "sameAsDay": true,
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
              ]
            },
            {
              "name": "from the day start, aligned",
              "note": "Nothing aired, on a grid. [L = 5700 min, Lr = 5700 min, P = 4, k = 31, p = 7, d = 3, startRun = 57/79]",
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
              "pool": [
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
              "fromMs": "1796364000000",
              "aired": [],
              "pastAirings": [],
              "sameAsDay": true,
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
              ]
            },
            {
              "name": "mid-day, +6 h, off the grid",
              "note": "What aired before +6 h is left out of the cycle by count, and breaks are planned over the rest. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 77/79]",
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
              "pool": [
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
              "fromMs": "1796385600000",
              "aired": [
                "00000000000000a10000000000000009",
                "00000000000000a1000000000000000a",
                "00000000000000b10000000000000002",
                "00000000000000b10000000000000003",
                "00000000000000b10000000000000004",
                "00000000000000f20000000000000002"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000b10000000000000002",
                  "endMs": "1796366640000"
                },
                {
                  "itemId": "00000000000000b10000000000000003",
                  "endMs": "1796369280000"
                },
                {
                  "itemId": "00000000000000f20000000000000002",
                  "endMs": "1796374860000"
                },
                {
                  "itemId": "00000000000000a10000000000000009",
                  "endMs": "1796376180000"
                },
                {
                  "itemId": "00000000000000a1000000000000000a",
                  "endMs": "1796377500000"
                },
                {
                  "itemId": "00000000000000b10000000000000004",
                  "endMs": "1796380140000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1796385600000",
                  "endMs": "1796391540000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1796391540000",
                  "endMs": "1796392860000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796392860000",
                  "endMs": "1796394180000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796394180000",
                  "endMs": "1796396820000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796396820000",
                  "endMs": "1796402100000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796402100000",
                  "endMs": "1796402520000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796402520000",
                  "endMs": "1796403060000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1796403060000",
                  "endMs": "1796410740000",
                  "itemId": "00000000000000f20000000000000007"
                },
                {
                  "startMs": "1796410740000",
                  "endMs": "1796413380000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796413380000",
                  "endMs": "1796419140000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1796419140000",
                  "endMs": "1796419560000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796419560000",
                  "endMs": "1796420940000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796420940000",
                  "endMs": "1796422320000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796422320000",
                  "endMs": "1796427720000",
                  "itemId": "00000000000000f2000000000000000c"
                },
                {
                  "startMs": "1796427720000",
                  "endMs": "1796432760000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1796432760000",
                  "endMs": "1796434080000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796434080000",
                  "endMs": "1796435400000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796435400000",
                  "endMs": "1796440980000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1796440980000",
                  "endMs": "1796443620000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796443620000",
                  "endMs": "1796444300000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796444300000",
                  "endMs": "1796449580000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796449580000",
                  "endMs": "1796450400000",
                  "itemId": "00000000000000f30000000000000003"
                }
              ]
            },
            {
              "name": "mid-day, +12 h, off the grid",
              "note": "As above from +12 h. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 77/79]",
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
              "pool": [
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
              "fromMs": "1796407200000",
              "aired": [
                "00000000000000a10000000000000009",
                "00000000000000a1000000000000000a",
                "00000000000000a1000000000000000b",
                "00000000000000a1000000000000000c",
                "00000000000000b10000000000000002",
                "00000000000000b10000000000000003",
                "00000000000000b10000000000000004",
                "00000000000000b10000000000000005",
                "00000000000000f20000000000000001",
                "00000000000000f20000000000000002",
                "00000000000000f20000000000000007",
                "00000000000000f20000000000000009",
                "00000000000000f30000000000000001",
                "00000000000000f30000000000000006"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000b10000000000000002",
                  "endMs": "1796366640000"
                },
                {
                  "itemId": "00000000000000b10000000000000003",
                  "endMs": "1796369280000"
                },
                {
                  "itemId": "00000000000000f20000000000000002",
                  "endMs": "1796374860000"
                },
                {
                  "itemId": "00000000000000a10000000000000009",
                  "endMs": "1796376180000"
                },
                {
                  "itemId": "00000000000000a1000000000000000a",
                  "endMs": "1796377500000"
                },
                {
                  "itemId": "00000000000000b10000000000000004",
                  "endMs": "1796380140000"
                },
                {
                  "itemId": "00000000000000f20000000000000009",
                  "endMs": "1796386080000"
                },
                {
                  "itemId": "00000000000000a1000000000000000b",
                  "endMs": "1796387400000"
                },
                {
                  "itemId": "00000000000000a1000000000000000c",
                  "endMs": "1796388720000"
                },
                {
                  "itemId": "00000000000000b10000000000000005",
                  "endMs": "1796391360000"
                },
                {
                  "itemId": "00000000000000f20000000000000001",
                  "endMs": "1796396640000"
                },
                {
                  "itemId": "00000000000000f30000000000000001",
                  "endMs": "1796397060000"
                },
                {
                  "itemId": "00000000000000f20000000000000007",
                  "endMs": "1796404740000"
                },
                {
                  "itemId": "00000000000000f30000000000000006",
                  "endMs": "1796405140000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1796407200000",
                  "endMs": "1796409840000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796409840000",
                  "endMs": "1796415600000",
                  "itemId": "00000000000000f20000000000000005"
                },
                {
                  "startMs": "1796415600000",
                  "endMs": "1796416020000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796416020000",
                  "endMs": "1796417400000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796417400000",
                  "endMs": "1796418780000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796418780000",
                  "endMs": "1796423820000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1796423820000",
                  "endMs": "1796425140000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796425140000",
                  "endMs": "1796426460000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796426460000",
                  "endMs": "1796432040000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1796432040000",
                  "endMs": "1796434680000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796434680000",
                  "endMs": "1796435100000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796435100000",
                  "endMs": "1796435780000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796435780000",
                  "endMs": "1796441060000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796441060000",
                  "endMs": "1796448320000",
                  "itemId": "00000000000000f20000000000000006"
                },
                {
                  "startMs": "1796448320000",
                  "endMs": "1796448860000",
                  "itemId": "00000000000000f30000000000000004"
                },
                {
                  "startMs": "1796448860000",
                  "endMs": "1796449540000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796449540000",
                  "endMs": "1796450400000",
                  "itemId": "00000000000000f30000000000000005"
                }
              ]
            },
            {
              "name": "mid-day, +6 h, aligned",
              "note": "From +6 h on a grid: the planned end with the best fit. [L = 5700 min, Lr = 5700 min, P = 4, k = 31, p = 7, d = 3, startRun = 57/79]",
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
              "pool": [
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
              "fromMs": "1796385600000",
              "aired": [
                "00000000000000a1000000000000000b",
                "00000000000000a1000000000000000c",
                "00000000000000a1000000000000000d",
                "00000000000000a1000000000000000e",
                "00000000000000b10000000000000007",
                "00000000000000b10000000000000008",
                "00000000000000f10000000000000003"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000a1000000000000000b",
                  "endMs": "1796365320000"
                },
                {
                  "itemId": "00000000000000a1000000000000000c",
                  "endMs": "1796366640000"
                },
                {
                  "itemId": "00000000000000f10000000000000003",
                  "endMs": "1796373420000"
                },
                {
                  "itemId": "00000000000000b10000000000000007",
                  "endMs": "1796377440000"
                },
                {
                  "itemId": "00000000000000a1000000000000000d",
                  "endMs": "1796379720000"
                },
                {
                  "itemId": "00000000000000a1000000000000000e",
                  "endMs": "1796381040000"
                },
                {
                  "itemId": "00000000000000b10000000000000008",
                  "endMs": "1796384640000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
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
                  "endMs": "1796448180000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1796448180000",
                  "endMs": "1796448600000",
                  "slate": true
                },
                {
                  "startMs": "1796448600000",
                  "endMs": "1796449920000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796449920000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ]
            },
            {
              "name": "mid-day, +12 h, aligned",
              "note": "From +12 h on a grid. [L = 5700 min, Lr = 5700 min, P = 4, k = 31, p = 7, d = 3, startRun = 57/79]",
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
              "pool": [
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
              "fromMs": "1796407200000",
              "aired": [
                "00000000000000a10000000000000001",
                "00000000000000a10000000000000002",
                "00000000000000a10000000000000003",
                "00000000000000a10000000000000004",
                "00000000000000a1000000000000000b",
                "00000000000000a1000000000000000c",
                "00000000000000a1000000000000000d",
                "00000000000000a1000000000000000e",
                "00000000000000b10000000000000001",
                "00000000000000b10000000000000002",
                "00000000000000b10000000000000007",
                "00000000000000b10000000000000008",
                "00000000000000b10000000000000009",
                "00000000000000b1000000000000000a",
                "00000000000000f10000000000000003"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000a1000000000000000b",
                  "endMs": "1796365320000"
                },
                {
                  "itemId": "00000000000000a1000000000000000c",
                  "endMs": "1796366640000"
                },
                {
                  "itemId": "00000000000000f10000000000000003",
                  "endMs": "1796373420000"
                },
                {
                  "itemId": "00000000000000b10000000000000007",
                  "endMs": "1796377440000"
                },
                {
                  "itemId": "00000000000000a1000000000000000d",
                  "endMs": "1796379720000"
                },
                {
                  "itemId": "00000000000000a1000000000000000e",
                  "endMs": "1796381040000"
                },
                {
                  "itemId": "00000000000000b10000000000000008",
                  "endMs": "1796384640000"
                },
                {
                  "itemId": "00000000000000a10000000000000001",
                  "endMs": "1796386920000"
                },
                {
                  "itemId": "00000000000000a10000000000000002",
                  "endMs": "1796388240000"
                },
                {
                  "itemId": "00000000000000b10000000000000009",
                  "endMs": "1796391840000"
                },
                {
                  "itemId": "00000000000000a10000000000000003",
                  "endMs": "1796394120000"
                },
                {
                  "itemId": "00000000000000a10000000000000004",
                  "endMs": "1796395440000"
                },
                {
                  "itemId": "00000000000000b1000000000000000a",
                  "endMs": "1796399040000"
                },
                {
                  "itemId": "00000000000000b10000000000000001",
                  "endMs": "1796402640000"
                },
                {
                  "itemId": "00000000000000b10000000000000002",
                  "endMs": "1796406240000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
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
                  "endMs": "1796448180000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1796448180000",
                  "endMs": "1796448600000",
                  "slate": true
                },
                {
                  "startMs": "1796448600000",
                  "endMs": "1796449980000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1796449980000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ]
            },
            {
              "name": "head replay day, +9 h",
              "note": "The last day of a period, whose cycle wraps inside the day. [L = 4407 min, Lr = 4407 min, P = 4, k = 5, p = 1, d = 1, startRun = 23/79]",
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
              "pool": [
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
              "n": "20765",
              "fromMs": "1794150000000",
              "aired": [
                "00000000000000a1000000000000000b",
                "00000000000000a1000000000000000c",
                "00000000000000b10000000000000005",
                "00000000000000b10000000000000006",
                "00000000000000c10000000000000003",
                "00000000000000c10000000000000004",
                "00000000000000f10000000000000001",
                "00000000000000f20000000000000001",
                "00000000000000f20000000000000002",
                "00000000000000f30000000000000006"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000f20000000000000002",
                  "endMs": "1794123180000"
                },
                {
                  "itemId": "00000000000000b10000000000000005",
                  "endMs": "1794125820000"
                },
                {
                  "itemId": "00000000000000c10000000000000003",
                  "endMs": "1794127200000"
                },
                {
                  "itemId": "00000000000000c10000000000000004",
                  "endMs": "1794128580000"
                },
                {
                  "itemId": "00000000000000f30000000000000006",
                  "endMs": "1794128980000"
                },
                {
                  "itemId": "00000000000000f10000000000000001",
                  "endMs": "1794135100000"
                },
                {
                  "itemId": "00000000000000b10000000000000006",
                  "endMs": "1794137740000"
                },
                {
                  "itemId": "00000000000000f20000000000000001",
                  "endMs": "1794143020000"
                },
                {
                  "itemId": "00000000000000a1000000000000000b",
                  "endMs": "1794144340000"
                },
                {
                  "itemId": "00000000000000a1000000000000000c",
                  "endMs": "1794145660000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1794150000000",
                  "endMs": "1794156240000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1794156240000",
                  "endMs": "1794157100000",
                  "itemId": "00000000000000f30000000000000005"
                },
                {
                  "startMs": "1794157100000",
                  "endMs": "1794163760000",
                  "itemId": "00000000000000f20000000000000004"
                },
                {
                  "startMs": "1794163760000",
                  "endMs": "1794170180000",
                  "itemId": "00000000000000f20000000000000003"
                },
                {
                  "startMs": "1794170180000",
                  "endMs": "1794171000000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1794171000000",
                  "endMs": "1794173640000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1794173640000",
                  "endMs": "1794174960000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1794174960000",
                  "endMs": "1794176280000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1794176280000",
                  "endMs": "1794177660000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1794177660000",
                  "endMs": "1794179040000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1794179040000",
                  "endMs": "1794180900000",
                  "itemId": "00000000000000d10000000000000005"
                },
                {
                  "startMs": "1794180900000",
                  "endMs": "1794182760000",
                  "itemId": "00000000000000d10000000000000006"
                },
                {
                  "startMs": "1794182760000",
                  "endMs": "1794185400000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1794185400000",
                  "endMs": "1794185820000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794185820000",
                  "endMs": "1794186240000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794186240000",
                  "endMs": "1794187560000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1794187560000",
                  "endMs": "1794188880000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1794188880000",
                  "endMs": "1794190260000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1794190260000",
                  "endMs": "1794191640000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1794191640000",
                  "endMs": "1794198720000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1794198720000",
                  "endMs": "1794201360000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1794201360000",
                  "endMs": "1794202680000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1794202680000",
                  "endMs": "1794204000000",
                  "itemId": "00000000000000a10000000000000004"
                }
              ]
            }
          ]
        }
        """.trimIndent() + "\n"
}
