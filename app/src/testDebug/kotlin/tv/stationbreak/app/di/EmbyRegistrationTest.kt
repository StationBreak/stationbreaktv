// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.data.emby.EmbyMediaServer
import tv.stationbreak.data.jellyfin.JellyfinMediaServer
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.trust.PinRegistry

/** #43: the Emby spike adapter is registered only with the flag on; off, the maps hold Jellyfin alone. */
class EmbyRegistrationTest {
    private val identity = ClientIdentity("StationBreak", "TV", "0.0.1")
    private val emby = {
        EmbyMediaServer({ OkHttpClient() }, PinRegistry.NONE, identity, DeviceIdProvider { "d" }, AdapterLog.NONE)
    }
    private val notBuilt = { error("an adapter was built with its flag off") }
    private val jellyfin = JellyfinMediaServer(OkHttpClient(), identity, DeviceIdProvider { "d" }, AdapterLog.NONE)

    @Test
    fun withTheFlagOffOnlyJellyfinIsRegistered() {
        // No adapter is even built with its flag off.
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

    @Test
    fun withTheFlagOnEmbyIsRegisteredBesideJellyfin() {
        val servers =
            registeredServers(
                jellyfin = jellyfin,
                embyEnabled = true,
                emby = emby,
                plexEnabled = false,
                plex = { error("Plex flag is off") },
            )
        assertEquals(setOf(ServerKind.Jellyfin, ServerKind.Emby), servers.keys)
        assertTrue(servers.getValue(ServerKind.Emby) is EmbyMediaServer)
        val clients =
            registeredMediaClients(
                jellyfin,
                embyEnabled = true,
                emby = { emby() as EmbyMediaServer },
                plexEnabled = false,
                plex = notBuilt,
            )
        assertEquals(setOf(ServerKind.Jellyfin, ServerKind.Emby), clients.keys)
        assertTrue(clients.getValue(ServerKind.Emby) is EmbyMediaServer)
    }
}
