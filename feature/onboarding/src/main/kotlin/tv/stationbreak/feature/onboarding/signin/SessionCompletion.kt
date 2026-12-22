// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.signin

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.PersistOutcome
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.selection.LibrarySetup
import tv.stationbreak.core.model.Session

/**
 * The last step of every sign-in (a password, Quick Connect, or Plex's PIN link): saves the session only if the user is
 * still waiting for it, then hands it on in memory for the library picker. If they cancelled, left or the screen is
 * gone (checked before and again after the save, which cannot be interrupted: the token is already issued), the
 * session is signed out instead: the store is cleared and the server revokes the token, and nothing is handed over.
 */
internal class SessionCompletion(
    private val sessions: SessionRepository,
    private val signedInHandOff: SignedInHandOff,
    private val setup: LibrarySetup,
) {
    /**
     * The result handed on, or null when [stillWanted] said no or [keepRecord] (a sign-in's own extra save, run
     * before anything is handed on) said it failed: the session was signed out.
     */
    suspend fun complete(
        session: Session,
        stillWanted: () -> Boolean,
        username: String?,
        keepRecord: suspend () -> Boolean = { true },
    ): SignInResult? {
        val outcome =
            withContext(NonCancellable) {
                // The sign-outs below and the clear after a failed save ignore their outcome on purpose (#872).
                // clear() has already cleared twice and then overwritten the key, so a retry here would ask the
                // same refusing Keystore a fifth time. What can be left is this viewer's own just-issued token, or
                // the session this TV already held before; nobody is on this screen to tell, and the next sign-in
                // that saves replaces either.
                // shortcut: no viewer-facing line for a Keystore that refuses every write; add one with the
                // onboarding copy if that case is ever seen.
                if (!stillWanted()) {
                    sessions.signOut(session)
                    return@withContext null
                }
                val saved = sessions.save(session)
                if (!stillWanted()) {
                    sessions.signOut(session)
                    return@withContext null
                }
                if (!keepRecord()) {
                    sessions.signOut(session)
                    return@withContext null
                }
                // A session that couldn't be saved must not leave an older one behind to be restored later.
                if (saved == PersistOutcome.NotSaved) sessions.clear()
                // A new sign-in starts the library choice again: another user's choice is not this one's, and a
                // restart must ask for it instead of finding it done. Through the setup, under the selection's lock,
                // so no change of the old choice lands after it. One that fails is reported by the selection, and
                // the sign-in goes on: the picker's Done clears again.
                setup.clear()
                saved
            } ?: return null
        val result = SignInResult(session, persisted = outcome == PersistOutcome.Saved, username = username)
        // In memory, for the library picker and for "Signed in as" (see SignedInHandOff).
        signedInHandOff.put(result)
        return result
    }
}
