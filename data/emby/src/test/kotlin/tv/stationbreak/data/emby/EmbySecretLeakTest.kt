// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.SignInRequest
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The fake password and token appear in no string form, no log line, no request URL and no header but the token's. */
@OptIn(SecretAccess::class)
class EmbySecretLeakTest {
    private val emby = FakeEmby()
    private val password = fake("password")
    private val token = fake("token")
    private val logged = CopyOnWriteArrayList<String>()
    private val adapter = testAdapter(log = { logged += it })

    @AfterTest
    fun tearDown() = emby.close()

    private fun assertClean(
        where: String,
        text: String,
        vararg secrets: String,
    ) {
        for (value in secrets) assertTrue(!text.contains(value), "a secret reached $where")
    }

    @Test
    fun noSecretReachesAnyStringLogOrUrl() =
        runBlocking {
            emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token, admin = true)) }
            emby.on("GET", "/emby/Users/user1") { emby.status(401) }
            emby.on("POST", "/emby/Sessions/Logout") { emby.status(500) }
            val errors = mutableListOf<MediaServerError>()

            val request = SignInRequest(emby.address, "alice", password.toCharArray(), null)
            val requestText = request.toString()
            val session = adapter.signIn(request).getOrNull()!!
            adapter.resume(session.toStored()).errorOrNull()?.let(errors::add)
            adapter.revoke(session).errorOrNull()?.let(errors::add)
            for (code in listOf(401, 403, 404, 500)) {
                emby.on("POST", "/emby/Users/AuthenticateByName") { emby.status(code) }
                adapter
                    .signIn(SignInRequest(emby.address, "alice", password.toCharArray(), null))
                    .errorOrNull()
                    ?.let(errors::add)
            }
            emby.on("POST", "/emby/Users/AuthenticateByName") { emby.redirect("http://127.0.0.1:1/") }
            val redirected = SignInRequest(emby.address, "alice", password.toCharArray(), null)
            adapter.signIn(redirected).errorOrNull()?.let(errors::add)

            val all = arrayOf(password, token)
            assertClean("SignInRequest", requestText, *all)
            assertClean("Session", session.toString(), *all)
            assertClean("StoredSession", session.toStored().toString(), *all)
            assertClean("AccessToken", AccessToken(token).toString(), *all)
            for (error in errors) assertClean("an error", error.toString(), *all)
            assertTrue(errors.size >= 6)
            // UNVERIFIED shape aside, the log is the adapter's fixed phrases and error type names only.
            assertTrue(logged.isNotEmpty())
            for (line in logged) {
                assertClean("the adapter log", line, *all)
                assertClean("the adapter log (host)", line, emby.address.host, "X-Emby", "Emby UserId", "alice")
            }
            for (recorded in emby.log) {
                assertClean("a request URL", recorded.url.toString(), *all)
                // The token is in X-Emby-Token and nowhere else; the password only in the sign-in body.
                for (name in recorded.headers.names().filterNot { it.equals("X-Emby-Token", true) }) {
                    assertClean("header $name", recorded.headers.values(name).joinToString(), *all)
                }
            }
            assertEquals(
                setOf("/emby/Users/user1", "/emby/Sessions/Logout"),
                emby.log
                    .filter { it.headers["X-Emby-Token"] != null }
                    .map { it.url.encodedPath }
                    .toSet(),
            )
        }
}
