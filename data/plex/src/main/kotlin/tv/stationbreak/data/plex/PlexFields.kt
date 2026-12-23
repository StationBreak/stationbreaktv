// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.cleanStudioName
import tv.stationbreak.data.net.NumericIds
import tv.stationbreak.data.net.ProviderIds
import java.time.DateTimeException
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

// Readers of one Plex field by name and type: a missing or wrong-typed field is null or empty, never a failure.

private const val FIRST_SECOND = -62_135_596_800L
private const val LAST_SECOND = 253_402_300_799L
private const val ID_MAX = 64
private const val DATE_LENGTH = 10
private const val TAGS_MAX = 64

/** The longest genre or label kept, in characters; a longer one is dropped whole, never cut. */
private const val TAG_MAX = 256
private const val STUDIO_NAME_MAX = 256

// A `ratingKey` is a decimal string, a number is read as its text; the lineup gets it in canonical form.
// One the domain model refuses is no id.
internal fun itemId(element: JsonElement?): ItemId? {
    val primitive = (element as? JsonPrimitive)?.takeIf { it.isString || it.longOrNull != null } ?: return null
    return primitive.content.takeIf { it.length <= ID_MAX }?.let {
        try {
            NumericIds.fromWire(it)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

/** The ID as the server wrote it (see [NumericIds]): what goes in a path or a query. */
internal val ItemId.wire: String get() = NumericIds.toWire(this)

/** A server's own identifier (`clientIdentifier`, `machineIdentifier`): printable, no space, at most [ID_MAX]. */
internal fun identifier(element: JsonElement?): String? {
    val id = text(element)
    return id?.takeIf { it.length <= ID_MAX && isHeaderSafe(it) }
}

internal fun text(element: JsonElement?): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

// A number sent as text ("1999") is read as a number; a boolean, an array or an object is absent.
internal fun number(element: JsonElement?): Long? = (element as? JsonPrimitive)?.longOrNull

/** A number that fits an Int; a hostile 4294967297 is no number, not a wrapped 1. */
internal fun int(element: JsonElement?): Int? = number(element)?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()

/** Milliseconds; missing, zero or negative is no runtime. */
internal fun duration(ms: Long): Duration? = ms.milliseconds.takeIf { ms > 0 }

// Seconds outside years 1 to 9999 are no date (the instant type would clamp them, which would be a lie).
internal fun instant(seconds: Long): Instant? {
    if (seconds !in FIRST_SECOND..LAST_SECOND) return null
    return Instant.fromEpochSeconds(seconds)
}

internal fun date(text: String): String? =
    try {
        LocalDate.parse(text.take(DATE_LENGTH)).toString()
    } catch (_: DateTimeException) {
        null
    }

internal fun tags(element: JsonElement?): List<String> =
    (element as? JsonArray)
        .orEmpty()
        .mapNotNull { text((it as? JsonObject)?.get("tag")) }
        .filter { it.isNotBlank() && it.length <= TAG_MAX }
        .take(TAGS_MAX)

/** The studio is one plain string, cleaned as the other adapters clean a studio name. */
internal fun studio(raw: String): String? {
    if (raw.length > STUDIO_NAME_MAX) return null
    return cleanStudioName(raw).takeIf { it.isNotEmpty() }
}

// `tmdb://123` is provider `tmdb`, id `123`; the shared rule (`ProviderIds`) drops what it will not store.
internal fun providerIds(element: JsonElement?): Map<String, String> {
    val pairs =
        (element as? JsonArray).orEmpty().mapNotNull { guid ->
            val id = text((guid as? JsonObject)?.get("id")) ?: return@mapNotNull null
            if ("://" in id) id.substringBefore("://") to id.substringAfter("://") else null
        }
    return ProviderIds.of(JsonObject(pairs.associate { (provider, id) -> provider to JsonPrimitive(id) }))
}
