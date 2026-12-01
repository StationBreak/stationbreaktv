// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.data.emby.EmbyMediaServer
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.BaseHttpClient
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.trust.PinRegistry
import javax.inject.Inject

/**
 * Builds the Emby spike adapter (#43) for [MediaServerModule.mediaServer], and only when the flag asks for it. The
 * graph names this class and `MediaServer`, never `EmbyMediaServer`, so the security test APKs, which compile the
 * app's Hilt graph, need no `:data:emby` on their classpath.
 */
internal class EmbyServerFactory
    @Inject
    constructor(
        @BaseHttpClient private val base: HttpClientSource,
        private val pins: PinRegistry,
        private val identity: ClientIdentity,
        private val deviceIds: DeviceIdProvider,
        private val log: AdapterLog,
    ) {
        fun create(): MediaServer = EmbyMediaServer(base, pins, identity, deviceIds, log)
    }
