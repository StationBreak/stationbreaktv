// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.overrides

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride

/**
 * The stored text of one household's overrides (#991): JSON with a version, and a row per title, `{"id", "kind"}` where
 * the kind is `hide` (with `"explicit": true` when the title was marked explicit before) or, with a `band`,
 * `place`. The ID is an item or series ID and nothing else is in it: no title, no name. A reader that finds anything it
 * did not write gets [Decoded.Foreign] for the whole file, and a file of a
 * newer version is [Decoded.Newer] (not ours to replace). A row it cannot read (a missing or unknown kind or band, a
 * field of the wrong type, a missing ID or one that is not canonical) is dropped alone, and a key it does not know is
 * ignored, so a later version can add one.
 */
internal object HouseholdOverrideCodec {
    private const val VERSION = 1
    private const val HIDE = "hide"
    private const val PLACE = "place"
    private const val VERSION_KEY = "version"
    private const val ENTRIES_KEY = "entries"

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class Row(
        val id: String? = null,
        val kind: String? = null,
        val band: String? = null,
        val explicit: Boolean? = null,
    )

    /** What [decode] made of a stored text. */
    sealed interface Decoded {
        class Readable(
            val list: HouseholdOverrideList,
        ) : Decoded

        /** A document of a version after this build's: a downgrade, which must be left as it is. */
        data object Newer : Decoded

        /** Not a document this reader wrote (torn, empty, an older shape), so nothing in it can be recovered. */
        data object Foreign : Decoded
    }

    fun encode(list: HouseholdOverrideList): String =
        JsonObject(
            mapOf(
                VERSION_KEY to JsonPrimitive(VERSION),
                ENTRIES_KEY to JsonArray(list.entries.map { json.encodeToJsonElement(Row.serializer(), rowOf(it)) }),
            ),
        ).toString()

    fun decode(text: String): Decoded =
        try {
            val root = json.parseToJsonElement(text) as? JsonObject
            val version = (root?.get(VERSION_KEY) as? JsonPrimitive)?.takeUnless { it.isString }?.int
            val entries = root?.get(ENTRIES_KEY) ?: JsonArray(emptyList())
            when {
                version == null -> Decoded.Foreign
                version > VERSION -> Decoded.Newer
                version < VERSION || entries !is JsonArray -> Decoded.Foreign
                else -> Decoded.Readable(HouseholdOverrideList.of(entries.mapNotNull(::entryOf)))
            }
        } catch (_: SerializationException) {
            Decoded.Foreign
        } catch (_: IllegalArgumentException) {
            Decoded.Foreign
        }

    private fun rowOf(entry: OverrideEntry): Row =
        when (val override = entry.override) {
            TitleOverride.Hide -> Row(entry.id.value, HIDE)
            TitleOverride.HideMarkedExplicit -> Row(entry.id.value, HIDE, explicit = true)
            is TitleOverride.Place -> Row(entry.id.value, PLACE, override.placement.name)
        }

    private fun rowOrNull(element: JsonElement): Row? =
        try {
            json.decodeFromJsonElement(Row.serializer(), element)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun entryOf(element: JsonElement): OverrideEntry? {
        val row = rowOrNull(element) ?: return null
        val id = row.id?.let(CanonicalId::parseCanonicalOrNull)
        val override =
            when (row.kind) {
                HIDE -> if (row.explicit == true) TitleOverride.HideMarkedExplicit else TitleOverride.Hide
                PLACE -> HouseholdPlacement.entries.firstOrNull { it.name == row.band }?.let(TitleOverride::Place)
                else -> null
            }
        return if (id == null || override == null) null else OverrideEntry(id, override)
    }
}
