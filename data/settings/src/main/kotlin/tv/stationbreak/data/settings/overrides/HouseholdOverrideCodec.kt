// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.overrides

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride

/**
 * The stored text of one household's overrides (#991): JSON with a version, and a row per title, `{"id", "kind"}` where
 * the kind is `hide` or, with a `band`, `place`. The ID is an item or series ID and nothing else is in it: no title, no
 * name. A reader that finds anything it did not write gets null for the whole file; a row it cannot read (a missing or
 * unknown kind or band, a missing ID or one that is not canonical) is dropped alone, and a key it does not know is
 * ignored, so a later version can add one.
 */
internal object HouseholdOverrideCodec {
    private const val VERSION = 1
    private const val HIDE = "hide"
    private const val PLACE = "place"

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class Row(
        val id: String? = null,
        val kind: String? = null,
        val band: String? = null,
    )

    @Serializable
    private class Document(
        @SerialName("version") val version: Int,
        val entries: List<Row> = emptyList(),
    )

    fun encode(list: HouseholdOverrideList): String =
        json.encodeToString(Document.serializer(), Document(VERSION, list.entries.map(::rowOf)))

    /** The list in [text], or null when it is not a document this reader understands. */
    fun decode(text: String): HouseholdOverrideList? =
        try {
            val document = json.decodeFromString(Document.serializer(), text)
            if (document.version == VERSION) HouseholdOverrideList.of(document.entries.mapNotNull(::entryOf)) else null
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun rowOf(entry: OverrideEntry): Row =
        when (val override = entry.override) {
            TitleOverride.Hide -> Row(entry.id.value, HIDE)
            is TitleOverride.Place -> Row(entry.id.value, PLACE, override.placement.name)
        }

    private fun entryOf(row: Row): OverrideEntry? {
        val id = row.id?.let(CanonicalId::parseCanonicalOrNull)
        val override =
            when (row.kind) {
                HIDE -> TitleOverride.Hide
                PLACE -> HouseholdPlacement.entries.firstOrNull { it.name == row.band }?.let(TitleOverride::Place)
                else -> null
            }
        return if (id == null || override == null) null else OverrideEntry(id, override)
    }
}
