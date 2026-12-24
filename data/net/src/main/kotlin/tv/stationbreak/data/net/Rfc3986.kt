// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

/**
 * Percent-encodes a value as UTF-8, leaving only the RFC 3986 unreserved characters. The media servers' credential
 * headers use it, so a value can't add a field, close its quotes or carry a control character.
 */
object Rfc3986 {
    private const val BYTE_MASK = 0xFF
    private const val NIBBLE = 4
    private const val NIBBLE_MASK = 0xF
    private const val HEX = "0123456789ABCDEF"
    private val UNRESERVED = ('A'..'Z') + ('a'..'z') + ('0'..'9') + listOf('-', '.', '_', '~')

    fun encode(value: String): String =
        buildString {
            for (byte in value.toByteArray(Charsets.UTF_8)) {
                val c = byte.toInt() and BYTE_MASK
                if (c.toChar() in UNRESERVED) {
                    append(c.toChar())
                } else {
                    append('%').append(HEX[c shr NIBBLE]).append(HEX[c and NIBBLE_MASK])
                }
            }
        }
}
