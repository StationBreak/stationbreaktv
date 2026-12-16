// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import java.nio.CharBuffer

internal object Wire {
    private val json = Json { ignoreUnknownKeys = true }

    /** Encodes a request body. Nothing in the bodies built from this holds a credential. */
    fun <T> encode(
        serializer: KSerializer<T>,
        value: T,
    ): ByteArray = json.encodeToString(serializer, value).toByteArray(Charsets.UTF_8)

    /** Decodes an answer, or says the server isn't speaking Jellyfin's API. Never echoes the text. */
    fun <T> parse(
        text: String,
        serializer: KSerializer<T>,
    ): ServerResult<T> =
        try {
            ServerResult.Success(json.decodeFromString(serializer, text))
        } catch (_: SerializationException) {
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        } catch (_: IllegalArgumentException) {
            // A blank ID or token in an otherwise well-formed answer.
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        }
}

// These hold a token or a secret: never printed.
@Serializable
internal class AuthResultDto(
    @SerialName("User") val user: UserDto,
    @SerialName("AccessToken") val accessToken: String,
    @SerialName("ServerId") val serverId: String,
) {
    override fun toString(): String = "AuthResultDto(***)"
}

@Serializable
internal class UserDto(
    @SerialName("Id") val id: String,
    @SerialName("Policy") val policy: PolicyDto? = null,
)

@Serializable
internal class PolicyDto(
    @SerialName("IsAdministrator") val isAdministrator: Boolean = false,
)

@Serializable
internal class InitiateDto(
    @SerialName("Secret") val secret: String,
    @SerialName("Code") val code: String,
) {
    override fun toString(): String = "InitiateDto(***)"
}

@Serializable
internal class PollDto(
    @SerialName("Authenticated") val authenticated: Boolean = false,
)

// The media surface (Unit 3). Deliberately small and lenient: only the fields the port needs, every other field and
// every value a newer server invents is ignored, so one odd item can't fail a page (the 10.11 decoding failure,
// ADR-0006). Types are read as text, not as the SDK's enums, so an unknown one is an unknown value and never a
// missing one.

@Serializable
internal class ViewsDto(
    @SerialName("Items") val items: List<ViewDto> = emptyList(),
)

/** An answer read only for the IDs in it (the existence check of `GET /Items?ids=`). */
@Serializable
internal class IdsDto(
    @SerialName("Items") val items: List<IdDto> = emptyList(),
)

@Serializable
internal class IdDto(
    @SerialName("Id") val id: String,
)

@Serializable
internal class ViewDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String = "",
    @SerialName("CollectionType") val collectionType: String? = null,
)

@Serializable
internal class ItemsDto(
    @SerialName("Items") val items: List<ItemDto> = emptyList(),
    // Null when the server sent none. The old `items` call reads that as 0; the cache calls fail a first page
    // that has none, because 0 would look like an empty library.
    @SerialName("TotalRecordCount") val totalRecordCount: Int? = null,
    @SerialName("StartIndex") val startIndex: Int = 0,
)

/**
 * One item of a page. Decoding is deliberately strict about types: a field that is present but the wrong type (a
 * year that is text, say) fails the whole page as `NotAMediaServer`, because `coerceInputValues` would turn it into a
 * silent default and the cache would hold a wrong value. Missing, null and unknown fields are fine. A server that
 * sends one malformed item therefore fails its page every time; the sync (Unit 3) retries and then narrows the page
 * to find it, rather than guessing here.
 */
@Serializable
@Suppress("LongParameterList") // One property per wire field.
internal class ItemDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String = "",
    @SerialName("Type") val type: String = "",
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("ParentId") val parentId: String? = null,
    // Dates stay text here and are read leniently in the mapper, so an odd one is absent, not a failed page.
    @SerialName("DateCreated") val dateCreated: String? = null,
    @SerialName("PremiereDate") val premiereDate: String? = null,
    @SerialName("ProductionYear") val productionYear: Int? = null,
    @SerialName("OfficialRating") val officialRating: String? = null,
    @SerialName("Genres") val genres: List<String>? = null,
    @SerialName("Tags") val tags: List<String>? = null,
    @SerialName("Studios") val studios: List<StudioDto?>? = null,
    @SerialName("ProviderIds") val providerIds: JsonElement? = null,
    @SerialName("SeriesId") val seriesId: String? = null,
    @SerialName("SeasonId") val seasonId: String? = null,
    // Sent on an episode without being asked for, like SeriesId and SeasonId (not in ITEM_FIELDS).
    @SerialName("SeriesName") val seriesName: String? = null,
    @SerialName("ParentIndexNumber") val seasonNumber: Int? = null,
    @SerialName("IndexNumber") val episodeNumber: Int? = null,
)

/** A page of series: only what `SeriesInfo` holds is read, so no other field can fail the page. */
@Serializable
internal class SeriesItemsDto(
    @SerialName("Items") val items: List<SeriesDto> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int? = null,
    @SerialName("StartIndex") val startIndex: Int = 0,
)

@Serializable
@Suppress("LongParameterList") // One property per wire field.
internal class SeriesDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String = "",
    @SerialName("OfficialRating") val officialRating: String? = null,
    @SerialName("Genres") val genres: List<String>? = null,
    @SerialName("Tags") val tags: List<String>? = null,
    @SerialName("Studios") val studios: List<StudioDto?>? = null,
    @SerialName("ProviderIds") val providerIds: JsonElement? = null,
)

/** The kind of an item, read by the by-id series call to check that what came back is a series. */
@Serializable
internal class ItemTypeDto(
    @SerialName("Type") val type: String? = null,
)

/** One studio of an item or series: only the name is read. [studiosOf] drops a null studio or one with no name. */
@Serializable
internal class StudioDto(
    @SerialName("Name") val name: String? = null,
)

/** A page of BoxSets: only the ID and the name are read. */
@Serializable
internal class CollectionsDto(
    @SerialName("Items") val items: List<CollectionDto> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int? = null,
    @SerialName("StartIndex") val startIndex: Int = 0,
)

@Serializable
internal class CollectionDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String = "",
)

/** A page of a BoxSet's members: only the ID and the type are read, so no other field can fail the page. */
@Serializable
internal class CollectionMembersDto(
    @SerialName("Items") val items: List<CollectionMemberDto> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int? = null,
    @SerialName("StartIndex") val startIndex: Int = 0,
)

@Serializable
internal class CollectionMemberDto(
    @SerialName("Id") val id: String,
    @SerialName("Type") val type: String = "",
)

/** An ID-only listing: the answer carries more, but only the ID is read. */
@Serializable
internal class ItemIdsDto(
    @SerialName("Items") val items: List<ItemIdDto> = emptyList(),
    // Null when the server sent none. The old `items` call reads that as 0; the cache calls fail a first page
    // that has none, because 0 would look like an empty library.
    @SerialName("TotalRecordCount") val totalRecordCount: Int? = null,
    @SerialName("StartIndex") val startIndex: Int = 0,
)

@Serializable
internal class ItemIdDto(
    @SerialName("Id") val id: String,
)

/**
 * The body of `Sessions/Playing`, `/Progress` and `/Stopped`. `IsPaused`, `PlayMethod` and `CanSeek` are left out of
 * the last; `Failed` is sent only by it.
 */
@Suppress("LongParameterList") // One property per wire field.
@Serializable
internal class PlaybackReportDto(
    @SerialName("ItemId") val itemId: String,
    @SerialName("MediaSourceId") val mediaSourceId: String,
    @SerialName("PositionTicks") val positionTicks: Long,
    @SerialName("PlaySessionId") val playSessionId: String? = null,
    @SerialName("IsPaused") val isPaused: Boolean? = null,
    @SerialName("PlayMethod") val playMethod: String? = null,
    @SerialName("CanSeek") val canSeek: Boolean? = null,
    @SerialName("Failed") val failed: Boolean? = null,
)

/** The part of `UserItems/{id}/UserData` the app reads. */
@Serializable
internal class UserDataDto(
    @SerialName("PlaybackPositionTicks") val playbackPositionTicks: Long = 0,
    @SerialName("Played") val played: Boolean = false,
)

/**
 * The `AuthenticateByName` body, written straight into a byte array so the caller can wipe the password. The password's
 * escaper ([put]) is the one hand-written JSON escaper in the app: kotlinx.serialization would copy the password into
 * strings that can't be wiped. The username is not secret and goes through kotlinx.serialization.
 */
internal object PasswordBody {
    private const val MAX_ESCAPE = 6
    private const val HEX = 16
    private const val UNICODE_DIGITS = 4
    private const val FIRST_PRINTABLE = ' '

    fun encode(
        username: String,
        password: CharArray,
    ): ByteArray {
        val prefix = "{\"Username\":${Json.encodeToString(JsonElement.serializer(), JsonPrimitive(username))},\"Pw\":\""
        val suffix = "\"}"
        val buffer = CharArray(prefix.length + password.size * MAX_ESCAPE + suffix.length)
        try {
            var n = 0
            for (c in prefix) buffer[n++] = c
            for (c in password) n = put(buffer, n, c)
            for (c in suffix) buffer[n++] = c
            val encoded = Charsets.UTF_8.encode(CharBuffer.wrap(buffer, 0, n))
            val out = ByteArray(encoded.remaining())
            encoded.get(out)
            if (encoded.hasArray()) encoded.array().fill(0)
            return out
        } finally {
            buffer.fill('\u0000')
        }
    }

    private fun put(
        buffer: CharArray,
        at: Int,
        c: Char,
    ): Int {
        var n = at
        when {
            c == '"' -> {
                buffer[n++] = '\\'
                buffer[n++] = '"'
            }

            c == '\\' -> {
                buffer[n++] = '\\'
                buffer[n++] = '\\'
            }

            c < FIRST_PRINTABLE -> {
                for (u in "\\u" + c.code.toString(HEX).padStart(UNICODE_DIGITS, '0')) buffer[n++] = u
            }

            else -> {
                buffer[n++] = c
            }
        }
        return n
    }
}
