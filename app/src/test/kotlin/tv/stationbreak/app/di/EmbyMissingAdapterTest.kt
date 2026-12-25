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

/** #43, #1704: a flag on with no adapter bound (the unit-test graph) skips that kind; it must not throw. */
class EmbyMissingAdapterTest {
    private val identity = ClientIdentity("StationBreak", "TV", "0.0.1")
    private val jellyfin = JellyfinMediaServer(OkHttpClient(), identity, DeviceIdProvider { "d" }, AdapterLog.NONE)

    @Test
    fun flagsOnWithoutAnAdapterRegisterOnlyJellyfin() {
        val servers = registeredServers(jellyfin, true, { null }, plexEnabled = true, plex = { null })
        val clients = registeredMediaClients(jellyfin, true, { null }, plexEnabled = true, plex = { null })
        assertEquals(setOf(ServerKind.Jellyfin), servers.keys)
        assertEquals(setOf(ServerKind.Jellyfin), clients.keys)
    }
}
