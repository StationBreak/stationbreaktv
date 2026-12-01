// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import okhttp3.Call
import okhttp3.Request
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session

/**
 * The player's one [Call.Factory]: every request goes to the factory of the adapter registered for the current
 * session's [ServerKind] (the same rule as `MediaServerRouter`).
 *
 * Each adapter's factory is built once, over a session view that shows it only sessions of its own kind. So a token
 * can reach an adapter's factory only if that adapter issued the session's kind, and never another's.
 *
 * A request with no session, or with a session whose kind has no registered source, goes to the [sessionless] kind's
 * factory, which is given no session at all: it sends the request without credentials (the adapters' rule for a `null`
 * session). It never carries the unregistered session's token and never reaches the adapter registered for another
 * kind with it. Nothing here reads, logs or stores a URL, host or token.
 */
class KindRoutedMediaCalls(
    sources: Map<ServerKind, MediaClientSource>,
    sessionless: ServerKind,
    private val currentSession: () -> Session?,
) : Call.Factory {
    private val factories =
        sources.mapValues { (kind, source) ->
            source.mediaCallFactory { currentSession()?.takeIf { it.server.kind == kind } }
        }
    private val credentialFree =
        requireNotNull(sources[sessionless]) { "no media client for the sessionless kind" }
            .mediaCallFactory { null }

    override fun newCall(request: Request): Call {
        val kind = currentSession()?.server?.kind
        return (factories[kind] ?: credentialFree).newCall(request)
    }
}
