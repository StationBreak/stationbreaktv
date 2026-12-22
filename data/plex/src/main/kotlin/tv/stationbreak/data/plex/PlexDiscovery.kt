// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.data.net.AddressProbe

/**
 * A server of the account with the one connection that answered (ADR-0036 section 3). [info]'s id is the server's
 * `machineIdentifier`. [accessToken] is the server's own token: it may go to [address] and to no other host.
 * [relayed] says the connection is Plex's relay, so the UI can show "relayed". [toString] shows no token.
 */
internal class PlexChosenServer(
    val info: ServerInfo,
    val address: ServerAddress,
    val accessToken: AccessToken,
    val relayed: Boolean,
) {
    override fun toString(): String = "PlexChosenServer(***)"
}

/**
 * Account servers to reachable servers. The user token is used for one call, `resources`, over [tv] (bound to
 * clients.plex.tv); each connection is then probed with [probe], which sends no credential at all, and a connection
 * counts only if the server behind it repeats the `clientIdentifier` that `resources` gave and the probe ended at the
 * same address. So the server token is never sent anywhere here (the caller keeps it for [PlexChosenServer.address])
 * and the user token never reaches a server.
 *
 * Limit: `machineIdentifier` is public and unauthenticated. The check catches an address that leads to another
 * server, a redirect or a stale entry; it does not stop a host that copies the id. Over https the certificate does
 * that; on an acknowledged `http` LAN address nothing does, which is the cost of the user's acknowledgement
 * (ADR-0036, ADR-0005).
 *
 * At most [MAX_PROBES] connections are probed in one discovery, in order, so a long list of black-holed addresses
 * (a shared server's owner writes its list) costs a bounded time, not the whole list's.
 */
internal class PlexDiscovery(
    private val tv: PlexResourcesClient,
    private val probe: AddressProbe,
) {
    companion object {
        const val MAX_PROBES = 12
    }

    /**
     * Every server of the account that answered on some connection, in `resources` order. [cleartextAllowed] is the
     * user's acknowledgement per exact address (default: none, so only https is tried).
     */
    suspend fun discover(
        userToken: AccessToken,
        cleartextAllowed: (ServerAddress) -> Boolean = { false },
    ): ServerResult<List<PlexChosenServer>> =
        when (val listed = tv.resources(userToken)) {
            is ServerResult.Failure -> listed
            is ServerResult.Success -> ServerResult.Success(chooseAll(listed.value, cleartextAllowed))
        }

    private suspend fun chooseAll(
        servers: List<PlexServer>,
        cleartextAllowed: (ServerAddress) -> Boolean,
    ): List<PlexChosenServer> {
        var left = MAX_PROBES
        val chosen = mutableListOf<PlexChosenServer>()
        for (server in servers) {
            if (left <= 0) break
            val candidates = PlexResources.candidates(server, cleartextAllowed).take(left)
            val found =
                candidates.withIndex().firstNotNullOfOrNull { (index, connection) ->
                    reachable(server, connection, index)
                }
            left -= found?.second ?: candidates.size
            found?.first?.let(chosen::add)
        }
        return chosen
    }

    // The chosen server and how many probes it took (the 1-based index of the winning candidate).
    private suspend fun reachable(
        server: PlexServer,
        connection: PlexConnection,
        index: Int,
    ): Pair<PlexChosenServer, Int>? {
        val answered = (probe.probe(connection.address) as? ServerResult.Success)?.value
        // A redirect could end the probe at another address, and another server could answer here: neither is ours.
        return if (answered?.address == connection.address && answered.server.id == server.id) {
            val info = answered.server.copy(name = server.name)
            PlexChosenServer(info, connection.address, server.accessToken, connection.relay) to index + 1
        } else {
            null
        }
    }
}
