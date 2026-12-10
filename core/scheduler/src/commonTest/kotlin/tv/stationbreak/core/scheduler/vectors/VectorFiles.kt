// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler.vectors

/**
 * Kotlin copies of the vector files the scheduler tests use. `VectorFilesInSyncTest` (jvmTest) fails if a published
 * copy differs from `docs/rules-format/vectors/`. A test in commonTest cannot read files, because linuxX64Test
 * cannot.
 */
@Suppress("LargeClass") // Data only: one entry per vector file.
internal object VectorFiles {
    val epochSeed: String =
        """
        {
          "description": "seed_n = splitmix64(seed + n * 0x9E3779B97F4A7C15), all wrapping modulo 2^64. n is a signed 64-bit whole number (it may be negative), given as a signed decimal string in n; before the multiplication it is reinterpreted as an unsigned 64-bit number in two's complement (n + 2^64 when n < 0), given as the object nUnsigned. state is the sum seed + n * gamma mod 2^64, the input to splitmix64, so a port without a native 64-bit integer can check each step. Every 64-bit value is an object: dec (unsigned decimal string), hex (16 lower-case digits, no prefix), hi and lo (its high and low 32 bits as 8 lower-case hex digits).",
          "source": "Computed with an independent Python reference written from the format doc and spec 08 only, without reading any Kotlin. Its splitmix64 and fnv1a64 first reproduce every published vector in splitmix64.json and fnv1a64.json.",
          "vectors": [
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "16294208416658607535",
                "hex": "e220a8397b1dcdaf",
                "hi": "e220a839",
                "lo": "7b1dcdaf"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "1",
              "nUnsigned": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "state": {
                "dec": "11400714819323198485",
                "hex": "9e3779b97f4a7c15",
                "hi": "9e3779b9",
                "lo": "7f4a7c15"
              },
              "seed_n": {
                "dec": "7960286522194355700",
                "hex": "6e789e6aa1b965f4",
                "hi": "6e789e6a",
                "lo": "a1b965f4"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7046029254386353131",
                "hex": "61c8864680b583eb",
                "hi": "61c88646",
                "lo": "80b583eb"
              },
              "seed_n": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "2",
              "nUnsigned": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "state": {
                "dec": "4354685564936845354",
                "hex": "3c6ef372fe94f82a",
                "hi": "3c6ef372",
                "lo": "fe94f82a"
              },
              "seed_n": {
                "dec": "487617019471545679",
                "hex": "06c45d188009454f",
                "hi": "06c45d18",
                "lo": "8009454f"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10743492468318333425",
                "hex": "95188d7a7d32e9f1",
                "hi": "95188d7a",
                "lo": "7d32e9f1"
              },
              "seed_n": {
                "dec": "12873386436220981173",
                "hex": "b2a774c1f3488fb5",
                "hi": "b2a774c1",
                "lo": "f3488fb5"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "-365",
              "nUnsigned": {
                "dec": "18446744073709551251",
                "hex": "fffffffffffffe93",
                "hi": "ffffffff",
                "lo": "fffffe93"
              },
              "state": {
                "dec": "7703251605391218191",
                "hex": "6ae7728582cd160f",
                "hi": "6ae77285",
                "lo": "82cd160f"
              },
              "seed_n": {
                "dec": "15342707396138644123",
                "hex": "d4ec3f166f9a329b",
                "hi": "d4ec3f16",
                "lo": "6f9a329b"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "20000",
              "nUnsigned": {
                "dec": "20000",
                "hex": "0000000000004e20",
                "hi": "00000000",
                "lo": "00004e20"
              },
              "state": {
                "dec": "12539635413911726240",
                "hex": "ae05bbf89b1de8a0",
                "hi": "ae05bbf8",
                "lo": "9b1de8a0"
              },
              "seed_n": {
                "dec": "3991949768504768118",
                "hex": "3766412a08edf676",
                "hi": "3766412a",
                "lo": "08edf676"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "2147483648",
              "nUnsigned": {
                "dec": "2147483648",
                "hex": "0000000080000000",
                "hi": "00000000",
                "lo": "80000000"
              },
              "state": {
                "dec": "13809512047219572736",
                "hex": "bfa53e0a80000000",
                "hi": "bfa53e0a",
                "lo": "80000000"
              },
              "seed_n": {
                "dec": "8101657270646774300",
                "hex": "706ede5cfcdc9a1c",
                "hi": "706ede5c",
                "lo": "fcdc9a1c"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4637232026489978880",
                "hex": "405ac1f580000000",
                "hi": "405ac1f5",
                "lo": "80000000"
              },
              "seed_n": {
                "dec": "17417930007179858186",
                "hex": "f1b8eb0eb092910a",
                "hi": "f1b8eb0e",
                "lo": "b092910a"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "47939714376772075",
                "hex": "00aa50ea8e0fa9eb",
                "hi": "00aa50ea",
                "lo": "8e0fa9eb"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "-4611686018427387904",
              "nUnsigned": {
                "dec": "13835058055282163712",
                "hex": "c000000000000000",
                "hi": "c0000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "13835058055282163712",
                "hex": "c000000000000000",
                "hi": "c0000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "673586283495342769",
                "hex": "09590f27f150c2b1",
                "hi": "09590f27",
                "lo": "f150c2b1"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "seed_n": {
                "dec": "10451216379200822465",
                "hex": "910a2dec89025cc1",
                "hi": "910a2dec",
                "lo": "89025cc1"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "1",
              "nUnsigned": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "state": {
                "dec": "11400714819323198486",
                "hex": "9e3779b97f4a7c16",
                "hi": "9e3779b9",
                "lo": "7f4a7c16"
              },
              "seed_n": {
                "dec": "13757245211066428519",
                "hex": "beeb8da1658eec67",
                "hi": "beeb8da1",
                "lo": "658eec67"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7046029254386353132",
                "hex": "61c8864680b583ec",
                "hi": "61c88646",
                "lo": "80b583ec"
              },
              "seed_n": {
                "dec": "6238072747940578789",
                "hex": "5692161d100b05e5",
                "hi": "5692161d",
                "lo": "100b05e5"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "2",
              "nUnsigned": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "state": {
                "dec": "4354685564936845355",
                "hex": "3c6ef372fe94f82b",
                "hi": "3c6ef372",
                "lo": "fe94f82b"
              },
              "seed_n": {
                "dec": "17911839290282890590",
                "hex": "f893a2eefb32555e",
                "hi": "f893a2ee",
                "lo": "fb32555e"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10743492468318333426",
                "hex": "95188d7a7d32e9f2",
                "hi": "95188d7a",
                "lo": "7d32e9f2"
              },
              "seed_n": {
                "dec": "8298301837040100961",
                "hex": "73297d8df3bf2661",
                "hi": "73297d8d",
                "lo": "f3bf2661"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "-365",
              "nUnsigned": {
                "dec": "18446744073709551251",
                "hex": "fffffffffffffe93",
                "hi": "ffffffff",
                "lo": "fffffe93"
              },
              "state": {
                "dec": "7703251605391218192",
                "hex": "6ae7728582cd1610",
                "hi": "6ae77285",
                "lo": "82cd1610"
              },
              "seed_n": {
                "dec": "11908921356744259792",
                "hex": "a544fce0b6cdf8d0",
                "hi": "a544fce0",
                "lo": "b6cdf8d0"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "20000",
              "nUnsigned": {
                "dec": "20000",
                "hex": "0000000000004e20",
                "hi": "00000000",
                "lo": "00004e20"
              },
              "state": {
                "dec": "12539635413911726241",
                "hex": "ae05bbf89b1de8a1",
                "hi": "ae05bbf8",
                "lo": "9b1de8a1"
              },
              "seed_n": {
                "dec": "4685535427336323203",
                "hex": "41065da568e3c083",
                "hi": "41065da5",
                "lo": "68e3c083"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "2147483648",
              "nUnsigned": {
                "dec": "2147483648",
                "hex": "0000000080000000",
                "hi": "00000000",
                "lo": "80000000"
              },
              "state": {
                "dec": "13809512047219572737",
                "hex": "bfa53e0a80000001",
                "hi": "bfa53e0a",
                "lo": "80000001"
              },
              "seed_n": {
                "dec": "10376807208511411550",
                "hex": "9001d32d6e09155e",
                "hi": "9001d32d",
                "lo": "6e09155e"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4637232026489978881",
                "hex": "405ac1f580000001",
                "hi": "405ac1f5",
                "lo": "80000001"
              },
              "seed_n": {
                "dec": "17022809499183361285",
                "hex": "ec3d2b0c7df82d05",
                "hi": "ec3d2b0c",
                "lo": "7df82d05"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4611686018427387905",
                "hex": "4000000000000001",
                "hi": "40000000",
                "lo": "00000001"
              },
              "seed_n": {
                "dec": "10627083609311372481",
                "hex": "937afc3ceb6164c1",
                "hi": "937afc3c",
                "lo": "eb6164c1"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "-4611686018427387904",
              "nUnsigned": {
                "dec": "13835058055282163712",
                "hex": "c000000000000000",
                "hi": "c0000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "13835058055282163713",
                "hex": "c000000000000001",
                "hi": "c0000000",
                "lo": "00000001"
              },
              "seed_n": {
                "dec": "17845480202569670554",
                "hex": "f7a7e1b1e06e5f9a",
                "hi": "f7a7e1b1",
                "lo": "e06e5f9a"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "5196802822362493915",
                "hex": "481ec0a212a9f3db",
                "hi": "481ec0a2",
                "lo": "12a9f3db"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "1",
              "nUnsigned": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "state": {
                "dec": "2177342782468422677",
                "hex": "1e3779b97f4a7c15",
                "hi": "1e3779b9",
                "lo": "7f4a7c15"
              },
              "seed_n": {
                "dec": "14154714916085338130",
                "hex": "c46fa638a6309012",
                "hi": "c46fa638",
                "lo": "a6309012"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "16269401291241128939",
                "hex": "e1c8864680b583eb",
                "hi": "e1c88646",
                "lo": "80b583eb"
              },
              "seed_n": {
                "dec": "2720858781877447050",
                "hex": "25c26ea579cea98a",
                "hi": "25c26ea5",
                "lo": "79cea98a"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "2",
              "nUnsigned": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "state": {
                "dec": "13578057601791621162",
                "hex": "bc6ef372fe94f82a",
                "hi": "bc6ef372",
                "lo": "fe94f82a"
              },
              "seed_n": {
                "dec": "7036458801432265024",
                "hex": "61a685ffc80a8140",
                "hi": "61a685ff",
                "lo": "c80a8140"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "1520120431463557617",
                "hex": "15188d7a7d32e9f1",
                "hi": "15188d7a",
                "lo": "7d32e9f1"
              },
              "seed_n": {
                "dec": "3582298715469653395",
                "hex": "31b6e1b3aee82593",
                "hi": "31b6e1b3",
                "lo": "aee82593"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "-365",
              "nUnsigned": {
                "dec": "18446744073709551251",
                "hex": "fffffffffffffe93",
                "hi": "ffffffff",
                "lo": "fffffe93"
              },
              "state": {
                "dec": "16926623642245993999",
                "hex": "eae7728582cd160f",
                "hi": "eae77285",
                "lo": "82cd160f"
              },
              "seed_n": {
                "dec": "410927093218016243",
                "hex": "05b3e8039bd7fbf3",
                "hi": "05b3e803",
                "lo": "9bd7fbf3"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "20000",
              "nUnsigned": {
                "dec": "20000",
                "hex": "0000000000004e20",
                "hi": "00000000",
                "lo": "00004e20"
              },
              "state": {
                "dec": "3316263377056950432",
                "hex": "2e05bbf89b1de8a0",
                "hi": "2e05bbf8",
                "lo": "9b1de8a0"
              },
              "seed_n": {
                "dec": "15691690178948965321",
                "hex": "d9c4151461bd23c9",
                "hi": "d9c41514",
                "lo": "61bd23c9"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "2147483648",
              "nUnsigned": {
                "dec": "2147483648",
                "hex": "0000000080000000",
                "hi": "00000000",
                "lo": "80000000"
              },
              "state": {
                "dec": "4586140010364796928",
                "hex": "3fa53e0a80000000",
                "hi": "3fa53e0a",
                "lo": "80000000"
              },
              "seed_n": {
                "dec": "14614091442958239261",
                "hex": "cacfaebd149a061d",
                "hi": "cacfaebd",
                "lo": "149a061d"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "13860604063344754688",
                "hex": "c05ac1f580000000",
                "hi": "c05ac1f5",
                "lo": "80000000"
              },
              "seed_n": {
                "dec": "16769035607070886340",
                "hex": "e8b79509d95649c4",
                "hi": "e8b79509",
                "lo": "d95649c4"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "13835058055282163712",
                "hex": "c000000000000000",
                "hi": "c0000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "673586283495342769",
                "hex": "09590f27f150c2b1",
                "hi": "09590f27",
                "lo": "f150c2b1"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "n": "-4611686018427387904",
              "nUnsigned": {
                "dec": "13835058055282163712",
                "hex": "c000000000000000",
                "hi": "c0000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "47939714376772075",
                "hex": "00aa50ea8e0fa9eb",
                "hi": "00aa50ea",
                "lo": "8e0fa9eb"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "seed_n": {
                "dec": "16490336266968443936",
                "hex": "e4d971771b652c20",
                "hi": "e4d97177",
                "lo": "1b652c20"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "1",
              "nUnsigned": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "state": {
                "dec": "11400714819323198484",
                "hex": "9e3779b97f4a7c14",
                "hi": "9e3779b9",
                "lo": "7f4a7c14"
              },
              "seed_n": {
                "dec": "16834447057089888969",
                "hex": "e99ff867dbf682c9",
                "hi": "e99ff867",
                "lo": "dbf682c9"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7046029254386353130",
                "hex": "61c8864680b583ea",
                "hi": "61c88646",
                "lo": "80b583ea"
              },
              "seed_n": {
                "dec": "13029008266876403067",
                "hex": "b4d055fcf2cbbd7b",
                "hi": "b4d055fc",
                "lo": "f2cbbd7b"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "2",
              "nUnsigned": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "state": {
                "dec": "4354685564936845353",
                "hex": "3c6ef372fe94f829",
                "hi": "3c6ef372",
                "lo": "fe94f829"
              },
              "seed_n": {
                "dec": "4048727598324417001",
                "hex": "382ff84cb27281e9",
                "hi": "382ff84c",
                "lo": "b27281e9"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10743492468318333424",
                "hex": "95188d7a7d32e9f0",
                "hi": "95188d7a",
                "lo": "7d32e9f0"
              },
              "seed_n": {
                "dec": "4388202121019622593",
                "hex": "3ce6069451fd84c1",
                "hi": "3ce60694",
                "lo": "51fd84c1"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "-365",
              "nUnsigned": {
                "dec": "18446744073709551251",
                "hex": "fffffffffffffe93",
                "hi": "ffffffff",
                "lo": "fffffe93"
              },
              "state": {
                "dec": "7703251605391218190",
                "hex": "6ae7728582cd160e",
                "hi": "6ae77285",
                "lo": "82cd160e"
              },
              "seed_n": {
                "dec": "13930621180530473727",
                "hex": "c1538227f60d3aff",
                "hi": "c1538227",
                "lo": "f60d3aff"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "20000",
              "nUnsigned": {
                "dec": "20000",
                "hex": "0000000000004e20",
                "hi": "00000000",
                "lo": "00004e20"
              },
              "state": {
                "dec": "12539635413911726239",
                "hex": "ae05bbf89b1de89f",
                "hi": "ae05bbf8",
                "lo": "9b1de89f"
              },
              "seed_n": {
                "dec": "9915276552434034440",
                "hex": "899a237db5972708",
                "hi": "899a237d",
                "lo": "b5972708"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "2147483648",
              "nUnsigned": {
                "dec": "2147483648",
                "hex": "0000000080000000",
                "hi": "00000000",
                "lo": "80000000"
              },
              "state": {
                "dec": "13809512047219572735",
                "hex": "bfa53e0a7fffffff",
                "hi": "bfa53e0a",
                "lo": "7fffffff"
              },
              "seed_n": {
                "dec": "4798375283289783497",
                "hex": "429740e5b3807cc9",
                "hi": "429740e5",
                "lo": "b3807cc9"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4637232026489978879",
                "hex": "405ac1f57fffffff",
                "hi": "405ac1f5",
                "lo": "7fffffff"
              },
              "seed_n": {
                "dec": "775297281072398034",
                "hex": "0ac268c4f9a57ed2",
                "hi": "0ac268c4",
                "lo": "f9a57ed2"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4611686018427387903",
                "hex": "3fffffffffffffff",
                "hi": "3fffffff",
                "lo": "ffffffff"
              },
              "seed_n": {
                "dec": "4890637089070741670",
                "hex": "43df0885536978a6",
                "hi": "43df0885",
                "lo": "536978a6"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "n": "-4611686018427387904",
              "nUnsigned": {
                "dec": "13835058055282163712",
                "hex": "c000000000000000",
                "hi": "c0000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "13835058055282163711",
                "hex": "bfffffffffffffff",
                "hi": "bfffffff",
                "lo": "ffffffff"
              },
              "seed_n": {
                "dec": "8902698456459349707",
                "hex": "7b8cbd13dfad8ecb",
                "hi": "7b8cbd13",
                "lo": "dfad8ecb"
              }
            },
            {
              "seed": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "seed_n": {
                "dec": "10905525725756348110",
                "hex": "975835de1c9756ce",
                "hi": "975835de",
                "lo": "1c9756ce"
              }
            },
            {
              "seed": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7046029254386353133",
                "hex": "61c8864680b583ed",
                "hi": "61c88646",
                "lo": "80b583ed"
              },
              "seed_n": {
                "dec": "15839785061582574730",
                "hex": "dbd238973a2b148a",
                "hi": "dbd23897",
                "lo": "3a2b148a"
              }
            },
            {
              "seed": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10743492468318333427",
                "hex": "95188d7a7d32e9f3",
                "hi": "95188d7a",
                "lo": "7d32e9f3"
              },
              "seed_n": {
                "dec": "1419104273982547728",
                "hex": "13b1abd185f7e710",
                "hi": "13b1abd1",
                "lo": "85f7e710"
              }
            },
            {
              "seed": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4637232026489978882",
                "hex": "405ac1f580000002",
                "hi": "405ac1f5",
                "lo": "80000002"
              },
              "seed_n": {
                "dec": "4128083071518174048",
                "hex": "3949e5ae9924eb60",
                "hi": "3949e5ae",
                "lo": "9924eb60"
              }
            },
            {
              "seed": {
                "dec": "2",
                "hex": "0000000000000002",
                "hi": "00000000",
                "lo": "00000002"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4611686018427387906",
                "hex": "4000000000000002",
                "hi": "40000000",
                "lo": "00000002"
              },
              "seed_n": {
                "dec": "3105674026862688757",
                "hex": "2b199212a74eb9f5",
                "hi": "2b199212",
                "lo": "a74eb9f5"
              }
            },
            {
              "seed": {
                "dec": "8",
                "hex": "0000000000000008",
                "hi": "00000000",
                "lo": "00000008"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "8",
                "hex": "0000000000000008",
                "hi": "00000000",
                "lo": "00000008"
              },
              "seed_n": {
                "dec": "11409396526365357622",
                "hex": "9e5651b0ef953636",
                "hi": "9e5651b0",
                "lo": "ef953636"
              }
            },
            {
              "seed": {
                "dec": "8",
                "hex": "0000000000000008",
                "hi": "00000000",
                "lo": "00000008"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7046029254386353139",
                "hex": "61c8864680b583f3",
                "hi": "61c88646",
                "lo": "80b583f3"
              },
              "seed_n": {
                "dec": "15378420243238726120",
                "hex": "d56b1fbb9ceba9e8",
                "hi": "d56b1fbb",
                "lo": "9ceba9e8"
              }
            },
            {
              "seed": {
                "dec": "8",
                "hex": "0000000000000008",
                "hi": "00000000",
                "lo": "00000008"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10743492468318333433",
                "hex": "95188d7a7d32e9f9",
                "hi": "95188d7a",
                "lo": "7d32e9f9"
              },
              "seed_n": {
                "dec": "1886053518787173",
                "hex": "0006b35b0e03c265",
                "hi": "0006b35b",
                "lo": "0e03c265"
              }
            },
            {
              "seed": {
                "dec": "8",
                "hex": "0000000000000008",
                "hi": "00000000",
                "lo": "00000008"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4637232026489978888",
                "hex": "405ac1f580000008",
                "hi": "405ac1f5",
                "lo": "80000008"
              },
              "seed_n": {
                "dec": "2474514112255993859",
                "hex": "22573d797cb5a803",
                "hi": "22573d79",
                "lo": "7cb5a803"
              }
            },
            {
              "seed": {
                "dec": "8",
                "hex": "0000000000000008",
                "hi": "00000000",
                "lo": "00000008"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4611686018427387912",
                "hex": "4000000000000008",
                "hi": "40000000",
                "lo": "00000008"
              },
              "seed_n": {
                "dec": "1191830871097671052",
                "hex": "108a3bdcd81efd8c",
                "hi": "108a3bdc",
                "lo": "d81efd8c"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775807",
                "hex": "7fffffffffffffff",
                "hi": "7fffffff",
                "lo": "ffffffff"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "9223372036854775807",
                "hex": "7fffffffffffffff",
                "hi": "7fffffff",
                "lo": "ffffffff"
              },
              "seed_n": {
                "dec": "3055647633038352039",
                "hex": "2a67d7552e039ea7",
                "hi": "2a67d755",
                "lo": "2e039ea7"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775807",
                "hex": "7fffffffffffffff",
                "hi": "7fffffff",
                "lo": "ffffffff"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "16269401291241128938",
                "hex": "e1c8864680b583ea",
                "hi": "e1c88646",
                "lo": "80b583ea"
              },
              "seed_n": {
                "dec": "6514504133438201533",
                "hex": "5a682afe7965debd",
                "hi": "5a682afe",
                "lo": "7965debd"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775807",
                "hex": "7fffffffffffffff",
                "hi": "7fffffff",
                "lo": "ffffffff"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "1520120431463557616",
                "hex": "15188d7a7d32e9f0",
                "hi": "15188d7a",
                "lo": "7d32e9f0"
              },
              "seed_n": {
                "dec": "17062201502711056662",
                "hex": "ecc91dde073a8916",
                "hi": "ecc91dde",
                "lo": "073a8916"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775807",
                "hex": "7fffffffffffffff",
                "hi": "7fffffff",
                "lo": "ffffffff"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "13860604063344754687",
                "hex": "c05ac1f57fffffff",
                "hi": "c05ac1f5",
                "lo": "7fffffff"
              },
              "seed_n": {
                "dec": "13486979615401188248",
                "hex": "bb2b6080ccec1b98",
                "hi": "bb2b6080",
                "lo": "ccec1b98"
              }
            },
            {
              "seed": {
                "dec": "9223372036854775807",
                "hex": "7fffffffffffffff",
                "hi": "7fffffff",
                "lo": "ffffffff"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "13835058055282163711",
                "hex": "bfffffffffffffff",
                "hi": "bfffffff",
                "lo": "ffffffff"
              },
              "seed_n": {
                "dec": "8902698456459349707",
                "hex": "7b8cbd13dfad8ecb",
                "hi": "7b8cbd13",
                "lo": "dfad8ecb"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551614",
                "hex": "fffffffffffffffe",
                "hi": "ffffffff",
                "lo": "fffffffe"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "18446744073709551614",
                "hex": "fffffffffffffffe",
                "hi": "ffffffff",
                "lo": "fffffffe"
              },
              "seed_n": {
                "dec": "17519071339639777313",
                "hex": "f3203e9039f4a821",
                "hi": "f3203e90",
                "lo": "39f4a821"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551614",
                "hex": "fffffffffffffffe",
                "hi": "ffffffff",
                "lo": "fffffffe"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7046029254386353129",
                "hex": "61c8864680b583e9",
                "hi": "61c88646",
                "lo": "80b583e9"
              },
              "seed_n": {
                "dec": "15719503542151743746",
                "hex": "da26e52fa3730902",
                "hi": "da26e52f",
                "lo": "a3730902"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551614",
                "hex": "fffffffffffffffe",
                "hi": "ffffffff",
                "lo": "fffffffe"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10743492468318333423",
                "hex": "95188d7a7d32e9ef",
                "hi": "95188d7a",
                "lo": "7d32e9ef"
              },
              "seed_n": {
                "dec": "6198029003072501384",
                "hex": "5603d28a2bb47688",
                "hi": "5603d28a",
                "lo": "2bb47688"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551614",
                "hex": "fffffffffffffffe",
                "hi": "ffffffff",
                "lo": "fffffffe"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4637232026489978878",
                "hex": "405ac1f57ffffffe",
                "hi": "405ac1f5",
                "lo": "7ffffffe"
              },
              "seed_n": {
                "dec": "6056949945049547282",
                "hex": "540e9be249000212",
                "hi": "540e9be2",
                "lo": "49000212"
              }
            },
            {
              "seed": {
                "dec": "18446744073709551614",
                "hex": "fffffffffffffffe",
                "hi": "ffffffff",
                "lo": "fffffffe"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4611686018427387902",
                "hex": "3ffffffffffffffe",
                "hi": "3fffffff",
                "lo": "fffffffe"
              },
              "seed_n": {
                "dec": "5906310554548529779",
                "hex": "51f76e2809016a73",
                "hi": "51f76e28",
                "lo": "09016a73"
              }
            },
            {
              "seed": {
                "dec": "11400714819323198485",
                "hex": "9e3779b97f4a7c15",
                "hi": "9e3779b9",
                "lo": "7f4a7c15"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "11400714819323198485",
                "hex": "9e3779b97f4a7c15",
                "hi": "9e3779b9",
                "lo": "7f4a7c15"
              },
              "seed_n": {
                "dec": "7960286522194355700",
                "hex": "6e789e6aa1b965f4",
                "hi": "6e789e6a",
                "lo": "a1b965f4"
              }
            },
            {
              "seed": {
                "dec": "11400714819323198485",
                "hex": "9e3779b97f4a7c15",
                "hi": "9e3779b9",
                "lo": "7f4a7c15"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "16294208416658607535",
                "hex": "e220a8397b1dcdaf",
                "hi": "e220a839",
                "lo": "7b1dcdaf"
              }
            },
            {
              "seed": {
                "dec": "11400714819323198485",
                "hex": "9e3779b97f4a7c15",
                "hi": "9e3779b9",
                "lo": "7f4a7c15"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "3697463213931980294",
                "hex": "33500733fc7d6606",
                "hi": "33500733",
                "lo": "fc7d6606"
              },
              "seed_n": {
                "dec": "52797322102848970",
                "hex": "00bb92e27d083dca",
                "hi": "00bb92e2",
                "lo": "7d083dca"
              }
            },
            {
              "seed": {
                "dec": "11400714819323198485",
                "hex": "9e3779b97f4a7c15",
                "hi": "9e3779b9",
                "lo": "7f4a7c15"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "16037946845813177365",
                "hex": "de923baeff4a7c15",
                "hi": "de923bae",
                "lo": "ff4a7c15"
              },
              "seed_n": {
                "dec": "3932696629967636553",
                "hex": "3693bebfa698c849",
                "hi": "3693bebf",
                "lo": "a698c849"
              }
            },
            {
              "seed": {
                "dec": "11400714819323198485",
                "hex": "9e3779b97f4a7c15",
                "hi": "9e3779b9",
                "lo": "7f4a7c15"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "16012400837750586389",
                "hex": "de3779b97f4a7c15",
                "hi": "de3779b9",
                "lo": "7f4a7c15"
              },
              "seed_n": {
                "dec": "13647987970143295485",
                "hex": "bd6764bfab3217fd",
                "hi": "bd6764bf",
                "lo": "ab3217fd"
              }
            },
            {
              "seed": {
                "dec": "16045690984503098046",
                "hex": "deadbeefcafebabe",
                "hi": "deadbeef",
                "lo": "cafebabe"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "16045690984503098046",
                "hex": "deadbeefcafebabe",
                "hi": "deadbeef",
                "lo": "cafebabe"
              },
              "seed_n": {
                "dec": "972095092378118610",
                "hex": "0d7d93560d1929d2",
                "hi": "0d7d9356",
                "lo": "0d1929d2"
              }
            },
            {
              "seed": {
                "dec": "16045690984503098046",
                "hex": "deadbeefcafebabe",
                "hi": "deadbeef",
                "lo": "cafebabe"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "4644976165179899561",
                "hex": "407645364bb43ea9",
                "hi": "40764536",
                "lo": "4bb43ea9"
              },
              "seed_n": {
                "dec": "8851374607299503404",
                "hex": "7ad6664f09ffe52c",
                "hi": "7ad6664f",
                "lo": "09ffe52c"
              }
            },
            {
              "seed": {
                "dec": "16045690984503098046",
                "hex": "deadbeefcafebabe",
                "hi": "deadbeef",
                "lo": "cafebabe"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "8342439379111879855",
                "hex": "73c64c6a4831a4af",
                "hi": "73c64c6a",
                "lo": "4831a4af"
              },
              "seed_n": {
                "dec": "13943147085873156055",
                "hex": "c1800266907e0fd7",
                "hi": "c1800266",
                "lo": "907e0fd7"
              }
            },
            {
              "seed": {
                "dec": "16045690984503098046",
                "hex": "deadbeefcafebabe",
                "hi": "deadbeef",
                "lo": "cafebabe"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "2236178937283525310",
                "hex": "1f0880e54afebabe",
                "hi": "1f0880e5",
                "lo": "4afebabe"
              },
              "seed_n": {
                "dec": "18144633433586921642",
                "hex": "fbceaff9349ff0aa",
                "hi": "fbceaff9",
                "lo": "349ff0aa"
              }
            },
            {
              "seed": {
                "dec": "16045690984503098046",
                "hex": "deadbeefcafebabe",
                "hi": "deadbeef",
                "lo": "cafebabe"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "2210632929220934334",
                "hex": "1eadbeefcafebabe",
                "hi": "1eadbeef",
                "lo": "cafebabe"
              },
              "seed_n": {
                "dec": "16193692200338354201",
                "hex": "e0bb8d42232e7019",
                "hi": "e0bb8d42",
                "lo": "232e7019"
              }
            },
            {
              "seed": {
                "dec": "123456789012345678",
                "hex": "01b69b4ba630f34e",
                "hi": "01b69b4b",
                "lo": "a630f34e"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "123456789012345678",
                "hex": "01b69b4ba630f34e",
                "hi": "01b69b4b",
                "lo": "a630f34e"
              },
              "seed_n": {
                "dec": "7980498287625454211",
                "hex": "6ec06ce8fc874283",
                "hi": "6ec06ce8",
                "lo": "fc874283"
              }
            },
            {
              "seed": {
                "dec": "123456789012345678",
                "hex": "01b69b4ba630f34e",
                "hi": "01b69b4b",
                "lo": "a630f34e"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7169486043398698809",
                "hex": "637f219226e67739",
                "hi": "637f2192",
                "lo": "26e67739"
              },
              "seed_n": {
                "dec": "1325018927020156977",
                "hex": "126369b1a1b4a831",
                "hi": "126369b1",
                "lo": "a1b4a831"
              }
            },
            {
              "seed": {
                "dec": "123456789012345678",
                "hex": "01b69b4ba630f34e",
                "hi": "01b69b4b",
                "lo": "a630f34e"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10866949257330679103",
                "hex": "96cf28c62363dd3f",
                "hi": "96cf28c6",
                "lo": "2363dd3f"
              },
              "seed_n": {
                "dec": "5766319110181086582",
                "hex": "500614adefe3e576",
                "hi": "500614ad",
                "lo": "efe3e576"
              }
            },
            {
              "seed": {
                "dec": "123456789012345678",
                "hex": "01b69b4ba630f34e",
                "hi": "01b69b4b",
                "lo": "a630f34e"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4760688815502324558",
                "hex": "42115d412630f34e",
                "hi": "42115d41",
                "lo": "2630f34e"
              },
              "seed_n": {
                "dec": "12086469150962050616",
                "hex": "a7bbc3a7ebcf6638",
                "hi": "a7bbc3a7",
                "lo": "ebcf6638"
              }
            },
            {
              "seed": {
                "dec": "123456789012345678",
                "hex": "01b69b4ba630f34e",
                "hi": "01b69b4b",
                "lo": "a630f34e"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4735142807439733582",
                "hex": "41b69b4ba630f34e",
                "hi": "41b69b4b",
                "lo": "a630f34e"
              },
              "seed_n": {
                "dec": "11703937790954549091",
                "hex": "a26cbd69271daf63",
                "hi": "a26cbd69",
                "lo": "271daf63"
              }
            },
            {
              "seed": {
                "dec": "81985529216486895",
                "hex": "0123456789abcdef",
                "hi": "01234567",
                "lo": "89abcdef"
              },
              "n": "0",
              "nUnsigned": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "81985529216486895",
                "hex": "0123456789abcdef",
                "hi": "01234567",
                "lo": "89abcdef"
              },
              "seed_n": {
                "dec": "1547611027431991965",
                "hex": "157a3807a48faa9d",
                "hi": "157a3807",
                "lo": "a48faa9d"
              }
            },
            {
              "seed": {
                "dec": "81985529216486895",
                "hex": "0123456789abcdef",
                "hi": "01234567",
                "lo": "89abcdef"
              },
              "n": "-1",
              "nUnsigned": {
                "dec": "18446744073709551615",
                "hex": "ffffffffffffffff",
                "hi": "ffffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "7128014783602840026",
                "hex": "62ebcbae0a6151da",
                "hi": "62ebcbae",
                "lo": "0a6151da"
              },
              "seed_n": {
                "dec": "12880392674509918508",
                "hex": "b2c058e4ebb5112c",
                "hi": "b2c058e4",
                "lo": "ebb5112c"
              }
            },
            {
              "seed": {
                "dec": "81985529216486895",
                "hex": "0123456789abcdef",
                "hi": "01234567",
                "lo": "89abcdef"
              },
              "n": "365",
              "nUnsigned": {
                "dec": "365",
                "hex": "000000000000016d",
                "hi": "00000000",
                "lo": "0000016d"
              },
              "state": {
                "dec": "10825477997534820320",
                "hex": "963bd2e206deb7e0",
                "hi": "963bd2e2",
                "lo": "06deb7e0"
              },
              "seed_n": {
                "dec": "374167308818919702",
                "hex": "05314f2f58b73116",
                "hi": "05314f2f",
                "lo": "58b73116"
              }
            },
            {
              "seed": {
                "dec": "81985529216486895",
                "hex": "0123456789abcdef",
                "hi": "01234567",
                "lo": "89abcdef"
              },
              "n": "-2147483648",
              "nUnsigned": {
                "dec": "18446744071562067968",
                "hex": "ffffffff80000000",
                "hi": "ffffffff",
                "lo": "80000000"
              },
              "state": {
                "dec": "4719217555706465775",
                "hex": "417e075d09abcdef",
                "hi": "417e075d",
                "lo": "09abcdef"
              },
              "seed_n": {
                "dec": "12455125106628137928",
                "hex": "acd97e4b5d9e93c8",
                "hi": "acd97e4b",
                "lo": "5d9e93c8"
              }
            },
            {
              "seed": {
                "dec": "81985529216486895",
                "hex": "0123456789abcdef",
                "hi": "01234567",
                "lo": "89abcdef"
              },
              "n": "4611686018427387904",
              "nUnsigned": {
                "dec": "4611686018427387904",
                "hex": "4000000000000000",
                "hi": "40000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "4693671547643874799",
                "hex": "4123456789abcdef",
                "hi": "41234567",
                "lo": "89abcdef"
              },
              "seed_n": {
                "dec": "4875588584070787019",
                "hex": "43a991fc387d2fcb",
                "hi": "43a991fc",
                "lo": "387d2fcb"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "9223372036854775807",
              "nUnsigned": {
                "dec": "9223372036854775807",
                "hex": "7fffffffffffffff",
                "hi": "7fffffff",
                "lo": "ffffffff"
              },
              "state": {
                "dec": "16269401291241128939",
                "hex": "e1c8864680b583eb",
                "hi": "e1c88646",
                "lo": "80b583eb"
              },
              "seed_n": {
                "dec": "2720858781877447050",
                "hex": "25c26ea579cea98a",
                "hi": "25c26ea5",
                "lo": "79cea98a"
              }
            },
            {
              "seed": {
                "dec": "0",
                "hex": "0000000000000000",
                "hi": "00000000",
                "lo": "00000000"
              },
              "n": "-9223372036854775808",
              "nUnsigned": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "seed_n": {
                "dec": "5196802822362493915",
                "hex": "481ec0a212a9f3db",
                "hi": "481ec0a2",
                "lo": "12a9f3db"
              }
            },
            {
              "seed": {
                "dec": "1",
                "hex": "0000000000000001",
                "hi": "00000000",
                "lo": "00000001"
              },
              "n": "-9223372036854775808",
              "nUnsigned": {
                "dec": "9223372036854775808",
                "hex": "8000000000000000",
                "hi": "80000000",
                "lo": "00000000"
              },
              "state": {
                "dec": "9223372036854775809",
                "hex": "8000000000000001",
                "hi": "80000000",
                "lo": "00000001"
              },
              "seed_n": {
                "dec": "15864479691206154794",
                "hex": "dc29f439bcbdda2a",
                "hi": "dc29f439",
                "lo": "bcbdda2a"
              }
            }
          ]
        }
        """.trimIndent() + "\n"

    /**
     * Cases for the epoch maths (`epoch-math.json`), from the same independent reference.
     */
    val epochMath: String =
        """
        {
          "description": "Epoch maths from the format doc (Timing). Input: t (milliseconds since 1970-01-01T00:00:00Z, signed decimal string), utcOffsetMinutes, start (HH:MM) and epochHours. offsetMs = utcOffsetMinutes * 60000; startMs = (hours * 60 + minutes) * 60000; epochMs = epochHours * 3600000; n = floor((t + offsetMs - startMs) / epochMs), rounded toward negative infinity; epochStart(n) = n * epochMs + startMs - offsetMs. Output: n and epochStart as signed decimal strings. Every case satisfies epochStart(n) <= t < epochStart(n) + epochMs. Use 64-bit integers.",
          "source": "Computed with an independent Python reference written from the format doc and spec 08 only, without reading any Kotlin. Calendar dates in the case names are proleptic Gregorian, UTC.",
          "vectors": [
            {
              "name": "UTC-5 start 06:00, noon UTC",
              "input": {
                "t": "1792152000000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "UTC-5 start 06:00, exactly on the boundary 11:00Z",
              "input": {
                "t": "1792148400000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "UTC-5 start 06:00, 1 ms before the boundary",
              "input": {
                "t": "1792148399999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792062000000"
              }
            },
            {
              "name": "UTC-5 start 06:00, 1 ms after the boundary",
              "input": {
                "t": "1792148400001",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "UTC-5 start 06:00, last ms of the epoch",
              "input": {
                "t": "1792234799999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "Nepal +345 start 18:30, noon UTC",
              "input": {
                "t": "1792152000000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792068300000"
              }
            },
            {
              "name": "Nepal +345 start 18:30, on the boundary 12:45Z",
              "input": {
                "t": "1792154700000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "Nepal +345 start 18:30, 1 ms before 12:45Z",
              "input": {
                "t": "1792154699999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792068300000"
              }
            },
            {
              "name": "Nepal +345 start 18:30, midnight UTC",
              "input": {
                "t": "1792108800000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792068300000"
              }
            },
            {
              "name": "India +330 start 00:00, noon UTC",
              "input": {
                "t": "1792152000000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792089000000"
              }
            },
            {
              "name": "India +330 start 00:00, on the boundary 18:30Z",
              "input": {
                "t": "1792089000000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792089000000"
              }
            },
            {
              "name": "India +330 start 00:00, 1 ms before 18:30Z",
              "input": {
                "t": "1792088999999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792002600000"
              }
            },
            {
              "name": "India +330 start 00:00, t = 0",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "0",
                "epochStart": "-19800000"
              }
            },
            {
              "name": "UTC-12 start 06:00",
              "input": {
                "t": "1792152000000",
                "utcOffsetMinutes": -720,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792087200000"
              }
            },
            {
              "name": "UTC+14 start 06:00",
              "input": {
                "t": "1792152000000",
                "utcOffsetMinutes": 840,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792080000000"
              }
            },
            {
              "name": "UTC+14 start 00:30, 8 h epochs",
              "input": {
                "t": "1792152000000",
                "utcOffsetMinutes": 840,
                "start": "00:30",
                "epochHours": 8
              },
              "output": {
                "n": "62229",
                "epochStart": "1792146600000"
              }
            },
            {
              "name": "UTC-12 start 23:30, 12 h epochs",
              "input": {
                "t": "1792152000000",
                "utcOffsetMinutes": -720,
                "start": "23:30",
                "epochHours": 12
              },
              "output": {
                "n": "41482",
                "epochStart": "1792150200000"
              }
            },
            {
              "name": "UTC+0 start 00:00, t = 0",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "-1",
                "epochStart": "-86400000"
              }
            },
            {
              "name": "t = -1, UTC-5 start 06:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "-1",
                "epochStart": "-46800000"
              }
            },
            {
              "name": "1969-12-31 12:00Z, Nepal start 18:30",
              "input": {
                "t": "-43200000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "-2",
                "epochStart": "-126900000"
              }
            },
            {
              "name": "1969-07-20 20:17Z, India start 00:00, 6 h",
              "input": {
                "t": "-14182980000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 6
              },
              "output": {
                "n": "-656",
                "epochStart": "-14189400000"
              }
            },
            {
              "name": "1900-01-01 00:00Z, UTC-5 start 06:00",
              "input": {
                "t": "-2208988800000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "-25568",
                "epochStart": "-2209035600000"
              }
            },
            {
              "name": "before 1970, exactly on a boundary",
              "input": {
                "t": "-219600000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "-3",
                "epochStart": "-219600000"
              }
            },
            {
              "name": "before 1970, 1 ms before a boundary",
              "input": {
                "t": "-219600001",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "-4",
                "epochStart": "-306000000"
              }
            },
            {
              "name": "2100-01-01 00:00Z, Nepal start 18:30",
              "input": {
                "t": "4102444800000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "47481",
                "epochStart": "4102404300000"
              }
            },
            {
              "name": "2262-04-11 00:00Z, UTC+14 start 06:00, 1 h",
              "input": {
                "t": "9223286400000",
                "utcOffsetMinutes": 840,
                "start": "06:00",
                "epochHours": 1
              },
              "output": {
                "n": "2562032",
                "epochStart": "9223286400000"
              }
            },
            {
              "name": "1 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 1
              },
              "output": {
                "n": "497812",
                "epochStart": "1792162800000"
              }
            },
            {
              "name": "1 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792162800000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 1
              },
              "output": {
                "n": "497812",
                "epochStart": "1792162800000"
              }
            },
            {
              "name": "1 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792162799999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 1
              },
              "output": {
                "n": "497811",
                "epochStart": "1792159200000"
              }
            },
            {
              "name": "1 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 1
              },
              "output": {
                "n": "497810",
                "epochStart": "1792161900000"
              }
            },
            {
              "name": "1 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792161900000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 1
              },
              "output": {
                "n": "497810",
                "epochStart": "1792161900000"
              }
            },
            {
              "name": "1 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792161899999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 1
              },
              "output": {
                "n": "497809",
                "epochStart": "1792158300000"
              }
            },
            {
              "name": "1 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 1
              },
              "output": {
                "n": "497828",
                "epochStart": "1792161000000"
              }
            },
            {
              "name": "1 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792161000000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 1
              },
              "output": {
                "n": "497828",
                "epochStart": "1792161000000"
              }
            },
            {
              "name": "1 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792160999999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 1
              },
              "output": {
                "n": "497827",
                "epochStart": "1792157400000"
              }
            },
            {
              "name": "1 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 1
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "1 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 1
              },
              "output": {
                "n": "-1",
                "epochStart": "-3600000"
              }
            },
            {
              "name": "1 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 1
              },
              "output": {
                "n": "-42342",
                "epochStart": "-152391600000"
              }
            },
            {
              "name": "2 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 2
              },
              "output": {
                "n": "248906",
                "epochStart": "1792162800000"
              }
            },
            {
              "name": "2 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792162800000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 2
              },
              "output": {
                "n": "248906",
                "epochStart": "1792162800000"
              }
            },
            {
              "name": "2 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792162799999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 2
              },
              "output": {
                "n": "248905",
                "epochStart": "1792155600000"
              }
            },
            {
              "name": "2 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 2
              },
              "output": {
                "n": "248905",
                "epochStart": "1792161900000"
              }
            },
            {
              "name": "2 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792161900000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 2
              },
              "output": {
                "n": "248905",
                "epochStart": "1792161900000"
              }
            },
            {
              "name": "2 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792161899999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 2
              },
              "output": {
                "n": "248904",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "2 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 2
              },
              "output": {
                "n": "248914",
                "epochStart": "1792161000000"
              }
            },
            {
              "name": "2 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792161000000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 2
              },
              "output": {
                "n": "248914",
                "epochStart": "1792161000000"
              }
            },
            {
              "name": "2 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792160999999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 2
              },
              "output": {
                "n": "248913",
                "epochStart": "1792153800000"
              }
            },
            {
              "name": "2 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 2
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "2 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 2
              },
              "output": {
                "n": "-1",
                "epochStart": "-7200000"
              }
            },
            {
              "name": "2 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 2
              },
              "output": {
                "n": "-21171",
                "epochStart": "-152391600000"
              }
            },
            {
              "name": "3 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 3
              },
              "output": {
                "n": "165937",
                "epochStart": "1792159200000"
              }
            },
            {
              "name": "3 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792159200000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 3
              },
              "output": {
                "n": "165937",
                "epochStart": "1792159200000"
              }
            },
            {
              "name": "3 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792159199999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 3
              },
              "output": {
                "n": "165936",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "3 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 3
              },
              "output": {
                "n": "165936",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "3 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792154700000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 3
              },
              "output": {
                "n": "165936",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "3 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792154699999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 3
              },
              "output": {
                "n": "165935",
                "epochStart": "1792143900000"
              }
            },
            {
              "name": "3 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 3
              },
              "output": {
                "n": "165942",
                "epochStart": "1792153800000"
              }
            },
            {
              "name": "3 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792153800000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 3
              },
              "output": {
                "n": "165942",
                "epochStart": "1792153800000"
              }
            },
            {
              "name": "3 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792153799999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 3
              },
              "output": {
                "n": "165941",
                "epochStart": "1792143000000"
              }
            },
            {
              "name": "3 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 3
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "3 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 3
              },
              "output": {
                "n": "-1",
                "epochStart": "-10800000"
              }
            },
            {
              "name": "3 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 3
              },
              "output": {
                "n": "-14114",
                "epochStart": "-152391600000"
              }
            },
            {
              "name": "4 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 4
              },
              "output": {
                "n": "124453",
                "epochStart": "1792162800000"
              }
            },
            {
              "name": "4 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792162800000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 4
              },
              "output": {
                "n": "124453",
                "epochStart": "1792162800000"
              }
            },
            {
              "name": "4 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792162799999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 4
              },
              "output": {
                "n": "124452",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "4 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 4
              },
              "output": {
                "n": "124452",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "4 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792154700000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 4
              },
              "output": {
                "n": "124452",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "4 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792154699999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 4
              },
              "output": {
                "n": "124451",
                "epochStart": "1792140300000"
              }
            },
            {
              "name": "4 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 4
              },
              "output": {
                "n": "124457",
                "epochStart": "1792161000000"
              }
            },
            {
              "name": "4 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792161000000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 4
              },
              "output": {
                "n": "124457",
                "epochStart": "1792161000000"
              }
            },
            {
              "name": "4 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792160999999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 4
              },
              "output": {
                "n": "124456",
                "epochStart": "1792146600000"
              }
            },
            {
              "name": "4 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 4
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "4 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 4
              },
              "output": {
                "n": "-1",
                "epochStart": "-14400000"
              }
            },
            {
              "name": "4 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 4
              },
              "output": {
                "n": "-10586",
                "epochStart": "-152398800000"
              }
            },
            {
              "name": "6 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 6
              },
              "output": {
                "n": "82968",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "6 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792148400000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 6
              },
              "output": {
                "n": "82968",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "6 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792148399999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 6
              },
              "output": {
                "n": "82967",
                "epochStart": "1792126800000"
              }
            },
            {
              "name": "6 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 6
              },
              "output": {
                "n": "82968",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "6 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792154700000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 6
              },
              "output": {
                "n": "82968",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "6 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792154699999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 6
              },
              "output": {
                "n": "82967",
                "epochStart": "1792133100000"
              }
            },
            {
              "name": "6 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 6
              },
              "output": {
                "n": "82971",
                "epochStart": "1792153800000"
              }
            },
            {
              "name": "6 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792153800000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 6
              },
              "output": {
                "n": "82971",
                "epochStart": "1792153800000"
              }
            },
            {
              "name": "6 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792153799999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 6
              },
              "output": {
                "n": "82970",
                "epochStart": "1792132200000"
              }
            },
            {
              "name": "6 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 6
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "6 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 6
              },
              "output": {
                "n": "-1",
                "epochStart": "-21600000"
              }
            },
            {
              "name": "6 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 6
              },
              "output": {
                "n": "-7057",
                "epochStart": "-152391600000"
              }
            },
            {
              "name": "8 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 8
              },
              "output": {
                "n": "62226",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "8 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792148400000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 8
              },
              "output": {
                "n": "62226",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "8 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792148399999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 8
              },
              "output": {
                "n": "62225",
                "epochStart": "1792119600000"
              }
            },
            {
              "name": "8 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 8
              },
              "output": {
                "n": "62226",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "8 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792154700000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 8
              },
              "output": {
                "n": "62226",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "8 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792154699999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 8
              },
              "output": {
                "n": "62225",
                "epochStart": "1792125900000"
              }
            },
            {
              "name": "8 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 8
              },
              "output": {
                "n": "62228",
                "epochStart": "1792146600000"
              }
            },
            {
              "name": "8 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792146600000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 8
              },
              "output": {
                "n": "62228",
                "epochStart": "1792146600000"
              }
            },
            {
              "name": "8 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792146599999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 8
              },
              "output": {
                "n": "62227",
                "epochStart": "1792117800000"
              }
            },
            {
              "name": "8 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 8
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "8 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 8
              },
              "output": {
                "n": "-1",
                "epochStart": "-28800000"
              }
            },
            {
              "name": "8 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 8
              },
              "output": {
                "n": "-5293",
                "epochStart": "-152398800000"
              }
            },
            {
              "name": "12 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 12
              },
              "output": {
                "n": "41484",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "12 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792148400000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 12
              },
              "output": {
                "n": "41484",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "12 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792148399999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 12
              },
              "output": {
                "n": "41483",
                "epochStart": "1792105200000"
              }
            },
            {
              "name": "12 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 12
              },
              "output": {
                "n": "41484",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "12 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792154700000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 12
              },
              "output": {
                "n": "41484",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "12 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792154699999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 12
              },
              "output": {
                "n": "41483",
                "epochStart": "1792111500000"
              }
            },
            {
              "name": "12 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 12
              },
              "output": {
                "n": "41485",
                "epochStart": "1792132200000"
              }
            },
            {
              "name": "12 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792132200000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 12
              },
              "output": {
                "n": "41485",
                "epochStart": "1792132200000"
              }
            },
            {
              "name": "12 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792132199999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 12
              },
              "output": {
                "n": "41484",
                "epochStart": "1792089000000"
              }
            },
            {
              "name": "12 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 12
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "12 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 12
              },
              "output": {
                "n": "-1",
                "epochStart": "-43200000"
              }
            },
            {
              "name": "12 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 12
              },
              "output": {
                "n": "-3529",
                "epochStart": "-152413200000"
              }
            },
            {
              "name": "24 h epochs, offset -300 start 06:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "24 h epochs, offset -300 start 06:00, on a boundary",
              "input": {
                "t": "1792148400000",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792148400000"
              }
            },
            {
              "name": "24 h epochs, offset -300 start 06:00, 1 ms before a boundary",
              "input": {
                "t": "1792148399999",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792062000000"
              }
            },
            {
              "name": "24 h epochs, offset 345 start 18:30, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "24 h epochs, offset 345 start 18:30, on a boundary",
              "input": {
                "t": "1792154700000",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792154700000"
              }
            },
            {
              "name": "24 h epochs, offset 345 start 18:30, 1 ms before a boundary",
              "input": {
                "t": "1792154699999",
                "utcOffsetMinutes": 345,
                "start": "18:30",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792068300000"
              }
            },
            {
              "name": "24 h epochs, offset 330 start 00:00, mid-epoch",
              "input": {
                "t": "1792163229123",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792089000000"
              }
            },
            {
              "name": "24 h epochs, offset 330 start 00:00, on a boundary",
              "input": {
                "t": "1792089000000",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "20742",
                "epochStart": "1792089000000"
              }
            },
            {
              "name": "24 h epochs, offset 330 start 00:00, 1 ms before a boundary",
              "input": {
                "t": "1792088999999",
                "utcOffsetMinutes": 330,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "20741",
                "epochStart": "1792002600000"
              }
            },
            {
              "name": "24 h epochs, t = 0, UTC+0 start 00:00",
              "input": {
                "t": "0",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "0",
                "epochStart": "0"
              }
            },
            {
              "name": "24 h epochs, t = -1, UTC+0 start 00:00",
              "input": {
                "t": "-1",
                "utcOffsetMinutes": 0,
                "start": "00:00",
                "epochHours": 24
              },
              "output": {
                "n": "-1",
                "epochStart": "-86400000"
              }
            },
            {
              "name": "24 h epochs, pre-1970, UTC-5 start 06:00",
              "input": {
                "t": "-152391232992",
                "utcOffsetMinutes": -300,
                "start": "06:00",
                "epochHours": 24
              },
              "output": {
                "n": "-1765",
                "epochStart": "-152456400000"
              }
            }
          ]
        }
        """.trimIndent() + "\n"

    /** The published copies by file name, for the in-sync test. */
    val files: Map<String, String> =
        mapOf(
            "epoch-seed.json" to epochSeed,
            "epoch-math.json" to epochMath,
            "key-order.json" to KeyOrderVectorFile.text,
            "lineup.json" to LineupVectorFile.text,
            "key-order-v2.json" to KeyOrderV2VectorFile.text,
            "lineup-v2.json" to LineupV2VectorFile.text,
            "key-order-v3.json" to KeyOrderV3VectorFile.text,
            "lineup-v3.json" to LineupV3VectorFile.text,
            "lineup-v5.json" to LineupV5VectorFile.text,
            "lineup-v6.json" to LineupV6VectorFile.text,
            "key-order-v6.json" to KeyOrderV6VectorFile.text,
            "key-order-v7.json" to KeyOrderV7VectorFile.text,
            "lineup-v7.json" to LineupV7VectorFile.text,
            "repair-tail-v7.json" to RepairTailV7VectorFile.text,
            "repair-tail-v6.json" to RepairTailV6VectorFile.text,
        )
}
