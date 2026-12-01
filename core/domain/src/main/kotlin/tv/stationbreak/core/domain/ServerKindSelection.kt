// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import tv.stationbreak.core.model.ServerKind

/**
 * The kind of server the calls made before a session exists (discover, connect, trust, sign-in, Quick Connect) go to.
 * In memory only, and Jellyfin until something sets it; a call that carries a session or stored session uses that
 * one's kind instead (see [MediaServerRouter]).
 */
class ServerKindSelection {
    @Volatile
    var kind: ServerKind = ServerKind.Jellyfin
}
