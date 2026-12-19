// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.plex

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ServerChoice
import tv.stationbreak.core.domain.ServerKindSelection
import tv.stationbreak.core.domain.ServerRecord
import tv.stationbreak.core.domain.ServerSettings
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.selection.LibrarySetup
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.feature.onboarding.server.ErrorCopy
import tv.stationbreak.feature.onboarding.server.ErrorCopyTable
import tv.stationbreak.feature.onboarding.signin.SessionCompletion
import tv.stationbreak.feature.onboarding.signin.SignInResult
import tv.stationbreak.feature.onboarding.signin.SignedInHandOff
import javax.inject.Inject

/** Where "Sign in with Plex" is. No password and no token is ever in a phase: only the code the viewer types. */
internal sealed interface PlexPhase {
    /** The code is being asked for, or the answer is being waited on after a pick. */
    data object Starting : PlexPhase

    /** Show [code] and `plex.tv/link`; the flow waits until it is entered there. */
    data class Code(
        val code: String,
    ) : PlexPhase

    /** The account has several servers: the viewer picks one. */
    data class Choose(
        val servers: List<ServerChoice>,
    ) : PlexPhase

    data object Expired : PlexPhase

    /** The account has no server that could be reached. */
    data object NoServer : PlexPhase

    data class Failed(
        val copy: ErrorCopy,
    ) : PlexPhase

    data object SignedIn : PlexPhase
}

/**
 * The Plex sign-in step (#1503, ADR-0036 s2 and s3): runs the port's Quick Connect flow, which for Plex is the plex.tv
 * PIN link, shows its code, offers the server picker when the account has several, and ends in the same saved session
 * and in-memory hand-off as every other sign-in ([SessionCompletion]). While it runs the server kind is Plex, so the
 * port's calls go to the Plex adapter; if the viewer leaves before a session is saved the kind goes back.
 */
@HiltViewModel
internal class PlexSignInViewModel
    @Inject
    constructor(
        private val mediaServer: MediaServer,
        private val selection: ServerKindSelection,
        private val settings: ServerSettings,
        sessions: SessionRepository,
        signedInHandOff: SignedInHandOff,
        setup: LibrarySetup,
    ) : ViewModel() {
        private val completion = SessionCompletion(sessions, signedInHandOff, setup)
        private val mutableState = MutableStateFlow<PlexPhase>(PlexPhase.Starting)
        val state: StateFlow<PlexPhase> = mutableState.asStateFlow()

        private val results = Channel<SignInResult>(Channel.BUFFERED)

        /** Fires once, after the session has been saved. */
        val signedIn: Flow<SignInResult> = results.receiveAsFlow()

        private var attempt = 0
        private var job: Job? = null
        private var kindBefore: ServerKind? = null
        private var committing = false
        private var leftWhileCommitting = false

        /** Starts the sign-in (and again after it ended); a run that is still going is left alone. */
        fun start() {
            // A flow that ended in Expired, NoServer or Failed may still be collecting: try again replaces it.
            val now = mutableState.value
            val ended = now == PlexPhase.Expired || now == PlexPhase.NoServer || now is PlexPhase.Failed
            if (job?.isActive == true && !ended) return
            job?.cancel()
            val id = ++attempt
            kindBefore = kindBefore ?: selection.kind
            selection.kind = ServerKind.Plex
            mutableState.value = PlexPhase.Starting
            job = viewModelScope.launch { mediaServer.quickConnect(PLEX_TV).collect { apply(it, id) } }
        }

        /** The viewer picked [id] on the server picker. */
        fun onChoose(id: ServerId) {
            if (mutableState.value !is PlexPhase.Choose) return
            mutableState.value = PlexPhase.Starting
            mediaServer.chooseServer(id)
        }

        /** Cancel, Back and leaving: the flow stops and nothing is kept. A saved session stays. */
        fun onLeave() {
            if (committing) {
                leftWhileCommitting = true
                return
            }
            attempt++
            job?.cancel()
            if (mutableState.value != PlexPhase.SignedIn) restoreKind()
        }

        private fun restoreKind() {
            kindBefore?.let { selection.kind = it }
            kindBefore = null
        }

        override fun onCleared() = onLeave()

        private suspend fun apply(
            update: QuickConnectState,
            id: Int,
        ) {
            if (update is QuickConnectState.SignedIn) {
                complete(update.session, id)
                return
            }
            if (id != attempt) return
            when (update) {
                is QuickConnectState.CodeIssued -> {
                    mutableState.value = PlexPhase.Code(update.code)
                }

                QuickConnectState.Waiting, is QuickConnectState.SignedIn -> {
                    Unit
                }

                is QuickConnectState.ChooseServer -> {
                    mutableState.value =
                        if (update.servers.isEmpty()) PlexPhase.NoServer else PlexPhase.Choose(update.servers)
                }

                QuickConnectState.Expired -> {
                    mutableState.value = PlexPhase.Expired
                }

                // A PIN has no "declined"; if one ever says so it is a failure like any other.
                QuickConnectState.Denied -> {
                    mutableState.value = failed(MediaServerError.Unknown())
                }

                is QuickConnectState.Failed -> {
                    mutableState.value = failed(update.error)
                }
            }
        }

        private fun failed(error: MediaServerError): PlexPhase =
            when (error) {
                is MediaServerError.NotAMediaServer -> PlexPhase.NoServer
                else -> PlexPhase.Failed(ErrorCopyTable.copyFor(error))
            }

        private suspend fun complete(
            session: Session,
            id: Int,
        ) {
            var recordFailed = false
            val result =
                try {
                    completion.complete(session, { id == attempt }, null) {
                        // Past the last "still wanted" check the sign-in finishes, so a leave from here on changes
                        // nothing (onLeave): no record is left behind or rolled back, and no library choice is lost.
                        // The viewer may be gone by then; the session stays saved and waits in the hand-off, as a
                        // finished sign-in does.
                        committing = true
                        // What launch routing restores from next time: the chosen server's address, with its kind.
                        val saved = settings.save(ServerRecord(session.address, kind = ServerKind.Plex))
                        recordFailed = !saved
                        saved
                    }
                } finally {
                    committing = false
                }
            val left = leftWhileCommitting
            leftWhileCommitting = false
            if (result == null) {
                // A viewer who left during the failed save is gone: nothing was kept, so the kind goes back.
                if (recordFailed && left) restoreKind()
                if (recordFailed && id == attempt && !left) mutableState.value = failed(MediaServerError.Unknown())
                return
            }
            mutableState.value = PlexPhase.SignedIn
            results.send(result)
        }

        private companion object {
            // plex.tv is fixed in the adapter: this address is never used.
            val PLEX_TV = ServerAddress(Scheme.Https, "plex.tv", 443)
        }
    }
