// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.logName
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** How long the PIN link waits: one poll every [interval] (the docs' rate) until the port's [total] has passed. */
internal data class PlexPinLimits(
    val interval: Duration = 1.seconds,
    val total: Duration = 5.minutes,
)

/**
 * The plex.tv PIN link as the port's Quick Connect flow (ADR-0036 section 2) and `resume`. Until server discovery (a
 * later issue) a fresh session is the account's: [UserId] and [ServerId] are the fixed plex.tv names below, the
 * address is plex.tv (a resumed session keeps what was stored), and the token is the **user** token. The PIN code is
 * shown (it is what the user types at plex.tv/link); the poll's token is in no state, error or log line but the
 * final [Session].
 */
internal class PlexSignIn(
    private val tv: PlexTvClient,
    private val limits: PlexPinLimits,
    private val log: AdapterLog,
) {
    fun run(): Flow<QuickConnectState> =
        flow {
            val terminal =
                when (val created = tv.createPin()) {
                    is ServerResult.Failure -> {
                        QuickConnectState.Failed(created.error)
                    }

                    is ServerResult.Success -> {
                        emit(QuickConnectState.CodeIssued(created.value.code))
                        poll(created.value.id) { emit(it) }
                    }
                }
            log.log("quickConnect ended: ${terminal.javaClass.logName()}")
            emit(terminal)
        }

    // Past the limit, or when plex.tv forgot the PIN, the user's code is dead. A PIN has no "denied" state. If the
    // last poll before the limit failed (offline, 5xx), the screen says so ([QuickConnectState.Failed]), not "expired".
    private suspend fun poll(
        id: Long,
        emit: suspend (QuickConnectState) -> Unit,
    ): QuickConnectState {
        var lastError: MediaServerError? = null
        return withTimeoutOrNull(limits.total) {
            var waiting = false
            var outcome: QuickConnectState? = null
            while (outcome == null) {
                delay(limits.interval)
                when (val answer = tv.pollPin(id)) {
                    is ServerResult.Success -> {
                        lastError = null
                        outcome = answer.value.token?.let { QuickConnectState.SignedIn(sessionFor(it)) }
                    }

                    is ServerResult.Failure -> {
                        lastError = answer.error
                        if (answer.error is MediaServerError.NotFound) outcome = QuickConnectState.Expired
                    }
                }
                // Not claimed yet, or a poll that failed in a way that may pass: keep waiting up to the limit.
                if (outcome == null && !waiting) {
                    waiting = true
                    emit(QuickConnectState.Waiting)
                }
            }
            outcome
        } ?: lastError?.let(QuickConnectState::Failed) ?: QuickConnectState.Expired
    }

    /** A stored user token is kept unless plex.tv says it is dead; no answer ([PlexTokenCheck.Unknown]) is not that. */
    suspend fun resume(stored: StoredSession): ServerResult<Session> =
        when (tv.checkUserToken(stored.token)) {
            PlexTokenCheck.Valid -> {
                ServerResult.Success(sessionFor(stored.token, stored.userId, stored.serverId, stored.address))
            }

            PlexTokenCheck.Invalid -> {
                ServerResult.Failure(MediaServerError.SessionExpired())
            }

            // Not SessionExpired or ServerMismatch: those are the only errors that clear a stored session.
            PlexTokenCheck.Unknown -> {
                ServerResult.Failure(MediaServerError.Unknown())
            }
        }

    // Placeholder identity for a fresh sign-in (a resumed session keeps what was stored): plex.tv hands back no user
    // or server yet. Server discovery (ADR-0036 s3) must replace the "plex.tv" ids with the account's and the chosen
    // server's before libraries or playback exist, or two accounts share one library key (wiring: #1542).
    private fun sessionFor(
        token: AccessToken,
        user: UserId = UserId("plex.tv"),
        server: ServerId = ServerId("plex.tv"),
        address: ServerAddress = PLEX_TV,
    ) = Session(
        user,
        token,
        ServerInfo("Plex", server, ServerVersion(0, 0, 0), ServerKind.Plex),
        address,
        null,
        false,
    )
}
