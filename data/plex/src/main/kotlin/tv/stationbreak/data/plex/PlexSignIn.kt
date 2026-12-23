// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.SecretStoreResult
import tv.stationbreak.core.domain.ServerChoice
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.logName
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** How long the PIN link waits: one poll every [interval] (the docs' rate) until the port's [total] has passed. */
internal data class PlexPinLimits(
    val interval: Duration = 1.seconds,
    val total: Duration = 5.minutes,
)

/**
 * The plex.tv PIN link as the port's Quick Connect flow (ADR-0036 sections 2 and 3) and `resume`. When the PIN is
 * claimed the user token goes to [tokens] and the account's servers are read ([discover]); the session is the **first
 * reachable server's** (resources order: local first, relay last), carrying that server's id, address and own token,
 * never the user token. #1503's picker replaces "first" when the account has several; until then only `https`
 * connections are tried, because a cleartext address needs an acknowledgement the user has no screen to give. The
 * PIN code is shown (it is what the user types at plex.tv/link); the poll's token is in no state, error or log line
 * but its record in [tokens].
 */
internal class PlexSignIn(
    private val tv: PlexTvClient,
    private val limits: PlexPinLimits,
    private val log: AdapterLog,
    private val tokens: PlexUserTokens,
    private val discover: suspend (AccessToken) -> ServerResult<List<PlexChosenServer>>,
) {
    // One slot: a PlexSignIn runs one sign-in at a time (the UI starts one flow).
    private val awaiting = AtomicReference<CompletableDeferred<ServerId>?>(null)

    private sealed interface Polled {
        class Linked(
            val userToken: AccessToken,
        ) : Polled

        class End(
            val state: QuickConnectState,
        ) : Polled
    }

    fun run(): Flow<QuickConnectState> =
        flow {
            val terminal =
                when (val created = tv.createPin()) {
                    is ServerResult.Failure -> {
                        QuickConnectState.Failed(created.error)
                    }

                    is ServerResult.Success -> {
                        emit(QuickConnectState.CodeIssued(created.value.code))
                        when (val polled = poll(created.value.id) { emit(it) }) {
                            is Polled.End -> polled.state

                            // Outside the poll's limit: the account, discovery and the choice each have their own.
                            is Polled.Linked -> account(polled.userToken) { emit(it) }
                        }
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
    ): Polled {
        var lastError: MediaServerError? = null
        return withTimeoutOrNull(limits.total) {
            var waiting = false
            var outcome: Polled? = null
            while (outcome == null) {
                delay(limits.interval)
                when (val answer = tv.pollPin(id)) {
                    is ServerResult.Success -> {
                        lastError = null
                        outcome = answer.value.token?.let(Polled::Linked)
                    }

                    is ServerResult.Failure -> {
                        lastError = answer.error
                        if (answer.error is MediaServerError.NotFound) outcome = Polled.End(QuickConnectState.Expired)
                    }
                }
                // Not claimed yet, or a poll that failed in a way that may pass: keep waiting up to the limit.
                if (outcome == null && !waiting) {
                    waiting = true
                    emit(QuickConnectState.Waiting)
                }
            }
            outcome
        } ?: Polled.End(lastError?.let(QuickConnectState::Failed) ?: QuickConnectState.Expired)
    }

    // The PIN was claimed: who the account is (its plex.tv id is the session's user id), then the servers.
    private suspend fun account(
        userToken: AccessToken,
        emit: suspend (QuickConnectState) -> Unit,
    ): QuickConnectState =
        when (val who = withTimeoutOrNull(limits.total) { tv.account(userToken) } ?: TIMED_OUT) {
            is ServerResult.Failure -> QuickConnectState.Failed(who.error)
            is ServerResult.Success -> linked(userToken, who.value, emit)
        }

    // The account is known: sign in to the account's one reachable server, or to the one the user picks, and only
    // then keep the user token. A failure (or a cancel) before that leaves the record as it was, so a re-link can't
    // wipe the signed-in account.
    private suspend fun linked(
        userToken: AccessToken,
        account: UserId,
        emit: suspend (QuickConnectState) -> Unit,
    ): QuickConnectState =
        when (val found = withTimeoutOrNull(limits.total) { discover(userToken) } ?: TIMED_OUT) {
            is ServerResult.Failure -> {
                QuickConnectState.Failed(found.error)
            }

            is ServerResult.Success -> {
                when (found.value.size) {
                    0 -> NO_SERVER
                    1 -> keeping(userToken, account, found.value.single())
                    else -> pick(userToken, account, found.value, emit)
                }
            }
        }

    // Several reachable servers (ADR-0036 s3): the UI shows them and answers with [choose]; no answer within the
    // port's limit is [QuickConnectState.Expired], and an answer that names no listed server is ignored.
    private suspend fun pick(
        userToken: AccessToken,
        account: UserId,
        servers: List<PlexChosenServer>,
        emit: suspend (QuickConnectState) -> Unit,
    ): QuickConnectState {
        val pending = CompletableDeferred<ServerId>()
        awaiting.set(pending)
        try {
            emit(QuickConnectState.ChooseServer(servers.map { ServerChoice(it.info.id, it.info.name) }))
            val chosen = withTimeoutOrNull(limits.total) { pending.await() }
            val server = servers.firstOrNull { it.info.id == chosen }
            return server?.let { keeping(userToken, account, it) } ?: QuickConnectState.Expired
        } finally {
            awaiting.compareAndSet(pending, null)
        }
    }

    /** The user's answer to [QuickConnectState.ChooseServer]; with none waiting it does nothing. */
    fun choose(id: ServerId) {
        awaiting.get()?.complete(id)
    }

    private suspend fun keeping(
        userToken: AccessToken,
        account: UserId,
        server: PlexChosenServer,
    ): QuickConnectState {
        if (!tokens.save(server.info.id, account, userToken)) {
            return QuickConnectState.Failed(MediaServerError.Unknown())
        }
        val session = Session(account, server.accessToken, server.info, server.address, null, false)
        return QuickConnectState.SignedIn(session)
    }

    /**
     * A stored session is kept unless plex.tv says the **user** token is dead: the stored token is the server's, and
     * a server that refuses it is handled when it does (a fresh one is read once). No user token on record is a
     * sign-in to redo; no answer ([PlexTokenCheck.Unknown]) is neither.
     */
    suspend fun resume(stored: StoredSession): ServerResult<Session> =
        when {
            // Stored by a build that kept Plex's own IDs: the lineup rejected it (#1602). Its record is removed and
            // the viewer signs in again, which stores the IDs in the canonical form.
            !PlexIds.isCanonical(stored.serverId, stored.userId) -> {
                tokens.clear(stored.serverId, stored.userId)
                EXPIRED
            }

            else -> {
                when (val user = tokens.load(stored.serverId, stored.userId)) {
                    SecretStoreResult.Failure -> ServerResult.Failure(MediaServerError.Unknown())
                    is SecretStoreResult.Success -> user.value?.let { check(stored, it) } ?: EXPIRED
                }
            }
        }

    private suspend fun check(
        stored: StoredSession,
        userToken: AccessToken,
    ): ServerResult<Session> =
        when (tv.checkUserToken(userToken)) {
            PlexTokenCheck.Valid -> ServerResult.Success(resumed(stored))

            PlexTokenCheck.Invalid -> EXPIRED

            // Not SessionExpired or ServerMismatch: those are the only errors that clear a stored session.
            PlexTokenCheck.Unknown -> ServerResult.Failure(MediaServerError.Unknown())
        }

    // The name, version and rights are read again after a restore (the port's StoredSession note).
    private fun resumed(stored: StoredSession) =
        Session(
            stored.userId,
            stored.token,
            ServerInfo("Plex", stored.serverId, ServerVersion(0, 0, 0), ServerKind.Plex),
            stored.address,
            stored.acknowledgement,
            false,
        )

    /**
     * Forgets the user token this [session] signed in with, on this TV (sign-out); another session's record stays.
     * The server-side revoke is still to verify (ADR-0036 s2).
     */
    suspend fun forget(session: Session) {
        if (!tokens.clear(session.server.id, session.userId)) log.log("user token record not cleared")
    }

    private companion object {
        val EXPIRED = ServerResult.Failure(MediaServerError.SessionExpired())
        val TIMED_OUT = ServerResult.Failure(MediaServerError.Timeout())
        val NO_SERVER = QuickConnectState.Failed(MediaServerError.NotAMediaServer())
    }
}
