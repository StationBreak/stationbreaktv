// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.domain.SecretStoreResult
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.data.jellyfin.JellyfinMediaServer
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.plex.PlexMediaClient
import tv.stationbreak.data.plex.PlexMediaServer

/** #1492: the Plex skeleton is registered only with its flag on; off, the maps hold Jellyfin alone. */
class PlexRegistrationTest {
    private val identity = ClientIdentity("StationBreak", "TV", "0.0.1")
    private val jellyfin = JellyfinMediaServer(OkHttpClient(), identity, DeviceIdProvider { "d" }, AdapterLog.NONE)

    /** Handed to every adapter slot whose flag is off: building it fails the test. */
    private val notBuilt = { error("an adapter was built with its flag off") }

    @Test
    fun withTheFlagOffOnlyJellyfinIsRegistered() {
        assertEquals(
            mapOf(ServerKind.Jellyfin to jellyfin),
            registeredServers(
                jellyfin = jellyfin,
                embyEnabled = false,
                emby = notBuilt,
                plexEnabled = false,
                plex = notBuilt,
            ),
        )
        assertEquals(
            setOf(ServerKind.Jellyfin),
            registeredMediaClients(
                jellyfin,
                embyEnabled = false,
                emby = notBuilt,
                plexEnabled = false,
                plex = notBuilt,
            ).keys,
        )
    }

    private val noSecrets =
        object : SecretStore {
            override suspend fun save(
                key: String,
                value: String,
            ) = SecretStoreResult.Failure

            override suspend fun load(key: String) = SecretStoreResult.Failure

            override suspend fun clear(key: String) = SecretStoreResult.Failure
        }

    private fun plexServer(): MediaServer {
        val ids = DeviceIdProvider { "d" }
        return PlexMediaServer({ OkHttpClient() }, identity, ids, AdapterLog.NONE, noSecrets)
    }

    @Test
    fun withTheFlagOnPlexIsRegisteredBesideJellyfin() {
        val servers =
            registeredServers(
                jellyfin = jellyfin,
                embyEnabled = false,
                emby = notBuilt,
                plexEnabled = true,
                plex = { plexServer() },
            )
        assertEquals(setOf(ServerKind.Jellyfin, ServerKind.Plex), servers.keys)
        assertTrue(servers.getValue(ServerKind.Plex) is PlexMediaServer)
        val clients =
            registeredMediaClients(
                jellyfin,
                embyEnabled = false,
                emby = notBuilt,
                plexEnabled = true,
                plex = { PlexMediaClient { OkHttpClient() } },
            )
        assertEquals(setOf(ServerKind.Jellyfin, ServerKind.Plex), clients.keys)
        assertTrue(clients.getValue(ServerKind.Plex) is PlexMediaClient)
    }
}
