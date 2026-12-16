// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.BaseHttpClient
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.plex.PlexMediaServer
import javax.inject.Inject

/**
 * Builds the Plex adapter (#1492, #1494) for [MediaServerModule.mediaServer], only when the flag asks for it. As with
 * [EmbyServerFactory], the graph names this class and `MediaServer`, never `PlexMediaServer`.
 */
internal class PlexServerFactory
    @Inject
    constructor(
        @BaseHttpClient private val base: HttpClientSource,
        private val identity: ClientIdentity,
        private val deviceIds: DeviceIdProvider,
        private val log: AdapterLog,
    ) {
        fun create(): MediaServer = PlexMediaServer(base, identity, deviceIds, log)
    }
