// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed

/**
 * Builds [ChannelRules] from the JSON of a file of format [version]; a feature of version 2 or 3 is read only when the
 * file says that version or later.
 * Throws [InvalidRules] for a wrong shape; an unknown kind is recorded in [unsupported] and the rest of the file is
 * still checked.
 */
internal class RulesDecoder(
    private val version: Int,
) {
    val unsupported = UnsupportedKinds()
    private val sources = SourceDecoder(unsupported, version)
    private val filtersDecoder = FiltersDecoder(unsupported, version)
    private val modes =
        OrderingMode.entries.filter { (version >= 2 || it !in V2_MODES) && (version >= 3 || it !in V3_MODES) }

    fun rules(root: JsonObject): ChannelRules =
        ChannelRules(
            formatVersion = int(required(root, "formatVersion"), "formatVersion"),
            name = root["name"]?.let { name(it, "name", RulesLimits.MAX_NAME_CODE_POINTS) },
            seed = seed(root),
            sources = sources.list(required(root, "sources"), "sources", min = 1),
            exclusions = root["exclusions"]?.let { sources.list(it, "exclusions", min = 0) },
            maxRating = root["maxRating"]?.let { maxRating(it) },
            ordering = root["ordering"]?.let { ordering(it) },
            timing = TimingDecoder.timing(required(root, "timing")),
            filler = root["filler"]?.let { filler(it) },
            filters = if (version >= 2) root["filters"]?.let { filtersDecoder.filters(it) } else null,
            extras = extras(root, RulesVocabulary.topLevel(version)),
        )

    private fun seed(root: JsonObject): Seed {
        val text = (required(root, "seed") as? JsonPrimitive)?.takeIf { it.isString }?.content
        return text?.let { Seed.parseOrNull(it) }
            ?: invalid("seed must be a decimal string from 0 to 18446744073709551615, with no leading zeros")
    }

    private fun maxRating(element: JsonElement): String {
        val text = string(element, "maxRating")
        if (text !in RulesVocabulary.RATINGS) invalid("maxRating is not a rating on the ladder")
        return text
    }

    private fun ordering(element: JsonElement): Ordering? {
        val obj = element as? JsonObject ?: invalid("ordering must be an object")
        val text = string(required(obj, "mode", "ordering"), "ordering.mode")
        val mode = modes.firstOrNull { it.wireName == text }
        if (mode == null) unsupported.mark("ordering mode", text)
        val caps = if (version >= 2) obj["caps"]?.let { caps(it) } else null
        val gap = if (version >= 3) obj["repeatGapMinutes"]?.let { repeatGap(it) } else null
        val pair = if (version >= 3) obj["pairUpToMinutes"]?.let { pairUp(it) } else null
        return mode?.let { Ordering(it, caps, gap, pair, extras(obj, RulesVocabulary.ordering(version))) }
    }

    private fun repeatGap(element: JsonElement): Int =
        ranged(element, "ordering.repeatGapMinutes", 0, RulesVocabulary.MAX_REPEAT_GAP_MINUTES)

    private fun pairUp(element: JsonElement): Int =
        ranged(
            element,
            "ordering.pairUpToMinutes",
            RulesVocabulary.MIN_PAIR_UP_MINUTES,
            RulesVocabulary.MAX_PAIR_UP_MINUTES,
        )

    private fun caps(element: JsonElement): OrderingCaps {
        val obj = element as? JsonObject ?: invalid("ordering.caps must be an object")
        val range = OrderingCaps.RANGE
        return OrderingCaps(
            series = obj["series"]?.let { ranged(it, "ordering.caps.series", range.first, range.last) },
            film = obj["film"]?.let { ranged(it, "ordering.caps.film", range.first, range.last) },
            extras = extras(obj, RulesVocabulary.CAPS),
        )
    }

    private fun filler(element: JsonElement): Filler? {
        val obj = element as? JsonObject ?: invalid("filler must be an object")
        val text = string(required(obj, "mode", "filler"), "filler.mode")
        val mode = FillerMode.entries.firstOrNull { it.wireName == text }
        if (mode == null) unsupported.mark("filler mode", text)
        return mode?.let { build(it, obj) }
    }

    private fun build(
        mode: FillerMode,
        obj: JsonObject,
    ): Filler {
        val every = obj["every"]?.let { ranged(it, "filler.every", 1, RulesVocabulary.MAX_EVERY) }
        val source = obj["source"]?.let { sources.source(it, "filler.source", filler = true) }
        if (mode == FillerMode.BetweenEveryN && every == null) invalid("filler.every is required for betweenEveryN")
        val needsSource = version < FillerScheduling.FORMAT_VERSION
        val missingSource = needsSource && mode != FillerMode.None && source == null && unsupported.reason == null
        if (missingSource) invalid("filler.source is required for ${mode.wireName}")
        return Filler(mode, every, source, extras(obj, setOf("mode", "every", "source")))
    }

    private companion object {
        val V2_MODES = setOf(OrderingMode.Rotation, OrderingMode.InOrder)
        val V3_MODES = setOf(OrderingMode.Curated)
    }
}
