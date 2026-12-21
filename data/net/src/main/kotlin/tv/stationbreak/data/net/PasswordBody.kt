// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.nio.CharBuffer

/**
 * The `AuthenticateByName` body (`{"Username":..,"Pw":..}`, the shape Jellyfin and Emby both take), written straight
 * into a byte array so the caller can wipe the password. The password's escaper ([put]) is the one hand-written JSON
 * escaper in the app: kotlinx.serialization would copy the password into strings that can't be wiped. The username is
 * not secret and goes through kotlinx.serialization. An adapter calls this and never writes a second escaper (#822,
 * #1578; `PasswordBodyOnceTest` fails if one appears).
 */
object PasswordBody {
    private const val MAX_ESCAPE = 6
    private const val HEX = 16
    private const val UNICODE_DIGITS = 4
    private const val FIRST_PRINTABLE = ' '

    fun encode(
        username: String,
        password: CharArray,
    ): ByteArray = encode(username, password, null)

    // [scratch] sees the working buffer, which is all zeros again when this returns: a test keeps it to check the scrub.
    internal fun encode(
        username: String,
        password: CharArray,
        scratch: ((CharArray) -> Unit)?,
    ): ByteArray {
        val name = Json.encodeToString(JsonElement.serializer(), JsonPrimitive(username))
        val prefix = "{\"Username\":$name,\"Pw\":\""
        val suffix = "\"}"
        val buffer = CharArray(prefix.length + password.size * MAX_ESCAPE + suffix.length)
        scratch?.invoke(buffer)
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
