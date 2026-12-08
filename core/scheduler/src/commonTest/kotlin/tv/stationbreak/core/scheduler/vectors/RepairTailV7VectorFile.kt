// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler.vectors

/**
 * The Kotlin copy of `docs/rules-format/vectors/repair-tail-v7.json`. `VectorFilesInSyncTest` (jvmTest) fails if it
 * differs from the published file. A test in commonTest cannot read files, because linuxX64Test cannot.
 */
@Suppress("LargeClass") // Data only: one vector file.
internal object RepairTailV7VectorFile {
    val text: String =
        """
        {
          "description": "Version 7 tails: the cases of repair-tail-v6.json (read its description) laid out as a file that says 7, so the pass behind the tail is walked by the fair walk (docs/rules-format.md, The fair walk, version 7).",
          "source": "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md with exact fractions; the author had read the Kotlin walk first, so the independence is partial.",
          "cases": [
            {
              "name": "from the day start, off the grid",
              "note": "Nothing aired: the tail is the day. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 76/79]",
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
              ]
            },
            {
              "name": "from the day start, aligned",
              "note": "Nothing aired, on a grid. [L = 5700 min, Lr = 5700 min, P = 4, k = 31, p = 7, d = 3, startRun = 57/79]",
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
              ]
            },
            {
              "name": "mid-day, +6 h, off the grid",
              "note": "What aired before +6 h is left out of the cycle by count, and breaks are planned over the rest. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 76/79]",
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
                "00000000000000b10000000000000003",
                "00000000000000b10000000000000004",
                "00000000000000f20000000000000001",
                "00000000000000f20000000000000002",
                "00000000000000f30000000000000005"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000f20000000000000001",
                  "endMs": "1796369280000"
                },
                {
                  "itemId": "00000000000000f30000000000000005",
                  "endMs": "1796370140000"
                },
                {
                  "itemId": "00000000000000b10000000000000003",
                  "endMs": "1796372780000"
                },
                {
                  "itemId": "00000000000000a10000000000000009",
                  "endMs": "1796374100000"
                },
                {
                  "itemId": "00000000000000a1000000000000000a",
                  "endMs": "1796375420000"
                },
                {
                  "itemId": "00000000000000b10000000000000004",
                  "endMs": "1796378060000"
                },
                {
                  "itemId": "00000000000000f20000000000000002",
                  "endMs": "1796384300000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1796385600000",
                  "endMs": "1796388240000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1796388240000",
                  "endMs": "1796389560000",
                  "itemId": "00000000000000a1000000000000000b"
                },
                {
                  "startMs": "1796389560000",
                  "endMs": "1796390880000",
                  "itemId": "00000000000000a1000000000000000c"
                },
                {
                  "startMs": "1796390880000",
                  "endMs": "1796392260000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1796392260000",
                  "endMs": "1796393640000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1796393640000",
                  "endMs": "1796396280000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796396280000",
                  "endMs": "1796396544000",
                  "break": true
                },
                {
                  "startMs": "1796396544000",
                  "endMs": "1796402484000",
                  "itemId": "00000000000000f20000000000000009"
                },
                {
                  "startMs": "1796402484000",
                  "endMs": "1796405124000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796405124000",
                  "endMs": "1796406444000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796406444000",
                  "endMs": "1796407764000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796407764000",
                  "endMs": "1796409624000",
                  "itemId": "00000000000000d10000000000000001"
                },
                {
                  "startMs": "1796409624000",
                  "endMs": "1796411484000",
                  "itemId": "00000000000000d10000000000000002"
                },
                {
                  "startMs": "1796411484000",
                  "endMs": "1796411748000",
                  "break": true
                },
                {
                  "startMs": "1796411748000",
                  "endMs": "1796414388000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796414388000",
                  "endMs": "1796421468000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1796421468000",
                  "endMs": "1796421868000",
                  "itemId": "00000000000000f30000000000000006"
                },
                {
                  "startMs": "1796421868000",
                  "endMs": "1796422132000",
                  "break": true
                },
                {
                  "startMs": "1796422132000",
                  "endMs": "1796424772000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796424772000",
                  "endMs": "1796426092000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796426092000",
                  "endMs": "1796427412000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796427412000",
                  "endMs": "1796428792000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796428792000",
                  "endMs": "1796430172000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796430172000",
                  "endMs": "1796432812000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796432812000",
                  "endMs": "1796433492000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796433492000",
                  "endMs": "1796433756000",
                  "break": true
                },
                {
                  "startMs": "1796433756000",
                  "endMs": "1796439036000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796439036000",
                  "endMs": "1796441676000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796441676000",
                  "endMs": "1796442996000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796442996000",
                  "endMs": "1796444316000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796444316000",
                  "endMs": "1796444736000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796444736000",
                  "endMs": "1796447376000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796447376000",
                  "endMs": "1796448756000",
                  "itemId": "00000000000000c10000000000000003"
                },
                {
                  "startMs": "1796448756000",
                  "endMs": "1796450136000",
                  "itemId": "00000000000000c10000000000000004"
                },
                {
                  "startMs": "1796450136000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ]
            },
            {
              "name": "mid-day, +12 h, off the grid",
              "note": "As above from +12 h. [L = 4407 min, Lr = 4407 min, P = 4, k = 31, p = 7, d = 3, startRun = 76/79]",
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
                "00000000000000a1000000000000000d",
                "00000000000000b10000000000000003",
                "00000000000000b10000000000000004",
                "00000000000000b10000000000000005",
                "00000000000000b10000000000000006",
                "00000000000000b10000000000000007",
                "00000000000000c10000000000000005",
                "00000000000000c10000000000000006",
                "00000000000000f20000000000000001",
                "00000000000000f20000000000000002",
                "00000000000000f20000000000000009",
                "00000000000000f30000000000000005",
                "00000000000000f30000000000000006"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000f20000000000000001",
                  "endMs": "1796369280000"
                },
                {
                  "itemId": "00000000000000f30000000000000005",
                  "endMs": "1796370140000"
                },
                {
                  "itemId": "00000000000000b10000000000000003",
                  "endMs": "1796372780000"
                },
                {
                  "itemId": "00000000000000a10000000000000009",
                  "endMs": "1796374100000"
                },
                {
                  "itemId": "00000000000000a1000000000000000a",
                  "endMs": "1796375420000"
                },
                {
                  "itemId": "00000000000000b10000000000000004",
                  "endMs": "1796378060000"
                },
                {
                  "itemId": "00000000000000f20000000000000002",
                  "endMs": "1796384300000"
                },
                {
                  "itemId": "00000000000000b10000000000000005",
                  "endMs": "1796386940000"
                },
                {
                  "itemId": "00000000000000a1000000000000000b",
                  "endMs": "1796388260000"
                },
                {
                  "itemId": "00000000000000a1000000000000000c",
                  "endMs": "1796389580000"
                },
                {
                  "itemId": "00000000000000c10000000000000005",
                  "endMs": "1796390960000"
                },
                {
                  "itemId": "00000000000000c10000000000000006",
                  "endMs": "1796392340000"
                },
                {
                  "itemId": "00000000000000b10000000000000006",
                  "endMs": "1796395640000"
                },
                {
                  "itemId": "00000000000000f20000000000000009",
                  "endMs": "1796401580000"
                },
                {
                  "itemId": "00000000000000b10000000000000007",
                  "endMs": "1796404220000"
                },
                {
                  "itemId": "00000000000000f30000000000000006",
                  "endMs": "1796404620000"
                },
                {
                  "itemId": "00000000000000a1000000000000000d",
                  "endMs": "1796406600000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1796407200000",
                  "endMs": "1796408520000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796408520000",
                  "endMs": "1796409840000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796409840000",
                  "endMs": "1796411700000",
                  "itemId": "00000000000000d10000000000000001"
                },
                {
                  "startMs": "1796411700000",
                  "endMs": "1796413560000",
                  "itemId": "00000000000000d10000000000000002"
                },
                {
                  "startMs": "1796413560000",
                  "endMs": "1796416200000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796416200000",
                  "endMs": "1796423280000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1796423280000",
                  "endMs": "1796424100000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1796424100000",
                  "endMs": "1796424540000",
                  "break": true
                },
                {
                  "startMs": "1796424540000",
                  "endMs": "1796427180000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796427180000",
                  "endMs": "1796428500000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796428500000",
                  "endMs": "1796429820000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796429820000",
                  "endMs": "1796431200000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796431200000",
                  "endMs": "1796432580000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796432580000",
                  "endMs": "1796435220000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796435220000",
                  "endMs": "1796435660000",
                  "break": true
                },
                {
                  "startMs": "1796435660000",
                  "endMs": "1796440940000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796440940000",
                  "endMs": "1796443580000",
                  "itemId": "00000000000000b10000000000000001"
                },
                {
                  "startMs": "1796443580000",
                  "endMs": "1796444900000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796444900000",
                  "endMs": "1796446220000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796446220000",
                  "endMs": "1796446640000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1796446640000",
                  "endMs": "1796449280000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796449280000",
                  "endMs": "1796449960000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1796449960000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ]
            },
            {
              "name": "mid-day, +6 h, aligned",
              "note": "From +6 h on a grid: the planned end with the best fit. [L = 5700 min, Lr = 5700 min, P = 4, k = 31, p = 7, d = 3, startRun = 57/79]",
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
                "00000000000000b10000000000000004",
                "00000000000000b10000000000000005",
                "00000000000000d10000000000000003",
                "00000000000000d10000000000000004",
                "00000000000000f30000000000000002",
                "00000000000000f30000000000000006"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000b10000000000000004",
                  "endMs": "1796366640000"
                },
                {
                  "itemId": "00000000000000f30000000000000002",
                  "endMs": "1796368280000"
                },
                {
                  "itemId": "00000000000000a1000000000000000b",
                  "endMs": "1796370720000"
                },
                {
                  "itemId": "00000000000000a1000000000000000c",
                  "endMs": "1796372040000"
                },
                {
                  "itemId": "00000000000000b10000000000000005",
                  "endMs": "1796375640000"
                },
                {
                  "itemId": "00000000000000f30000000000000006",
                  "endMs": "1796377000000"
                },
                {
                  "itemId": "00000000000000d10000000000000003",
                  "endMs": "1796380260000"
                },
                {
                  "itemId": "00000000000000d10000000000000004",
                  "endMs": "1796382120000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1796385600000",
                  "endMs": "1796388240000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1796388240000",
                  "endMs": "1796389200000",
                  "slate": true
                },
                {
                  "startMs": "1796389200000",
                  "endMs": "1796390520000",
                  "itemId": "00000000000000a1000000000000000d"
                },
                {
                  "startMs": "1796390520000",
                  "endMs": "1796391840000",
                  "itemId": "00000000000000a1000000000000000e"
                },
                {
                  "startMs": "1796391840000",
                  "endMs": "1796392800000",
                  "slate": true
                },
                {
                  "startMs": "1796392800000",
                  "endMs": "1796395440000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1796395440000",
                  "endMs": "1796396400000",
                  "slate": true
                },
                {
                  "startMs": "1796396400000",
                  "endMs": "1796401680000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1796401680000",
                  "endMs": "1796401800000",
                  "slate": true
                },
                {
                  "startMs": "1796401800000",
                  "endMs": "1796404440000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1796404440000",
                  "endMs": "1796405400000",
                  "slate": true
                },
                {
                  "startMs": "1796405400000",
                  "endMs": "1796406220000",
                  "itemId": "00000000000000f30000000000000003"
                },
                {
                  "startMs": "1796406220000",
                  "endMs": "1796407200000",
                  "slate": true
                },
                {
                  "startMs": "1796407200000",
                  "endMs": "1796413440000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1796413440000",
                  "endMs": "1796414400000",
                  "slate": true
                },
                {
                  "startMs": "1796414400000",
                  "endMs": "1796417040000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796417040000",
                  "endMs": "1796418000000",
                  "slate": true
                },
                {
                  "startMs": "1796418000000",
                  "endMs": "1796419380000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796419380000",
                  "endMs": "1796420760000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796420760000",
                  "endMs": "1796421600000",
                  "slate": true
                },
                {
                  "startMs": "1796421600000",
                  "endMs": "1796422920000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796422920000",
                  "endMs": "1796424240000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796424240000",
                  "endMs": "1796425200000",
                  "slate": true
                },
                {
                  "startMs": "1796425200000",
                  "endMs": "1796427840000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796427840000",
                  "endMs": "1796428800000",
                  "slate": true
                },
                {
                  "startMs": "1796428800000",
                  "endMs": "1796434620000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1796434620000",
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
                  "endMs": "1796440920000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796440920000",
                  "endMs": "1796442240000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796442240000",
                  "endMs": "1796443200000",
                  "slate": true
                },
                {
                  "startMs": "1796443200000",
                  "endMs": "1796445840000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796445840000",
                  "endMs": "1796446800000",
                  "slate": true
                },
                {
                  "startMs": "1796446800000",
                  "endMs": "1796449440000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796449440000",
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
                "00000000000000a1000000000000000b",
                "00000000000000a1000000000000000c",
                "00000000000000a1000000000000000d",
                "00000000000000a1000000000000000e",
                "00000000000000b10000000000000004",
                "00000000000000b10000000000000005",
                "00000000000000b10000000000000006",
                "00000000000000b10000000000000007",
                "00000000000000b10000000000000008",
                "00000000000000d10000000000000003",
                "00000000000000d10000000000000004",
                "00000000000000f20000000000000001",
                "00000000000000f30000000000000002",
                "00000000000000f30000000000000003",
                "00000000000000f30000000000000006"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000b10000000000000004",
                  "endMs": "1796366640000"
                },
                {
                  "itemId": "00000000000000f30000000000000002",
                  "endMs": "1796368280000"
                },
                {
                  "itemId": "00000000000000a1000000000000000b",
                  "endMs": "1796370720000"
                },
                {
                  "itemId": "00000000000000a1000000000000000c",
                  "endMs": "1796372040000"
                },
                {
                  "itemId": "00000000000000b10000000000000005",
                  "endMs": "1796375640000"
                },
                {
                  "itemId": "00000000000000f30000000000000006",
                  "endMs": "1796377000000"
                },
                {
                  "itemId": "00000000000000d10000000000000003",
                  "endMs": "1796380260000"
                },
                {
                  "itemId": "00000000000000d10000000000000004",
                  "endMs": "1796382120000"
                },
                {
                  "itemId": "00000000000000b10000000000000006",
                  "endMs": "1796386440000"
                },
                {
                  "itemId": "00000000000000a1000000000000000d",
                  "endMs": "1796388720000"
                },
                {
                  "itemId": "00000000000000a1000000000000000e",
                  "endMs": "1796390040000"
                },
                {
                  "itemId": "00000000000000b10000000000000007",
                  "endMs": "1796393640000"
                },
                {
                  "itemId": "00000000000000f20000000000000001",
                  "endMs": "1796399880000"
                },
                {
                  "itemId": "00000000000000b10000000000000008",
                  "endMs": "1796402640000"
                },
                {
                  "itemId": "00000000000000f30000000000000003",
                  "endMs": "1796404420000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1796407200000",
                  "endMs": "1796413440000",
                  "itemId": "00000000000000f2000000000000000b"
                },
                {
                  "startMs": "1796413440000",
                  "endMs": "1796414400000",
                  "slate": true
                },
                {
                  "startMs": "1796414400000",
                  "endMs": "1796417040000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1796417040000",
                  "endMs": "1796418000000",
                  "slate": true
                },
                {
                  "startMs": "1796418000000",
                  "endMs": "1796419380000",
                  "itemId": "00000000000000c10000000000000007"
                },
                {
                  "startMs": "1796419380000",
                  "endMs": "1796420760000",
                  "itemId": "00000000000000c10000000000000008"
                },
                {
                  "startMs": "1796420760000",
                  "endMs": "1796421600000",
                  "slate": true
                },
                {
                  "startMs": "1796421600000",
                  "endMs": "1796422920000",
                  "itemId": "00000000000000a10000000000000001"
                },
                {
                  "startMs": "1796422920000",
                  "endMs": "1796424240000",
                  "itemId": "00000000000000a10000000000000002"
                },
                {
                  "startMs": "1796424240000",
                  "endMs": "1796425200000",
                  "slate": true
                },
                {
                  "startMs": "1796425200000",
                  "endMs": "1796427840000",
                  "itemId": "00000000000000b1000000000000000a"
                },
                {
                  "startMs": "1796427840000",
                  "endMs": "1796428800000",
                  "slate": true
                },
                {
                  "startMs": "1796428800000",
                  "endMs": "1796434620000",
                  "itemId": "00000000000000f10000000000000003"
                },
                {
                  "startMs": "1796434620000",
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
                  "endMs": "1796440920000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1796440920000",
                  "endMs": "1796442240000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1796442240000",
                  "endMs": "1796443200000",
                  "slate": true
                },
                {
                  "startMs": "1796443200000",
                  "endMs": "1796445840000",
                  "itemId": "00000000000000b10000000000000002"
                },
                {
                  "startMs": "1796445840000",
                  "endMs": "1796446800000",
                  "slate": true
                },
                {
                  "startMs": "1796446800000",
                  "endMs": "1796449440000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1796449440000",
                  "endMs": "1796450400000",
                  "break": true
                }
              ]
            },
            {
              "name": "head replay day, +9 h",
              "note": "The last day of a period, whose cycle wraps inside the day. [L = 4407 min, Lr = 4407 min, P = 4, k = 5, p = 1, d = 1, startRun = 21/79]",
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
                "00000000000000a10000000000000001",
                "00000000000000a10000000000000002",
                "00000000000000a1000000000000000d",
                "00000000000000a1000000000000000e",
                "00000000000000b10000000000000001",
                "00000000000000b10000000000000002",
                "00000000000000b10000000000000009",
                "00000000000000b1000000000000000a",
                "00000000000000c10000000000000003",
                "00000000000000c10000000000000004",
                "00000000000000d10000000000000005",
                "00000000000000d10000000000000006",
                "00000000000000f20000000000000007",
                "00000000000000f30000000000000003",
                "00000000000000f30000000000000004"
              ],
              "pastAirings": [
                {
                  "itemId": "00000000000000c10000000000000003",
                  "endMs": "1794118980000"
                },
                {
                  "itemId": "00000000000000c10000000000000004",
                  "endMs": "1794120360000"
                },
                {
                  "itemId": "00000000000000b10000000000000009",
                  "endMs": "1794123000000"
                },
                {
                  "itemId": "00000000000000a1000000000000000d",
                  "endMs": "1794124320000"
                },
                {
                  "itemId": "00000000000000a1000000000000000e",
                  "endMs": "1794125640000"
                },
                {
                  "itemId": "00000000000000f20000000000000007",
                  "endMs": "1794133320000"
                },
                {
                  "itemId": "00000000000000b1000000000000000a",
                  "endMs": "1794135960000"
                },
                {
                  "itemId": "00000000000000a10000000000000001",
                  "endMs": "1794137280000"
                },
                {
                  "itemId": "00000000000000a10000000000000002",
                  "endMs": "1794138600000"
                },
                {
                  "itemId": "00000000000000f30000000000000003",
                  "endMs": "1794139420000"
                },
                {
                  "itemId": "00000000000000b10000000000000001",
                  "endMs": "1794142060000"
                },
                {
                  "itemId": "00000000000000f30000000000000004",
                  "endMs": "1794142600000"
                },
                {
                  "itemId": "00000000000000d10000000000000005",
                  "endMs": "1794144460000"
                },
                {
                  "itemId": "00000000000000d10000000000000006",
                  "endMs": "1794146320000"
                },
                {
                  "itemId": "00000000000000b10000000000000002",
                  "endMs": "1794148960000"
                }
              ],
              "sameAsDay": false,
              "blocks": [
                {
                  "startMs": "1794150000000",
                  "endMs": "1794151320000",
                  "itemId": "00000000000000a10000000000000003"
                },
                {
                  "startMs": "1794151320000",
                  "endMs": "1794152640000",
                  "itemId": "00000000000000a10000000000000004"
                },
                {
                  "startMs": "1794152640000",
                  "endMs": "1794154020000",
                  "itemId": "00000000000000c10000000000000005"
                },
                {
                  "startMs": "1794154020000",
                  "endMs": "1794155400000",
                  "itemId": "00000000000000c10000000000000006"
                },
                {
                  "startMs": "1794155400000",
                  "endMs": "1794158040000",
                  "itemId": "00000000000000b10000000000000003"
                },
                {
                  "startMs": "1794158040000",
                  "endMs": "1794165120000",
                  "itemId": "00000000000000f10000000000000002"
                },
                {
                  "startMs": "1794165120000",
                  "endMs": "1794167760000",
                  "itemId": "00000000000000b10000000000000004"
                },
                {
                  "startMs": "1794167760000",
                  "endMs": "1794168180000",
                  "itemId": "00000000000000f30000000000000001"
                },
                {
                  "startMs": "1794168180000",
                  "endMs": "1794169500000",
                  "itemId": "00000000000000a10000000000000005"
                },
                {
                  "startMs": "1794169500000",
                  "endMs": "1794170820000",
                  "itemId": "00000000000000a10000000000000006"
                },
                {
                  "startMs": "1794170820000",
                  "endMs": "1794173460000",
                  "itemId": "00000000000000b10000000000000005"
                },
                {
                  "startMs": "1794173460000",
                  "endMs": "1794178500000",
                  "itemId": "00000000000000f20000000000000008"
                },
                {
                  "startMs": "1794178500000",
                  "endMs": "1794181140000",
                  "itemId": "00000000000000b10000000000000006"
                },
                {
                  "startMs": "1794181140000",
                  "endMs": "1794186420000",
                  "itemId": "00000000000000f20000000000000001"
                },
                {
                  "startMs": "1794186420000",
                  "endMs": "1794189060000",
                  "itemId": "00000000000000b10000000000000007"
                },
                {
                  "startMs": "1794189060000",
                  "endMs": "1794189740000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794189740000",
                  "endMs": "1794191060000",
                  "itemId": "00000000000000a10000000000000007"
                },
                {
                  "startMs": "1794191060000",
                  "endMs": "1794192380000",
                  "itemId": "00000000000000a10000000000000008"
                },
                {
                  "startMs": "1794192380000",
                  "endMs": "1794195020000",
                  "itemId": "00000000000000b10000000000000008"
                },
                {
                  "startMs": "1794195020000",
                  "endMs": "1794200600000",
                  "itemId": "00000000000000f20000000000000002"
                },
                {
                  "startMs": "1794200600000",
                  "endMs": "1794203240000",
                  "itemId": "00000000000000b10000000000000009"
                },
                {
                  "startMs": "1794203240000",
                  "endMs": "1794203920000",
                  "itemId": "00000000000000f30000000000000002"
                },
                {
                  "startMs": "1794203920000",
                  "endMs": "1794204000000",
                  "break": true
                }
              ]
            }
          ]
        }
        """.trimIndent() + "\n"
}
