// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.details

import kotlinx.coroutines.CancellationException
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.UserItemState

/**
 * What the server holds for the signed-in user on one title: the resume point and the played flag, for the On Demand
 * title sheet (#1920). Read when the sheet opens, never cached: it changes as the viewer watches.
 */
class TitleStatusReader(
    private val server: MediaServer,
    private val sessions: SessionRepository,
) {
    /** The state of [id], or null when nobody is signed in or the server could not say. */
    @Suppress("TooGenericExceptionCaught") // The port does not throw for server problems; anything else is "unknown".
    suspend fun read(id: CanonicalId): UserItemState? {
        val session = sessions.current.value ?: return null
        return try {
            (server.userData(session, ItemId(id.value)) as? ServerResult.Success)?.value
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
