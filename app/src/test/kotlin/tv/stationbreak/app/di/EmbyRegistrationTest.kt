// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.app.BuildConfig
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.data.emby.EmbyMediaClient
import tv.stationbreak.data.emby.EmbyMediaServer
import tv.stationbreak.data.jellyfin.JellyfinMediaServer
import tv.stationbreak.data.net.AdapterLog

/** #43: the Emby spike skeleton is registered only with the flag on; off, the maps hold Jellyfin alone. */
class EmbyRegistrationTest {
    private val identity = ClientIdentity("StationBreak", "TV", "0.0.1")
    private val jellyfin = JellyfinMediaServer(OkHttpClient(), identity, DeviceIdProvider { "d" }, AdapterLog.NONE)

    @Test
    fun theFlagIsOffInTheBuildsTestsRunAgainst() {
        assertEquals(false, BuildConfig.EMBY_ENABLED)
    }

    @Test
    fun withTheFlagOffOnlyJellyfinIsRegistered() {
        assertEquals(mapOf(ServerKind.Jellyfin to jellyfin), registeredServers(jellyfin, embyEnabled = false))
        assertEquals(
            setOf(ServerKind.Jellyfin),
            registeredMediaClients(jellyfin, { OkHttpClient() }, embyEnabled = false).keys,
        )
    }

    @Test
    fun withTheFlagOnEmbyIsRegisteredBesideJellyfin() {
        val servers = registeredServers(jellyfin, embyEnabled = true)
        assertEquals(setOf(ServerKind.Jellyfin, ServerKind.Emby), servers.keys)
        assertTrue(servers.getValue(ServerKind.Emby) is EmbyMediaServer)
        val clients = registeredMediaClients(jellyfin, { OkHttpClient() }, embyEnabled = true)
        assertEquals(setOf(ServerKind.Jellyfin, ServerKind.Emby), clients.keys)
        assertTrue(clients.getValue(ServerKind.Emby) is EmbyMediaClient)
    }
}
