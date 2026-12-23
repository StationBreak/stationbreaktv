// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings

import tv.stationbreak.core.domain.LibraryAccount
import java.security.MessageDigest

private const val BYTE_MASK = 0xff
private val HEX = Array(256) { (if (it < 16) "0" else "") + it.toString(16) }

/** The file name of [account]'s file in a per-account store: the SHA-256 of `server/user`, so no ID is in a path. */
internal fun accountFileName(account: LibraryAccount): String {
    val key = "${account.server.value}/${account.user.value}"
    val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { HEX[it.toInt() and BYTE_MASK] }
}
