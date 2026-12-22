// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.SecretAccess
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The fake token and PIN code reach no string form, error or request URL; the token is in its header only. */
@OptIn(SecretAccess::class)
class PlexSecretLeakTest {
    private val tv = FakePlexTv()
    private val token = fake("token")
    private val code = fake("code").takeLast(32)

    @AfterTest
    fun tearDown() = tv.close()

    private fun assertClean(
        where: String,
        text: String,
    ) {
        for (value in listOf(token, code)) assertTrue(!text.contains(value), "a secret reached $where")
    }

    @Test
    fun noSecretReachesAnyStringErrorOrUrl() =
        runBlocking {
            val texts = mutableListOf<String>()
            val client = PlexTvClient(tv.transport())
            tv.reply = { json("""{"id": 1, "code": "$code", "authToken": "$token"}""") }
            val pin = assertIs<ServerResult.Success<PlexPin>>(client.pollPin(1)).value
            texts += pin.toString()
            texts += AccessToken(token).toString()
            for (reply in listOf(status(401), status(500), json("""{"code": "$code", "authToken": "$token"}"""))) {
                tv.reply = { reply }
                (client.pollPin(1) as? ServerResult.Failure)?.let { texts += it.toString() }
            }
            tv.reply = { status(401) }
            texts += client.checkUserToken(AccessToken(token)).toString()
            val boom = Interceptor { throw IOException("connect to https://plex.tv/?X-Plex-Token=$token failed") }
            val failing = PlexTvClient(tv.transport(boom))
            val cause = assertIs<ServerResult.Failure>(failing.pollPin(1))
            texts += cause.toString()

            assertTrue(texts.size >= 5)
            for (text in texts) {
                assertClean("a string form", text)
                assertTrue(!text.contains("127.0.0.1"), "an address reached a string form")
            }
            for (recorded in tv.log) {
                assertClean("a request URL", recorded.url.toString())
                for (name in recorded.headers.names().filterNot { it.equals("X-Plex-Token", true) }) {
                    assertClean("header $name", recorded.headers.values(name).joinToString())
                }
            }
            assertEquals(
                setOf("/api/v2/user"),
                tv.log
                    .filter { it.headers["X-Plex-Token"] != null }
                    .map { it.url.encodedPath }
                    .toSet(),
            )
        }

    @Test
    fun aBadHeaderValueFailsWithoutEchoingTheToken() =
        runBlocking {
            val bad = PlexTvClient(tv.transport())
            val result = bad.checkUserToken(AccessToken("fake bad\ntoken $token"))
            assertEquals(PlexTokenCheck.Unknown, result)
            assertTrue(tv.log.isEmpty())
        }
}
