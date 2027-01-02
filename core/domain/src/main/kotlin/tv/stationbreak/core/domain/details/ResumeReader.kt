// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.details

import kotlinx.coroutines.CancellationException
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.ResumePoint

/**
 * The titles the signed-in user has started and not finished, for On Demand's Continue watching row and the progress
 * on its cards. Read when On Demand opens, never cached: it changes as the viewer watches.
 */
class ResumeReader(
    private val server: MediaServer,
    private val sessions: SessionRepository,
) {
    /** Up to [limit] titles, the one watched last first; none when nobody is signed in or the server could not say. */
    @Suppress("TooGenericExceptionCaught") // The port does not throw for server problems; anything else is "none".
    suspend fun read(limit: Int = LIMIT): List<ResumePoint> {
        val session = sessions.current.value ?: return emptyList()
        return try {
            (server.resumePoints(session, limit) as? ServerResult.Success)?.value.orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val LIMIT = 40
    }
}
