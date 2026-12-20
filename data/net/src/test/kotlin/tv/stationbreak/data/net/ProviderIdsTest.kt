// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one provider-id reader both adapters use (it was a copy in each, #1515). */
class ProviderIdsTest {
    private fun read(text: String) = ProviderIds.of(Json.parseToJsonElement(text))

    @Test
    fun keepsUsableEntriesSortedByLowerCasedKey() {
        assertEquals(mapOf("imdb" to "tt1", "tmdb" to "22"), read("""{"Tmdb":"22","Imdb":"tt1"}"""))
    }

    @Test
    fun dropsBadKeysAndValuesWithoutRepairingThem() {
        val text = """{"ok":"a","bad key":"b","semi":"a;b","eq":"a=b","blank":" ","num":1,"long":"${"x".repeat(65)}"}"""
        assertEquals(mapOf("ok" to "a"), read(text))
    }

    @Test
    fun keepsAtMostEightWithTheTrustedProvidersFirst() {
        val others = (1..9).joinToString(",") { "\"a$it\":\"v$it\"" }
        val kept = read("""{$others,"tvdb":"9"}""")
        assertEquals(ProviderIds.MAX, kept.size)
        assertEquals(true, "tvdb" in kept)
    }

    @Test
    fun anythingButAnObjectIsEmpty() {
        assertEquals(emptyMap(), ProviderIds.of(null))
        assertEquals(emptyMap(), read("[1,2]"))
    }
}
