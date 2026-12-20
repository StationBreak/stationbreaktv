// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.TreeMap

/** The provider ids an item or series keeps, read from a server's `ProviderIds` object (Jellyfin and Emby alike). */
object ProviderIds {
    /** The most provider ids kept for one item or series. */
    const val MAX = 8

    /** The longest provider id value kept, in characters: a cut id could match the wrong title. */
    private const val VALUE_MAX = 64

    /** The longest provider id key kept, in characters. */
    private const val KEY_MAX = 32

    /** The providers a re-match trusts most: kept first when present, whatever else the server sends. */
    private val preferred = listOf("imdb", "tmdb", "tvdb")

    private val keyPattern = Regex("[a-z0-9._-]{1,$KEY_MAX}")

    /**
     * The provider ids of [raw] (the server's `ProviderIds` object: provider name to id). Keys are lower-cased and
     * kept only if they match `[a-z0-9._-]{1,32}`. A value is kept only if it is text, not blank, at most 64
     * characters and printable ASCII (U+0021 to U+007E), no spaces, `;` or `=`; an entry that fails either test is
     * dropped, never cut or repaired. At most eight are kept: `imdb`, `tmdb` and `tvdb` first when present, then the
     * rest in key order. The result is sorted by key, so the same ids always give the same map. Keys that differ only
     * in case keep the value of the one that sorts first as sent. Anything but an object gives an empty map: an odd
     * answer must not fail a page.
     */
    fun of(raw: JsonElement?): Map<String, String> {
        val entries = (raw as? JsonObject) ?: return emptyMap()
        val usable = TreeMap<String, String>()
        for ((key, element) in entries.entries.sortedBy { it.key }) {
            val value = (element as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
            val name = key.lowercase()
            if (value != null && keyPattern.matches(name) && usableValue(value)) usable.putIfAbsent(name, value)
        }
        val chosen = preferred.filter { it in usable }.toMutableSet()
        for (name in usable.keys) {
            if (chosen.size == MAX) break
            chosen.add(name)
        }
        return usable.filterKeys { it in chosen }
    }

    // Safe for `k=v;k=v` storage.
    private fun usableValue(value: String): Boolean =
        value.isNotBlank() && value.length <= VALUE_MAX && value.all { it in '!'..'~' && it != ';' && it != '=' }
}
