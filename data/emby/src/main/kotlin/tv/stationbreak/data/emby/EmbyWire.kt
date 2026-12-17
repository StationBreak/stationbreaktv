// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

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

/** Decodes an answer, or says the server isn't speaking Emby's API. Never echoes the text. */
internal object EmbyWire {
    private val json = Json { ignoreUnknownKeys = true }

    /** Outgoing JSON. Null fields are omitted, so a stop report does not send the progress-only ones. */
    private val outgoing = Json { explicitNulls = false }

    fun <T> encode(
        serializer: KSerializer<T>,
        value: T,
    ): ByteArray = outgoing.encodeToString(serializer, value).toByteArray(Charsets.UTF_8)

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

/**
 * The `AuthenticateByName` answer: `User`, `AccessToken` and `ServerId` are in the docs as the result's fields
 * (the reference page shows them as arrays by a generator quirk; single objects, and `ServerId` being the
 * public info's id, are verified on Emby 4.10.3 and 4.11.0 by the contract suite). Holds a token: never printed.
 */
@Serializable
internal class EmbyAuthResultDto(
    @SerialName("User") val user: EmbyUserDto,
    @SerialName("AccessToken") val accessToken: String,
    @SerialName("ServerId") val serverId: String,
) {
    override fun toString(): String = "EmbyAuthResultDto(***)"
}

/**
 * The part of a `UserDto` the adapter reads (`Id`, `Policy.IsAdministrator`: in the docs; the sign-in answer is
 * verified by the contract suite).
 */
@Serializable
internal class EmbyUserDto(
    @SerialName("Id") val id: String,
    @SerialName("Policy") val policy: EmbyPolicyDto? = null,
)

@Serializable
internal class EmbyPolicyDto(
    @SerialName("IsAdministrator") val isAdministrator: Boolean = false,
)

/**
 * The `AuthenticateByName` body, written straight into a byte array so the caller can wipe the password. COPIED from
 * data:jellyfin's `PasswordBody` (#43, to dedupe later): the password's escaper ([put]) is the one hand-written JSON
 * escaper (kotlinx.serialization would copy the password into strings that can't be wiped). The body is
 * `{"Username":..,"Pw":..}`, the shape the docs give for Emby. The username is not secret and goes through
 * kotlinx.serialization.
 */
internal object EmbyPasswordBody {
    private const val MAX_ESCAPE = 6
    private const val HEX = 16
    private const val UNICODE_DIGITS = 4
    private const val FIRST_PRINTABLE = ' '

    fun encode(
        username: String,
        password: CharArray,
    ): ByteArray {
        val name = Json.encodeToString(JsonElement.serializer(), JsonPrimitive(username))
        val prefix = "{\"Username\":$name,\"Pw\":\""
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
