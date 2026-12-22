// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Doc-derived fixtures only: nothing here was read from a real plex.tv. */
class PlexWireTest {
    private fun ok(text: String) = assertIs<ServerResult.Success<PlexPin>>(PlexWire.parsePin(text)).value

    @Test
    fun createAnswerKeepsIdAndCode() {
        val pin = ok(DOC_PIN)
        assertEquals(DOC_PIN_ID, pin.id)
        assertEquals("8lzjqnq8lye02n52jq3fqxf8e", pin.code)
        assertNull(pin.token)
    }

    @Test
    fun pollAnswerIsNullUntilClaimedThenCarriesTheToken() {
        assertNull(ok("""{"id": 1, "code": "abcd", "authToken": null}""").token)
        assertEquals(AccessToken("fake-token"), ok("""{"id": 1, "code": "abcd", "authToken": "fake-token"}""").token)
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val pin = ok("""{"id": 1, "code": "abcd", "product": "x", "expiresIn": 900, "nested": {"a": [1]}}""")
        assertEquals("abcd", pin.code)
    }

    @Test
    fun malformedAnswersAreServerErrorsThatEchoNothing() {
        for (text in listOf(
            "",
            "<html>",
            "[]",
            """{"id": 1}""",
            """{"id": "x", "code": "a"}""",
            """{"id":1,"code":"a","authToken":" "}""",
        )) {
            val failure = assertIs<ServerResult.Failure>(PlexWire.parsePin(text))
            assertIs<MediaServerError.ServerError>(failure.error)
            assertTrue("<html>" !in failure.toString())
        }
    }

    @Test
    fun unsafeTokensBadCodesAndAWrongIdAreRefused() {
        val bad =
            listOf(
                """{"id":1,"code":"abcd","authToken":"a\r\nX-Evil: 1"}""",
                """{"id":1,"code":"abcd","authToken":"a b"}""",
                """{"id":1,"code":"abcd","authToken":"t\u00e9"}""",
                """{"id":1,"code":"","authToken":null}""",
                """{"id":1,"code":"${"c".repeat(33)}"}""",
            )
        for (text in bad) {
            val failure = assertIs<ServerResult.Failure>(PlexWire.parsePin(text))
            assertIs<MediaServerError.ServerError>(failure.error)
        }
        assertEquals("c".repeat(32), ok("""{"id":1,"code":"${"c".repeat(32)}"}""").code)
        assertIs<ServerResult.Failure>(PlexWire.parsePin("""{"id":2,"code":"abcd"}""", expectedId = 1))
        assertIs<ServerResult.Success<PlexPin>>(PlexWire.parsePin("""{"id":1,"code":"abcd"}""", expectedId = 1))
    }
}
