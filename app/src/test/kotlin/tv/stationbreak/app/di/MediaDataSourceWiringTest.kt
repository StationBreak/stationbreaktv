// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.Call
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.data.jellyfin.JellyfinMediaServer
import tv.stationbreak.data.net.AdapterLog
import java.util.Optional

/**
 * #214: the player's data source must be Media3's OkHttp source over the kind-routed media calls, with the Jellyfin
 * adapter's `mediaCallFactory` inside: the only thing that adds the `Authorization` header to stream requests and
 * strips `api_key`. A `DefaultHttpDataSource`, a bare `OkHttpClient` or a `DefaultDataSource` wrapper would each send
 * streams without the header (or open `file://`), and no other test would notice. Opening a `DataSpec` needs
 * `android.net.Uri`, so the factory's call factory is read by reflection instead.
 */
@UnstableApi
class MediaDataSourceWiringTest {
    private val identity = ClientIdentity("StationBreak", "TV", "0.0.1")
    private val server = JellyfinMediaServer(OkHttpClient(), identity, DeviceIdProvider { "d" }, AdapterLog.NONE)

    // No Emby or Plex adapters, as in the matrix and profile builds.
    private val noEmby = Optional.empty<EmbyAdapters>()
    private val noPlex = Optional.empty<PlexAdapters>()

    @Test
    fun theMediaDataSourceIsAnOkHttpSourceOverTheMediaCallFactory() {
        val sessions = SessionRepository(InMemorySecretStore(), server)
        val factory = PlayerModule.mediaDataSource(server, noEmby, noPlex, sessions)

        assertEquals(OkHttpDataSource.Factory::class.java, factory.javaClass)
        val field = OkHttpDataSource.Factory::class.java.declaredFields.single { it.type == Call.Factory::class.java }
        field.isAccessible = true
        val calls = field.get(factory)
        assertEquals("KindRoutedMediaCalls", calls.javaClass.simpleName)
    }

    /** The router would send Jellyfin streams with no token if its map lost Jellyfin or held another factory. */
    @Test
    fun theRouterHoldsTheJellyfinMediaCallFactoryAndACredentialFreeOne() {
        val sessions = SessionRepository(InMemorySecretStore(), server)
        val notRegistered = { null }
        val calls = PlayerModule.mediaCalls(server, notRegistered, { error("not registered") }, sessions)

        val factories = privateField(calls, "factories") as Map<*, *>
        assertEquals("MediaCallFactory", factories[ServerKind.Jellyfin]?.javaClass?.simpleName)
        assertEquals("MediaCallFactory", privateField(calls, "credentialFree")?.javaClass?.simpleName)
    }

    private fun privateField(
        owner: Any,
        name: String,
    ): Any? =
        owner.javaClass
            .getDeclaredField(name)
            .apply { isAccessible = true }
            .get(owner)
}
