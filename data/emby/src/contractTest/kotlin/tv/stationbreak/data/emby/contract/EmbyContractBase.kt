// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby.contract

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.data.emby.EmbyMediaServer
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.trust.PinRegistry
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What every contract case shares: the `EMBY_CONTRACT_*` settings (a case is skipped without them), a fresh adapter,
 * and a signed-in session that is revoked at the end. See [EmbyContractTest] for the rules of the suite.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
open class EmbyContractBase {
    protected val url = System.getenv("EMBY_CONTRACT_URL").orEmpty()
    protected val user = System.getenv("EMBY_CONTRACT_USER").orEmpty()
    protected val password = System.getenv("EMBY_CONTRACT_PASSWORD").orEmpty()
    protected val identity = ClientIdentity("StationBreak", "Contract test", "0.0.0")
    protected val logged = CopyOnWriteArrayList<String>()

    @BeforeAll
    fun configured() {
        val set = url.isNotBlank() && user.isNotBlank() && password.isNotBlank()
        assumeTrue(set, "EMBY_CONTRACT_* is not set")
    }

    protected fun adapter() =
        EmbyMediaServer(
            HttpClientSource { OkHttpClient() },
            PinRegistry.NONE,
            identity,
            DeviceIdProvider { UUID.randomUUID().toString() },
            AdapterLog { logged += it },
        )

    protected fun <T> call(block: suspend () -> T): T = runBlocking { block() }

    protected fun resolve(server: EmbyMediaServer): ResolvedServer =
        (call { server.discover(url) } as? ServerResult.Success)?.value ?: error("step 'discover' failed")

    protected fun signIn(
        server: EmbyMediaServer,
        resolved: ResolvedServer,
        word: String = password,
    ): ServerResult<Session> = call { server.signIn(SignInRequest(resolved.address, user, word.toCharArray(), null)) }

    protected fun <T> withSession(block: (EmbyMediaServer, Session) -> T): T {
        val server = adapter()
        val session = (signIn(server, resolve(server)) as? ServerResult.Success)?.value ?: error("step 'signIn' failed")
        try {
            return block(server, session)
        } finally {
            call { server.revoke(session) }
        }
    }

    /** What this class's adapter logged holds the password nowhere and is nothing but outcome lines. */
    protected fun assertLogIsOutcomesOnly() {
        assertFalse(password in logged.joinToString("\n"), "password in the log")
        assertTrue(logged.all { OUTCOME.matches(it) }, "a log line that is not an outcome")
    }

    private companion object {
        val OUTCOME = Regex("^[A-Za-z ]+ (ok|failed: \\w+)( \\(.*\\))?$")
    }
}
