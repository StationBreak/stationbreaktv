// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.UserId

/**
 * A plex.tv PIN: the [id] to poll and the [code] to show. [token] is null until the user claims the PIN, then the user
 * token. [toString] shows neither the code nor the token.
 */
internal class PlexPin(
    val id: Long,
    val code: String,
    val token: AccessToken?,
) {
    override fun toString(): String = "PlexPin(***)"
}

/**
 * Doc-derived (developer.plex.tv, forums.plex.tv/t/authenticating-with-plex/609370; not seen on a real server): the
 * create answer is `{"id": 564964751, "code": "8lzjqnq8lye02n52jq3fqxf8e"}` and the poll answer adds `authToken`, null
 * until claimed. Other fields exist and are ignored. The code must be 1..32 characters and the token visible ASCII
 * (it rides in a header); anything else is refused.
 */
@Serializable
private class PlexPinDto(
    val id: Long,
    val code: String,
    val authToken: String? = null,
)

/**
 * The account in `GET /api/v2/user`. Seen on a real server (#1505, read-only): `id` is an integer; `uuid`,
 * `username` and `title` are strings. Only the id is read; the answer's other fields never leave the DTO.
 */
@Serializable
private class PlexAccountDto(
    val id: Long,
)

/** A token or other value that can ride in a header: printable ASCII, no space, not blank. */
internal fun isHeaderSafe(value: String): Boolean = value.isNotEmpty() && value.all { it in '!'..'~' }

internal object PlexWire {
    private val json = Json { ignoreUnknownKeys = true }

    private const val MAX_CODE = 32

    /** The plex.tv account id in a `user` answer (a positive integer), or a server error without the text. */
    fun parseAccountId(text: String): ServerResult<UserId> =
        try {
            val dto = json.decodeFromString<PlexAccountDto>(text)
            require(dto.id > 0)
            ServerResult.Success(PlexIds.user(dto.id.toString()))
        } catch (_: SerializationException) {
            ServerResult.Failure(MediaServerError.ServerError())
        } catch (_: IllegalArgumentException) {
            ServerResult.Failure(MediaServerError.ServerError())
        }

    /**
     * The PIN in a create or poll answer, or a server error (never echoing the text, which holds a code or token).
     * A poll passes the [expectedId] it asked for; an answer for another PIN is refused.
     */
    fun parsePin(
        text: String,
        expectedId: Long? = null,
    ): ServerResult<PlexPin> =
        try {
            val dto = json.decodeFromString<PlexPinDto>(text)
            require(dto.code.length in 1..MAX_CODE && (expectedId == null || dto.id == expectedId))
            require(dto.authToken?.let(::isHeaderSafe) != false)
            ServerResult.Success(PlexPin(dto.id, dto.code, dto.authToken?.let(::AccessToken)))
        } catch (_: SerializationException) {
            ServerResult.Failure(MediaServerError.ServerError())
        } catch (_: IllegalArgumentException) {
            // A blank or unsafe token, a bad code or a wrong id in an otherwise well-formed answer.
            ServerResult.Failure(MediaServerError.ServerError())
        }
}
