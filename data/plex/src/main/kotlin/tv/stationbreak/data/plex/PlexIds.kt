// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.NumericIds
import java.security.MessageDigest

/**
 * The server and account IDs the lineup accepts (32 lower-case hexadecimal characters, `LineupService.ownerOf`).
 * Plex's own are a 40-character `machineIdentifier` and a decimal plex.tv account number. Neither is sent back to a
 * server (the token record and the discovery check use the IDs only as names to compare), so the server's is a digest
 * of its machine identifier: the same server always gives the same ID, on every sign-in and restart. The account
 * number is mapped as every other number is ([NumericIds]), so it can be read back.
 */
internal object PlexIds {
    private const val BYTES = 16

    fun server(machineIdentifier: String): ServerId =
        ServerId(
            CanonicalId.parseOrNull(machineIdentifier)?.value
                ?: MessageDigest
                    .getInstance("SHA-256")
                    .digest(machineIdentifier.toByteArray(Charsets.UTF_8))
                    .copyOf(BYTES)
                    .joinToString("") { "%02x".format(it) },
        )

    fun user(accountId: String): UserId = UserId(NumericIds.fromWire(accountId).value)

    /** Whether a stored session's IDs are in the form this adapter makes now (an older build stored Plex's own). */
    fun isCanonical(
        server: ServerId,
        user: UserId,
    ): Boolean = listOf(server.value, user.value).all { CanonicalId.parseCanonicalOrNull(it) != null }
}
