// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken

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

/** A token or other value that can ride in a header: printable ASCII, no space, not blank. */
internal fun isHeaderSafe(value: String): Boolean = value.isNotEmpty() && value.all { it in '!'..'~' }

internal object PlexWire {
    private val json = Json { ignoreUnknownKeys = true }

    private const val MAX_CODE = 32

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
