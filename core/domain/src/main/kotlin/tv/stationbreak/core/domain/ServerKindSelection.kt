// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tv.stationbreak.core.model.ServerKind

/**
 * The kind of server the calls made before a session exists (discover, connect, trust, sign-in, Quick Connect) go to.
 * In memory only, and Jellyfin until something sets it; a call that carries a session or stored session uses that
 * one's kind instead (see [MediaServerRouter]). [changes] lets a screen follow it, to say Emby when it is Emby.
 */
class ServerKindSelection {
    private val current = MutableStateFlow(ServerKind.Jellyfin)

    var kind: ServerKind
        get() = current.value
        set(value) {
            current.value = value
        }

    val changes: StateFlow<ServerKind> = current.asStateFlow()
}
