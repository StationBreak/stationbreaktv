// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.data.emby.EmbyMediaServer
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.BaseHttpClient
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.MediaClientSource
import tv.stationbreak.data.net.trust.PinRegistry
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds the Emby adapter (#43) for [MediaServerModule.mediaServer]. It exists only in the debug, benchmark and
 * release builds, where the [EmbyAdapters] binding below makes it available; the graph in `src/main` names
 * [EmbyAdapters] and `MediaServer`, never `EmbyMediaServer`, so the matrix and profile build types need no
 * `:data:emby` on their classpath.
 */
@Singleton
internal class EmbyServerFactory
    @Inject
    constructor(
        @BaseHttpClient private val base: HttpClientSource,
        private val pins: PinRegistry,
        private val identity: ClientIdentity,
        private val deviceIds: DeviceIdProvider,
        private val log: AdapterLog,
    ) : EmbyAdapters {
        // One adapter for the process: the server and the player's media client share the tokens it has bound.
        private val server by lazy { EmbyMediaServer(base, pins, identity, deviceIds, log) }

        override fun server(): MediaServer = server

        /** The same adapter as the player's media client: its requests carry the session's token as a header. */
        override fun mediaClient(): MediaClientSource = server
    }

/** Supplies the optional [EmbyAdapters] binding in the debug, benchmark and release builds. */
@Module
@InstallIn(SingletonComponent::class)
internal interface EmbyServerFactoryModule {
    @Binds
    fun adapters(factory: EmbyServerFactory): EmbyAdapters
}
