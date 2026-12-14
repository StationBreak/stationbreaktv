// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking

/**
 * The scopes of the DataStores a test opens on real files, so that it can close them and open the same file again, as
 * after a relaunch. `cancelAndJoin` alone can return before a scope's completion handlers have run (on the IO thread
 * that finished last), and a DataStore opened then on the same file fails with "multiple DataStores active for the
 * same file" (#1397, #1398): [close] also waits for the handler that lets go of the file.
 */
@Suppress("InjectDispatcher") // Real files on the real IO dispatcher, as the app's stores use.
internal class DataStoreScopes {
    /** Each open scope, and the signal that its DataStore has let go of its file. */
    private val opened = mutableListOf<Pair<CoroutineScope, CompletableDeferred<Unit>>>()

    /** What [make] builds on a new IO scope, its DataStore made there. */
    fun <T> open(make: (CoroutineScope) -> T): T {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val made = make(scope)
        // Installed after the DataStore's own handler, which lets go of the file, so it runs after that one.
        val released = CompletableDeferred<Unit>()
        scope.coroutineContext.job.invokeOnCompletion { released.complete(Unit) }
        opened += scope to released
        return made
    }

    /** Cancels every open scope and waits until each DataStore has let go of its file. */
    fun close() =
        runBlocking {
            opened.forEach { (scope, released) ->
                scope.coroutineContext.job.cancelAndJoin()
                released.await()
            }
            opened.clear()
        }
}
