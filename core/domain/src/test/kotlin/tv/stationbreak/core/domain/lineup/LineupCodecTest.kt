// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.ViewerChoice
import tv.stationbreak.core.rules.RulesLimits
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LineupCodecTest {
    private val full: Lineup =
        lineupOf(
            starter("toons", 10, ChannelState.On, rules("Toons", Source.Genre("Animation"), maxRating = "G")),
            leftovers("kids-odds-and-ends", 99, "PG"),
            starter("laughs", 110, ChannelState.Shelf, rules("Laughs", Source.Genre("Comedy")))
                .copy(numberOverride = 111, nameOverride = "Our laughs"),
            leftovers("odds-and-ends", 199, null),
            channel(
                "starter:whodunit",
                210,
                ChannelState.UserHidden,
                ChannelSource.Starter(
                    "whodunit",
                    edited = true,
                    rules = rules("Whodunit", Source.Genre("Crime"), exclusions = listOf(Source.Tag("gore"))),
                ),
                onSinceMs = 5L,
            ),
            channel("custom-1", 600, ChannelState.On, ChannelSource.Custom(rules("Mine", Source.Tag("mine")))),
            starter("rockets", null, ChannelState.Shelf, rules("Rockets", Source.Genre("Science Fiction"))),
            offset = -300,
        )

    private fun decode(text: String) = LineupCodec.decode(text.encodeToByteArray())

    private fun tree(lineup: Lineup = full): JsonObject {
        val text = LineupCodec.encode(lineup).decodeToString()
        return Json.parseToJsonElement(text).jsonObject
    }

    private fun JsonObject.with(
        key: String,
        value: JsonElement,
    ) = JsonObject(this + (key to value))

    private fun JsonObject.channels() = getValue("channels").jsonArray.map { it.jsonObject }

    // The file with channel [index] replaced by [change] of it.
    private fun JsonObject.withChannel(
        index: Int,
        change: (JsonObject) -> JsonObject,
    ): JsonObject = with("channels", JsonArray(channels().mapIndexed { i, c -> if (i == index) change(c) else c }))

    private fun JsonObject.source() = getValue("source").jsonObject

    @Test
    fun roundTrip() {
        assertEquals(LineupCodec.Decoded.Loaded(full), LineupCodec.decode(LineupCodec.encode(full)))
    }

    private val meta =
        RefreshMeta(
            plannedGeneration = 7L,
            collectionPassActedOn = 1_760_000_000_000L,
            plannedLibraries = listOf("a", "b"),
        )

    @Test
    fun theRefreshersMetaRoundTrips() {
        assertEquals(LineupCodec.Decoded.Loaded(full, meta), LineupCodec.decode(LineupCodec.encode(full, meta)))
        val written =
            Json
                .parseToJsonElement(LineupCodec.encode(full, meta).decodeToString())
                .jsonObject
                .getValue("meta")
                .jsonObject
        assertEquals(JsonPrimitive(7L), written["plannedGeneration"])
        assertEquals(JsonPrimitive(1_760_000_000_000L), written["collectionPassActedOn"])
        assertEquals(listOf("a", "b"), written.getValue("plannedLibraries").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun anEmptyMetaIsNotWrittenAtAll() {
        assertEquals(null, tree()["meta"])
    }

    @Test
    fun aVersionOneFileWithoutMetaStillLoadsWithAnEmptyMeta() {
        // What a debug install already holds: the same version, written before meta was added.
        val old = JsonObject(tree() - "meta")
        val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(old.toString()))
        assertEquals(RefreshMeta(), loaded.meta)
        assertEquals(full, loaded.lineup)
    }

    @Test
    fun metaIsAKnownKeyAndAnythingUnknownAroundOrInsideItIsUnreadable() {
        val known = tree().with("meta", JsonObject(mapOf("plannedGeneration" to JsonPrimitive(5L))))
        assertIs<LineupCodec.Decoded.Loaded>(decode(known.toString()))
        val unknownInside = mapOf("plannedGeneration" to JsonPrimitive(5L), "x" to JsonPrimitive(1))
        val insideIt = tree().with("meta", JsonObject(unknownInside))
        assertEquals(LineupCodec.Decoded.Unreadable, decode(insideIt.toString()))
        val beside = known.with("anotherNewField", JsonPrimitive(true))
        assertEquals(LineupCodec.Decoded.Unreadable, decode(beside.toString()))
        val wrongType = tree().with("meta", JsonObject(mapOf("collectionPassActedOn" to JsonPrimitive("yesterday"))))
        assertEquals(LineupCodec.Decoded.Unreadable, decode(wrongType.toString()))
    }

    @Test
    fun unfinalisedEmptyLineupRoundTrips() {
        val empty = Lineup(SERVER, USER, 1, 60, finalised = false, channels = emptyList())
        assertEquals(LineupCodec.Decoded.Loaded(empty), LineupCodec.decode(LineupCodec.encode(empty)))
    }

    @Test
    fun theFileSaysVersionOne() {
        assertEquals(JsonPrimitive(3), tree()["version"])
    }

    @Test
    fun newerVersionDecodesAsNewerVersion() {
        assertEquals(
            LineupCodec.Decoded.NewerVersion(LineupCodec.VERSION + 1),
            decode("""{"version":${LineupCodec.VERSION + 1},"anything":["new"]}"""),
        )
        // A newer file is newer even when the rest is not what this version expects.
        assertEquals(LineupCodec.Decoded.NewerVersion(LineupCodec.VERSION + 1), decode("""{"version":10}"""))
        assertEquals(
            LineupCodec.Decoded.NewerVersion(Int.MAX_VALUE),
            decode("""{"version":99999999999999999999999}"""),
        )
    }

    @Test
    fun badVersionsAreUnreadable() {
        val texts = listOf("""{"version":0}""", """{"version":-1}""", """{"version":"1"}""", """{"version":1.5}""")
        assertEquals(LineupCodec.Decoded.Unreadable, decode("{}"))
        for (text in texts) {
            assertEquals(LineupCodec.Decoded.Unreadable, decode(text), text)
        }
    }

    @Test
    fun whatIsNotALineupIsUnreadable() {
        for (text in listOf("", "not json", "[1]", "null", """{"version":1}""")) {
            assertEquals(LineupCodec.Decoded.Unreadable, decode(text), text)
        }
        val notUtf8 = byteArrayOf(0x7b, 0xff.toByte(), 0x7d)
        assertEquals(LineupCodec.Decoded.Unreadable, LineupCodec.decode(notUtf8))
    }

    @Test
    fun unknownKeyAtSameVersionIsUnreadableNotDropped() {
        val files =
            listOf(
                tree().with("newField", JsonPrimitive(true)),
                tree().withChannel(0) { it.with("favourite", JsonPrimitive(true)) },
                tree().withChannel(0) { it.with("source", it.source().with("pinned", JsonPrimitive(true))) },
                tree().withChannel(0) { it.with("state", JsonPrimitive("archived")) },
                tree().withChannel(0) { it.with("source", it.source().with("kind", JsonPrimitive("seasonal"))) },
            )
        for (file in files) assertEquals(LineupCodec.Decoded.Unreadable, decode(file.toString()), file.toString())
    }

    @Test
    fun aMissingFieldIsUnreadable() {
        val noNumber = tree().withChannel(0) { JsonObject(it - "numberOverride") }
        assertEquals(LineupCodec.Decoded.Unreadable, decode(noNumber.toString()))
        val noOffset = JsonObject(tree() - "utcOffsetMinutes")
        assertEquals(LineupCodec.Decoded.Unreadable, decode(noOffset.toString()))
    }

    @Test
    fun brokenLineupInvariantsAreUnreadable() {
        // Two channels at 10.
        val duplicate = tree().withChannel(1) { it.with("defaultNumber", JsonPrimitive(10)) }
        assertEquals(LineupCodec.Decoded.Unreadable, decode(duplicate.toString()))
        val badServer = tree().with("serverId", JsonPrimitive("../x"))
        assertEquals(LineupCodec.Decoded.Unreadable, decode(badServer.toString()))
        val badOffset = tree().with("utcOffsetMinutes", JsonPrimitive(7))
        assertEquals(LineupCodec.Decoded.Unreadable, decode(badOffset.toString()))
    }

    @Test
    fun oneBadChannelKeepsTheRest() {
        val file =
            tree()
                // A rules file this app cannot read: its channel is kept, unusable, at its number and state.
                .withChannel(0) { it.with("source", it.source().with("rules", JsonPrimitive(NOT_RULES))) }
                // A leftovers ceiling that is not on the ladder.
                .withChannel(1) { it.with("source", it.source().with("maxRating", JsonPrimitive("PG-14"))) }
                // A source that is not an object at all.
                .withChannel(5) { it.with("source", JsonPrimitive(42)) }
        val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
        assertEquals(full.channels.size, loaded.channels.size)
        val byId = loaded.channels.associateBy { it.id.value }
        val bad = setOf("starter:toons", "leftovers:kids-odds-and-ends", "custom-1")
        for (unusable in bad) {
            val channel = byId.getValue(unusable)
            assertIs<ChannelSource.Unusable>(channel.source, unusable)
            val before = full.channels.first { it.id.value == unusable }
            assertEquals(before.copy(source = channel.source), channel, "everything but the source is kept")
        }
        for (kept in full.channels.filter { it.id.value !in bad }) {
            assertEquals(kept, byId.getValue(kept.id.value))
        }
    }

    // A source that is [levels] arrays deep.
    private fun nested(levels: Int): JsonElement =
        (1 until levels).fold<Int, JsonElement>(JsonArray(emptyList())) { inner, _ -> JsonArray(listOf(inner)) }

    @Test
    fun aSourceNestedPastThirtyTwoLevelsIsUnusableAndNotKept() {
        val file = tree().withChannel(0) { it.with("source", nested(33)) }
        val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
        val source = assertIs<ChannelSource.Unusable>(loaded.channels[0].source)
        assertEquals("null", source.rawJson, "too deep to keep or re-encode")
        assertEquals(full.channels.size, loaded.channels.size)
    }

    @Test
    fun aSourceNestedThirtyTwoLevelsIsStillKeptVerbatim() {
        val file = tree().withChannel(0) { it.with("source", nested(32)) }
        val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
        val source = assertIs<ChannelSource.Unusable>(loaded.channels[0].source)
        assertEquals(nested(32).toString(), source.rawJson)
    }

    @Test
    fun absurdNestingIsUnreadableNotAThrow() {
        val deep = "[".repeat(200_000)
        assertEquals(LineupCodec.Decoded.Unreadable, decode(deep))
        val inChannel = """{"version":1,"channels":""" + deep
        assertEquals(LineupCodec.Decoded.Unreadable, decode(inChannel))
    }

    @Test
    fun rulesThatNeedANewerAppAreUnusableNotUnreadable() {
        val newer = """{"formatVersion":7,"seed":"1","sources":[{"type":"genre","name":"Comedy"}]}"""
        val file = tree().withChannel(0) { it.with("source", it.source().with("rules", JsonPrimitive(newer))) }
        val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
        assertIs<ChannelSource.Unusable>(loaded.channels[0].source)
    }

    private fun customWith(rulesText: String) =
        tree().withChannel(0) {
            it.with("source", JsonObject(mapOf("kind" to JsonPrimitive("custom"), "rules" to JsonPrimitive(rulesText))))
        }

    private val version2Head = """{"formatVersion":2,"seed":"1","sources":[{"type":"genre","name":"Comedy"}]"""

    @Test
    fun rulesThatUseAVersion2FeatureAreUsableAndRoundTrip() {
        val utc = """"timing":{"broadcastDay":{"utcOffsetMinutes":0}}"""
        val texts =
            listOf(
                """$version2Head,"ordering":{"mode":"rotation"},"timing":{"broadcastDay":{"utcOffsetMinutes":0}}}""",
                """$version2Head,"filters":{},"timing":{"broadcastDay":{"utcOffsetMinutes":0}}}""",
                """{"formatVersion":2,"seed":"1","sources":[{"type":"item","id":"${"a".repeat(32)}"}],$utc}""",
                """$version2Head,"ordering":{"mode":"shuffle","caps":{"series":2}},$utc}""",
                """$version2Head,"ordering":{"mode":"inOrder"},$utc}""",
                """$version2Head,"filters":{"genres":["Drama"],"years":{"from":1990,"to":1999},""" +
                    """"runtime":{"minMinutes":60,"maxMinutes":180},"kind":"movie"},$utc}""",
                """$version2Head,"exclusions":[{"type":"item","id":"${"b".repeat(32)}"}],$utc}""",
                """$version2Head,"ordering":{"mode":"rotation","caps":{"series":2,"film":4}},$utc}""",
            )
        for (text in texts) {
            val first = assertIs<LineupCodec.Decoded.Loaded>(decode(customWith(text).toString())).lineup
            val source = assertIs<ChannelSource.Custom>(first.channels[0].source, text)
            assertEquals(2, source.rules.formatVersion, text)
            val second = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(LineupCodec.encode(first))).lineup
            assertEquals(first, second, text)
        }
    }

    @Test
    fun aStarterChannelThatNeedsVersion2IsUsable() {
        val text = """$version2Head,"ordering":{"mode":"inOrder"},"timing":{"broadcastDay":{"utcOffsetMinutes":0}}}"""
        val file = tree().withChannel(0) { it.with("source", it.source().with("rules", JsonPrimitive(text))) }
        val first = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
        assertIs<ChannelSource.Starter>(first.channels[0].source)
    }

    private val version3Text =
        """{"formatVersion":3,"seed":"1",""" +
            """"sources":[{"type":"studio","name":"Studio A"},{"type":"genre","name":"Comedy"}],""" +
            """"ordering":{"mode":"curated","repeatGapMinutes":120},"filters":{"tags":["tag a"]},""" +
            """"timing":{"broadcastDay":{"utcOffsetMinutes":0}}}"""

    @Test
    fun aStarterWithV3RulesIsUsable() {
        // Before the format 4 gate (ADR-0026) the rules come out as written; past it, these (a studio source) say 4.
        val file = tree().withChannel(0) { it.with("source", it.source().with("rules", JsonPrimitive(version3Text))) }
        val first = loadedBeforeTheGate(file.toString().encodeToByteArray())
        val source = assertIs<ChannelSource.Starter>(first.channels[0].source)
        assertEquals(3, source.rules.formatVersion)
        assertEquals(first, loadedBeforeTheGate(LineupCodec.encode(first)))
        val custom = loadedBeforeTheGate(customWith(version3Text).toString().encodeToByteArray())
        assertEquals(3, assertIs<ChannelSource.Custom>(custom.channels[0].source).rules.formatVersion)
        val upgraded = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
        assertEquals(4, assertIs<ChannelSource.Starter>(upgraded.channels[0].source).rules.formatVersion)
    }

    private fun loadedBeforeTheGate(bytes: ByteArray) =
        assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed = false)).lineup

    @Test
    fun aFourthToNinthVersionRulesFileIsUsableAndATenthStaysUnusable() {
        for (version in listOf(4, 5, 6, 7, 8, 9)) {
            val text = version3Text.replace("\"formatVersion\":3", "\"formatVersion\":$version")
            val file = tree().withChannel(0) { it.with("source", it.source().with("rules", JsonPrimitive(text))) }
            val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
            assertEquals(version, assertIs<ChannelSource.Starter>(loaded.channels[0].source).rules.formatVersion)
        }
        val tenth = version3Text.replace("\"formatVersion\":3", "\"formatVersion\":10")
        val newer = tree().withChannel(0) { it.with("source", it.source().with("rules", JsonPrimitive(tenth))) }
        val stays = assertIs<LineupCodec.Decoded.Loaded>(decode(newer.toString())).lineup
        assertIs<ChannelSource.Unusable>(stays.channels[0].source)
    }

    // The path an older build takes with rules one version past what it reads (a build that reads 4, given 5): a
    // stored starter and custom channel with such rules are kept as unusable, with their ID, numbers, name and state,
    // and the file comes back byte for byte.
    @Test
    fun aChannelWithNewerRulesIsKeptAsUnusableAndRoundTripsByteForByte() {
        val next = RulesLimits.SUPPORTED_FORMAT_VERSION + 1
        val stored =
            lineupOf(
                starter("laughs", 110, ChannelState.UserHidden, rules("Laughs", Source.Genre("Comedy")))
                    .copy(numberOverride = 111, nameOverride = "Our laughs"),
                channel("custom-1", 600, ChannelState.On, ChannelSource.Custom(rules("Mine", Source.Tag("mine"))))
                    .copy(numberOverride = 601, nameOverride = "My channel"),
            )
        val current = LineupCodec.encode(stored).decodeToString()
        // The rules are held as JSON strings, written by the rules codec: `\"formatVersion\": 1`.
        val one = "\\\"formatVersion\\\": 1,"
        assertEquals(2, current.split(one).size - 1, "the starter's and the custom channel's rules say 1")
        val fixture = current.replace(one, "\\\"formatVersion\\\": $next,")
        val bytes = fixture.encodeToByteArray()

        val loaded = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes)).lineup
        assertEquals(stored.channels.size, loaded.channels.size)
        for ((was, now) in stored.channels.zip(loaded.channels)) {
            assertIs<ChannelSource.Unusable>(now.source, was.id.toString())
            assertEquals(was.copy(source = now.source), now, "everything but the source is kept")
        }
        assertEquals(fixture, LineupCodec.encode(loaded).decodeToString(), "byte for byte")
    }

    @Test
    fun aVersion2FileWithNoVersion2FeatureStaysUsable() {
        val text = """$version2Head,"timing":{"broadcastDay":{"utcOffsetMinutes":0}}}"""
        val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(customWith(text).toString())).lineup
        assertIs<ChannelSource.Custom>(loaded.channels[0].source)
    }

    @Test
    fun unusableRoundTripsVerbatim() {
        // Odd spacing, a duplicate key and a newer format: the rules text must come back exactly as it was.
        val rulesText = "{ \"formatVersion\" : 4,\n  \"x\": [1,  2], \"x\": \"é\" }"
        val file =
            tree().withChannel(0) {
                val source = it.source().with("rules", JsonPrimitive(rulesText)).with("edited", JsonPrimitive(false))
                it.with("source", source)
            }
        val first = assertIs<LineupCodec.Decoded.Loaded>(decode(file.toString())).lineup
        val raw = assertIs<ChannelSource.Unusable>(first.channels[0].source).rawJson

        val again = LineupCodec.encode(first)
        val second = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(again)).lineup
        assertEquals(raw, assertIs<ChannelSource.Unusable>(second.channels[0].source).rawJson)
        assertTrue(again.decodeToString().contains(raw), "the raw JSON is written as it is held")
        val written =
            Json
                .parseToJsonElement(again.decodeToString())
                .jsonObject
                .channels()[0]
                .source()
        assertEquals(rulesText, written.getValue("rules").jsonPrimitive.content, "the rules text is byte for byte")
        assertEquals(first, second)
    }

    @Test
    fun aVersionOneFileReadsWithNoExtrasBoundary() {
        val meta = RefreshMeta(plannedGeneration = 4L, collectionPassActedOn = 5L, plannedLibraries = listOf("a"))
        val text = LineupCodec.encode(full, meta).decodeToString()
        val one = text.replace("\"version\":3", "\"version\":1")
        assertTrue(one != text, "the fixture is a version-1 file")

        val loaded = assertIs<LineupCodec.Decoded.Loaded>(decode(one))

        // An older file has no viewer choices: they are inferred from the state and the overrides.
        val inferred =
            full.copy(
                viewerChoicesKnown = false,
                channels =
                    full.channels.map {
                        val chosen =
                            it.state == ChannelState.UserHidden || it.numberOverride != null || it.nameOverride != null
                        it.copy(viewerChoice = if (chosen) ViewerChoice.Touched else ViewerChoice.None)
                    },
            )
        assertEquals(inferred, loaded.lineup)
        assertEquals(meta, loaded.meta)
        assertEquals(null, loaded.meta.extrasFromMs)
        assertEquals(1, loaded.fileVersion)
        val current = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(LineupCodec.encode(full)))
        assertEquals(LineupCodec.BASE_VERSION, current.fileVersion)
    }

    @Test
    fun aVersionOneFileWithAnExtrasBoundaryIsUnreadable() {
        val text = LineupCodec.encode(full, RefreshMeta(extrasFromMs = 5L)).decodeToString()

        assertEquals(LineupCodec.Decoded.Unreadable, decode(text.replace("\"version\":3", "\"version\":1")))
    }

    @Test
    fun extrasFromRoundTrips() {
        for (boundary in listOf(Long.MIN_VALUE, 0L, 1_792_000_000_000L)) {
            val meta = RefreshMeta(plannedGeneration = 1L, extrasFromMs = boundary)

            val back = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(LineupCodec.encode(full, meta)))

            assertEquals(boundary, back.meta.extrasFromMs)
        }
        val only = RefreshMeta(extrasFromMs = Long.MIN_VALUE)
        val back = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(LineupCodec.encode(full, only)))
        assertEquals(only, back.meta)
    }

    private companion object {
        const val NOT_RULES = """{"formatVersion":1}"""
    }
}
