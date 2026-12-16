// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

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
 * Builds the Emby spike adapter (#43) for [MediaServerModule.mediaServer], and only when the flag asks for it. The
 * graph names this class and `MediaServer`, never `EmbyMediaServer`, so the security test APKs, which compile the
 * app's Hilt graph, need no `:data:emby` on their classpath.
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
    ) {
        // One adapter for the process: the server and the player's media client share the tokens it has bound.
        private val server by lazy { EmbyMediaServer(base, pins, identity, deviceIds, log) }

        fun create(): MediaServer = server

        /** The same adapter as the player's media client: its requests carry the session's token as a header. */
        fun mediaClient(): MediaClientSource = server
    }
