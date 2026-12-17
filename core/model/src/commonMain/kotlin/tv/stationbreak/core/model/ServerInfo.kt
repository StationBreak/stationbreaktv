// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model

import kotlinx.serialization.Serializable

/**
 * Which kind of media server an adapter talks to. Stored with the record and the session, so a token goes to its
 * own adapter.
 */
@Serializable
enum class ServerKind { Jellyfin, Emby, Plex }

/** What a media server says about itself. */
@Serializable
data class ServerInfo(
    val name: String,
    val id: ServerId,
    val version: ServerVersion,
    val kind: ServerKind = ServerKind.Jellyfin,
)
