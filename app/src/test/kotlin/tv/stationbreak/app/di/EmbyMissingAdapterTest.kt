// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.data.jellyfin.JellyfinMediaServer
import tv.stationbreak.data.net.AdapterLog

/** #43: the Emby flag on with no Emby binding (a matrix or profile build) skips Emby; it must not throw. */
class EmbyMissingAdapterTest {
    private val identity = ClientIdentity("StationBreak", "TV", "0.0.1")
    private val jellyfin = JellyfinMediaServer(OkHttpClient(), identity, DeviceIdProvider { "d" }, AdapterLog.NONE)

    @Test
    fun flagOnWithoutAnAdapterRegistersOnlyJellyfin() {
        val plexOff = { error("Plex is off") }
        val servers = registeredServers(jellyfin, true, { null }, plexEnabled = false, plex = plexOff)
        val clients = registeredMediaClients(jellyfin, true, { null }, plexEnabled = false, plex = plexOff)
        assertEquals(setOf(ServerKind.Jellyfin), servers.keys)
        assertEquals(setOf(ServerKind.Jellyfin), clients.keys)
    }
}
