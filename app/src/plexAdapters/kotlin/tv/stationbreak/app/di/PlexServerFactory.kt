// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.BaseHttpClient
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.MediaClientSource
import tv.stationbreak.data.plex.PlexMediaServer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds the Plex adapter (#1492, #1494) for [MediaServerModule.mediaServer]. It exists only in the debug, benchmark
 * and release builds, where the [PlexAdapters] binding below makes it available; the graph in `src/main` names
 * [PlexAdapters] and `MediaServer`, never `PlexMediaServer`, so the other variants and the security test APKs need
 * no `:data:plex` on their classpath.
 */
@Singleton
internal class PlexServerFactory
    @Inject
    constructor(
        @BaseHttpClient private val base: HttpClientSource,
        private val identity: ClientIdentity,
        private val deviceIds: DeviceIdProvider,
        private val log: AdapterLog,
        private val secrets: SecretStore,
    ) : PlexAdapters {
        // One adapter for the process: the server and the player's media client share the tokens it has bound.
        private val server by lazy { PlexMediaServer(base, identity, deviceIds, log, secrets) }

        override fun server(): MediaServer = server

        /** The same adapter as the player's media client: its requests carry the session's token as a header. */
        override fun mediaClient(): MediaClientSource = server
    }

/** Supplies the optional [PlexAdapters] binding in the debug, benchmark and release builds. */
@Module
@InstallIn(SingletonComponent::class)
internal interface PlexServerFactoryModule {
    @Binds
    fun adapters(factory: PlexServerFactory): PlexAdapters
}
