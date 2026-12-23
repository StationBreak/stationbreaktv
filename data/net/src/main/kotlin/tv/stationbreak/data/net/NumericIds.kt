// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import tv.stationbreak.core.model.ItemId

/**
 * Emby and Plex hand out item, library and account IDs as decimal numbers (`"147"`). The rules format, the lineup and
 * the cache take only a 32-character hexadecimal [tv.stationbreak.core.model.CanonicalId] and drop everything else
 * (ScheduleInputs), so such a library gave no channels. An adapter therefore hands out every ID in the canonical form
 * and turns it back into the server's own number on each request.
 *
 * The form is 16 zeros, then the number as 16 lower-case hexadecimal digits (`"147"` is `...0000000000000093`). It is
 * reversible, the same number always gives the same ID, and it needs no stored table. An ID that is not a plain decimal
 * number (a GUID some Emby builds use) is passed through as the server wrote it, and [toWire] leaves anything that is
 * not in this form as it is. A GUID that began with sixteen zeros would be read as a number: that is a chance of one in
 * 2^64 on a server that mixes both kinds, and the lookup would then fail as not found.
 */
object NumericIds {
    private const val PAD = "0000000000000000"
    private const val HEX_DIGITS = 16
    private const val HEX_RADIX = 16
    private const val MAX_DECIMAL_DIGITS = 19

    /** The ID as the lineup sees it: [wire] as a canonical ID when it is a plain decimal number, else [wire]. */
    fun fromWire(wire: String): ItemId {
        val number = wire.takeIf(::isPlainDecimal)?.toLongOrNull() ?: return ItemId(wire)
        return ItemId(PAD + number.toString(HEX_RADIX).padStart(HEX_DIGITS, '0'))
    }

    /** The ID as the server wrote it: the number behind a canonical ID made by [fromWire], else the ID unchanged. */
    fun toWire(id: ItemId): String {
        val text = id.value
        val digits = text.takeIf { it.length == PAD.length + HEX_DIGITS && it.startsWith(PAD) }?.substring(PAD.length)
        val number = digits?.takeIf { d -> d.all { it in '0'..'9' || it in 'a'..'f' } }?.toLongOrNull(HEX_RADIX)
        return number?.takeIf { it >= 0 }?.toString() ?: text
    }

    // No sign, no leading zero (so "007" stays what the server wrote), and a length that cannot overflow a Long.
    private fun isPlainDecimal(text: String): Boolean =
        text.length in 1..MAX_DECIMAL_DIGITS && text.all { it in '0'..'9' } && (text == "0" || text[0] != '0')
}
