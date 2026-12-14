// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.bench

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import tv.stationbreak.core.domain.LibraryDefaults
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.PersistOutcome
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.RestoreOutcome
import tv.stationbreak.core.domain.RevokeOutcome
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.domain.SecretStoreResult
import tv.stationbreak.core.domain.ServerRecord
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.ServerSettings
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.selection.LibrarySetup
import tv.stationbreak.core.domain.selection.SetupResult
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.Session
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * The setup and sign-out the playback matrix runs without driving the onboarding screens (spec 13). It does what the
 * screens do, through the same domain calls: `discover` for the address, `quickConnect` for the sign-in,
 * [SessionRepository.save], the server record, and [LibraryDefaults] for the library choice the picker's Done stores
 * when its defaults are accepted (through [LibrarySetup], as the picker does). Every line it emits is one of
 * `QC <code>`, `SETUP OK`, `SETUP ERROR <reason>`, `SETUP WARN not-revoked`, `SIGNOUT OK revoked|not-revoked` or
 * `SIGNOUT ERROR <reason>`.
 * Reasons are short fixed codes: never an address, a token, a user, a library name or a message that could hold one.
 */
@Suppress("LongParameterList") // The stores the screens use, one for one, the line sink and the wait limit.
class BenchSetup(
    private val server: MediaServer,
    private val sessions: SessionRepository,
    private val settings: ServerSettings,
    private val librarySetup: LibrarySetup,
    private val secrets: SecretStore,
    private val emit: (String) -> Unit,
    private val waitLimit: Duration = 6.minutes,
) {
    /**
     * Signs in to the server [input] names and stores the default libraries, or says why not. A stored session is never
     * replaced. Once the session is issued, the steps that store it cannot be cancelled, and unless they all finish
     * (and the caller is still there) it is signed out again, so the device is left as it was found. Only one setup or
     * sign-out runs at a time in the process; another gets `busy`. A cancellation that lands after the server has
     * issued the token but before this side has received it (inside Quick Connect's own authenticate call) cannot be
     * undone from here: after `cancelled`, check Dashboard > Devices for a StationBreak entry the setup left.
     */
    suspend fun setup(input: String) {
        if (!lock.tryLock()) {
            emit("SETUP ERROR ${SetupReason.BUSY}")
            return
        }
        var reason: String? = SetupReason.RUN_FAILED
        try {
            reason = trySetup(input)
        } catch (e: CancellationException) {
            reason = SetupReason.CANCELLED
            throw e
        } finally {
            // Nested, so an emit that throws cannot leave the lock held.
            try {
                emit(if (reason == null) "SETUP OK" else "SETUP ERROR $reason")
            } finally {
                lock.unlock()
            }
        }
    }

    /**
     * Signs out the stored session; the server revokes its token. With [force], a server that cannot be asked no longer
     * stops it: the stored session is cleared on this device and the token is reported as not revoked. The clear is
     * [SessionRepository.clear], not the library forget, so cached library rows stay until the next sign-in replaces
     * them (accepted: the matrix signs in again on the same device straight after).
     */
    suspend fun signOut(force: Boolean = false) {
        if (!lock.tryLock()) {
            emit("SIGNOUT ERROR ${SetupReason.BUSY}")
            return
        }
        try {
            emit(trySignOut(force))
        } finally {
            lock.unlock()
        }
    }

    private suspend fun trySignOut(force: Boolean): String {
        val address = settings.load()?.address ?: return signOutWithoutRecord(force)
        // restore() clears a blob it cannot decode and then says SignedOut, so note first whether one was there.
        val hadBlob = hasStoredSession()
        return when (val restored = sessions.restore(address)) {
            is RestoreOutcome.Restored -> {
                val revoked = sessions.signOut(restored.session) == RevokeOutcome.Revoked
                "SIGNOUT OK " + if (revoked) "revoked" else "not-revoked"
            }

            // The server refused it (and restore cleared it): the token is dead already.
            is RestoreOutcome.Rejected -> {
                "SIGNOUT OK not-revoked"
            }

            RestoreOutcome.SignedOut -> {
                // A blob that could not be decoded was present and is gone now: that is a clear, not "no session".
                if (force && hadBlob) "SIGNOUT OK not-revoked" else "SIGNOUT ERROR no-session"
            }

            RestoreOutcome.Superseded -> {
                "SIGNOUT ERROR no-session"
            }

            // Nothing was cleared, and there is no session to revoke with until the server answers.
            is RestoreOutcome.Unavailable -> {
                if (force) {
                    sessions.clear()
                    "SIGNOUT OK not-revoked"
                } else {
                    "SIGNOUT ERROR ${SetupReason.of(restored.error)}"
                }
            }
        }
    }

    // A session without a server record cannot be asked about; only force may drop it.
    private suspend fun signOutWithoutRecord(force: Boolean): String {
        if (!force || !hasStoredSession()) return "SIGNOUT ERROR no-session"
        sessions.clear()
        return "SIGNOUT OK not-revoked"
    }

    private suspend fun hasStoredSession(): Boolean =
        (secrets.load(SessionRepository.SESSION_KEY) as? SecretStoreResult.Success)?.value != null

    @Suppress("ReturnCount") // Each early return is the step that failed.
    private suspend fun trySetup(input: String): String? {
        checkNoSession()?.let { return it }
        val resolved =
            when (val found = server.discover(input)) {
                is ServerResult.Success -> found.value
                is ServerResult.Failure -> return SetupReason.of(found.error)
            }
        // The operator typed an explicit http:// address on purpose, so the cleartext question the screen asks is
        // answered. An http address reached only by falling back from https is not: that is the downgrade it
        // asks about.
        val address = resolved.address
        val acknowledgement =
            when {
                !address.cleartextNeedsConfirmation -> null
                address.viaFallback -> return SetupReason.CLEARTEXT
                else -> CleartextAcknowledgement(address)
            }
        val terminal = awaitQuickConnect(address, acknowledgement)
        return when (terminal) {
            is QuickConnectState.SignedIn -> store(terminal.session)
            QuickConnectState.Denied -> SetupReason.QC_DENIED
            is QuickConnectState.Failed -> SetupReason.of(terminal.error)
            else -> SetupReason.QC_EXPIRED
        }
    }

    /**
     * The terminal Quick Connect state, or null on timeout. The session is noted the moment the flow hands it over, so
     * a cancellation or timeout between that and store() (the return from the timeout block is one) cannot orphan its
     * token on the server: any session not passed on is signed out here.
     */
    private suspend fun awaitQuickConnect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): QuickConnectState? {
        var issued: Session? = null
        val terminal =
            try {
                withTimeoutOrNull(waitLimit) {
                    server
                        .quickConnect(address, acknowledgement)
                        .onEach {
                            if (it is QuickConnectState.CodeIssued) emit("QC ${it.code}")
                            if (it is QuickConnectState.SignedIn) issued = it.session
                        }.firstOrNull { it !is QuickConnectState.CodeIssued && it !is QuickConnectState.Waiting }
                }
            } catch (e: CancellationException) {
                issued?.let { revoke(it) }
                throw e
            }
        if (terminal !is QuickConnectState.SignedIn) issued?.let { revoke(it) }
        return terminal
    }

    // Not cancellable: a caller that is already going away must still get the token revoked. A revoke the server did
    // not take leaves the token and device entry behind, so it is said (the run's own answer line follows).
    private suspend fun revoke(session: Session) {
        val outcome = withContext(NonCancellable) { sessions.signOut(session) }
        if (outcome != RevokeOutcome.Revoked) emit("SETUP WARN not-revoked")
    }

    /**
     * Null when no session is stored. A stored session blob counts even with no server record, and a store that cannot
     * be read right now is "can't tell": setup refuses both, and never overwrites.
     */
    private suspend fun checkNoSession(): String? =
        when (val stored = secrets.load(SessionRepository.SESSION_KEY)) {
            is SecretStoreResult.Failure -> SetupReason.STORE_UNREADABLE
            is SecretStoreResult.Success -> if (stored.value != null) SetupReason.ALREADY_SIGNED_IN else null
        }

    /** Runs the store steps to their end whatever the caller does, and undoes them unless all finished in time. */
    private suspend fun store(session: Session): String? {
        val caller = currentCoroutineContext()[Job]
        return withContext(NonCancellable) {
            var complete = false
            try {
                val failure = storeAll(session)
                // A caller that went away while this ran was told "cancelled": leave nothing behind for it.
                complete = failure == null && caller?.isActive != false
                if (failure == null && !complete) SetupReason.CANCELLED else failure
            } finally {
                if (!complete) sessions.signOut(session)
            }
        }
    }

    @Suppress("ReturnCount") // Each early return is the step that failed.
    private suspend fun storeAll(session: Session): String? {
        if (settings.load()?.address != session.address && !settings.save(ServerRecord(session.address))) {
            return SetupReason.SETTINGS_NOT_SAVED
        }
        if (sessions.save(session) == PersistOutcome.NotSaved) return SetupReason.SESSION_NOT_SAVED
        // A new sign-in starts the library choice again, as the sign-in screen does, through the library setup.
        librarySetup.clear()
        val libraries =
            when (val listed = server.libraries(session)) {
                is ServerResult.Success -> listed.value
                is ServerResult.Failure -> return SetupReason.of(listed.error)
            }
        val ticked = LibraryDefaults.ticked(libraries)
        if (ticked.isEmpty()) return SetupReason.NO_LIBRARIES
        // As the picker's Done does: a choice still stored (the clear above failed) is cleared once more.
        val saved =
            when (librarySetup.choose(ticked)) {
                SetupResult.Saved -> {
                    true
                }

                SetupResult.ChoiceStillStored -> {
                    librarySetup.clear()
                    librarySetup.choose(ticked) == SetupResult.Saved
                }

                SetupResult.Failed -> {
                    false
                }
            }
        return if (saved) null else SetupReason.LIBRARIES_NOT_SAVED
    }

    private companion object {
        // One setup or sign-out per process: two at once would race on the one stored session.
        val lock = Mutex()
    }
}

/** The short codes a setup or sign-out can fail with. A pure mapping, so it is unit-tested without Android. */
object SetupReason {
    const val ALREADY_SIGNED_IN = "already-signed-in"
    const val STORE_UNREADABLE = "store-unreadable"
    const val BUSY = "busy"
    const val CANCELLED = "cancelled"
    const val RUN_FAILED = "run-failed"
    const val CLEARTEXT = "cleartext"
    const val QC_EXPIRED = "qc-expired"
    const val QC_DENIED = "qc-denied"
    const val SETTINGS_NOT_SAVED = "settings-not-saved"
    const val SESSION_NOT_SAVED = "session-not-saved"
    const val NO_LIBRARIES = "no-libraries"
    const val LIBRARIES_NOT_SAVED = "libraries-not-saved"

    @Suppress("CyclomaticComplexMethod") // One branch per family of errors.
    fun of(error: MediaServerError): String =
        when (error) {
            is MediaServerError.InvalidAddress -> {
                "bad-server"
            }

            is MediaServerError.DnsFailure,
            is MediaServerError.ConnectionRefused,
            is MediaServerError.NetworkUnreachable,
            is MediaServerError.Timeout,
            -> {
                "unreachable"
            }

            is MediaServerError.TlsUntrusted,
            is MediaServerError.TlsHostnameMismatch,
            is MediaServerError.TlsCertificateExpired,
            is MediaServerError.TlsCertificateNotYetValid,
            is MediaServerError.TlsCertificateChanged,
            is MediaServerError.TlsHandshakeFailed,
            is MediaServerError.NotTls,
            -> {
                "tls"
            }

            is MediaServerError.NotJellyfin,
            is MediaServerError.UnsupportedVersion,
            is MediaServerError.ServerNotSetUp,
            -> {
                "unsupported-server"
            }

            is MediaServerError.CleartextNotConfirmed -> {
                CLEARTEXT
            }

            is MediaServerError.QuickConnectDisabled -> {
                "qc-disabled"
            }

            is MediaServerError.HttpUnauthorized,
            is MediaServerError.HttpForbidden,
            is MediaServerError.SessionExpired,
            -> {
                "refused"
            }

            else -> {
                "server-error"
            }
        }
}
