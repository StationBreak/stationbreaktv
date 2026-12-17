// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import java.util.TreeMap

/** The most provider ids kept for one item or series. */
private const val PROVIDER_IDS_MAX = 8

/** The longest provider id key kept, in characters. */
private const val PROVIDER_ID_KEY_MAX = 32

/** The longest provider id value kept, in characters: a cut id could match the wrong title. */
private const val PROVIDER_ID_VALUE_MAX = 64

/** The providers a re-match trusts most: kept first when present, whatever else the server sends. */
private val PREFERRED_PROVIDERS = listOf("imdb", "tmdb", "tvdb")

private val PROVIDER_KEY = Regex("[a-z0-9._-]{1,$PROVIDER_ID_KEY_MAX}")

/** Printable ASCII (U+0021 to U+007E), no spaces, `;` or `=`, at most 64 characters: safe for `k=v;k=v` storage. */
private fun usableProviderId(value: String): Boolean =
    value.isNotBlank() &&
        value.length <= PROVIDER_ID_VALUE_MAX &&
        value.all { it in '!'..'~' && it != ';' && it != '=' }

/**
 * The one provider-id rule of every adapter: [raw] is the server's provider name and id pairs. Keys are lower-cased
 * and kept only if they match `[a-z0-9._-]{1,32}`. A value is kept only if it is not blank, at most 64 characters and
 * printable ASCII (U+0021 to U+007E), no spaces, `;` or `=`; an entry that fails either test is dropped, never cut
 * or repaired. At most eight are kept: `imdb`, `tmdb` and `tvdb` first when present, then the rest in key order. The
 * result is sorted by key, so the same ids always give the same map. Keys that differ only in case keep the value of
 * the one that sorts first as sent.
 */
fun cleanProviderIds(raw: Iterable<Pair<String, String>>): Map<String, String> {
    val usable = TreeMap<String, String>()
    for ((key, value) in raw.sortedBy { it.first }) {
        val name = key.lowercase()
        if (PROVIDER_KEY.matches(name) && usableProviderId(value)) usable.putIfAbsent(name, value)
    }
    val chosen = PREFERRED_PROVIDERS.filter { it in usable }.toMutableSet()
    for (name in usable.keys) {
        if (chosen.size == PROVIDER_IDS_MAX) break
        chosen.add(name)
    }
    return usable.filterKeys { it in chosen }
}
