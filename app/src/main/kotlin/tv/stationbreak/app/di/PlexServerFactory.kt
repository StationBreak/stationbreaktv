// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.data.plex.PlexMediaServer
import javax.inject.Inject

/**
 * Builds the Plex skeleton (#1492) for [MediaServerModule.mediaServer], and only when the flag asks for it. As with
 * [EmbyServerFactory], the graph names this class and `MediaServer`, never `PlexMediaServer`.
 */
internal class PlexServerFactory
    @Inject
    constructor() {
        fun create(): MediaServer = PlexMediaServer()
    }
