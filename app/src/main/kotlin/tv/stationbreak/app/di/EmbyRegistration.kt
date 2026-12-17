// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.data.net.MediaClientSource

/**
 * The adapters the router knows (#43). Jellyfin always; the Emby spike adapter (built by [emby], only when asked) only
 * when [embyEnabled] (`BuildConfig.EMBY_ENABLED`, off unless a debug build is made with `-Pstationbreak.emby=true`);
 * the Plex skeleton (#1492, built by [plex]) only when [plexEnabled] (`BuildConfig.PLEX_ENABLED`,
 * `-Pstationbreak.plex=true`). With both off the map is exactly Jellyfin's, as before the spikes.
 */
internal fun registeredServers(
    jellyfin: MediaServer,
    embyEnabled: Boolean,
    emby: () -> MediaServer,
    plexEnabled: Boolean,
    plex: () -> MediaServer,
): Map<ServerKind, MediaServer> =
    buildMap {
        put(ServerKind.Jellyfin, jellyfin)
        if (embyEnabled) put(ServerKind.Emby, emby())
        if (plexEnabled) put(ServerKind.Plex, plex())
    }

/** The media clients the player's call factory routes to: the same rule as [registeredServers]. */
internal fun registeredMediaClients(
    jellyfin: MediaClientSource,
    embyEnabled: Boolean,
    emby: () -> MediaClientSource,
    plexEnabled: Boolean,
    plex: () -> MediaClientSource,
): Map<ServerKind, MediaClientSource> =
    buildMap {
        put(ServerKind.Jellyfin, jellyfin)
        if (embyEnabled) put(ServerKind.Emby, emby())
        if (plexEnabled) put(ServerKind.Plex, plex())
    }
