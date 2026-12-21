// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

/** The one `AuthenticateByName` body writer both adapters call (#1578; it was a copy in each). */
class PasswordBodyTest {
    private fun body(
        user: String,
        pw: String,
    ) = String(PasswordBody.encode(user, pw.toCharArray()), Charsets.UTF_8)

    @Test
    fun aPlainPasswordIsWrittenAsIs() {
        assertEquals("{\"Username\":\"bob\",\"Pw\":\"s3cret\"}", body("bob", "s3cret"))
    }

    @Test
    fun quoteBackslashAndControlCharactersAreEscaped() {
        val expected = "{\"Username\":\"bob\",\"Pw\":\"a\\\"\\\\\\u0001\\u001fb\"}"
        assertEquals(expected, body("bob", "a\"\\\u0001\u001fb"))
    }

    @Test
    fun anEmptyPasswordIsAnEmptyString() {
        assertEquals("{\"Username\":\"bob\",\"Pw\":\"\"}", body("bob", ""))
    }

    @Test
    fun nonAsciiIsKeptAndEncodedAsUtf8() {
        val bytes = PasswordBody.encode("bob", "p\u00e4ss\u20ac".toCharArray())
        assertEquals("{\"Username\":\"bob\",\"Pw\":\"p\u00e4ss\u20ac\"}", String(bytes, Charsets.UTF_8))
    }

    @Test
    fun theUsernameGoesThroughTheJsonSerializer() {
        assertEquals("{\"Username\":\"a\\\"b\\\\c\",\"Pw\":\"x\"}", body("a\"b\\c", "x"))
    }

    @Test
    fun theCallersPasswordIsLeftForTheCallerToWipe() {
        val pw = "hunter2".toCharArray()
        val copy = pw.copyOf()

        PasswordBody.encode("bob", pw)

        assertContentEquals(copy, pw)
    }

    @Test
    fun theWorkingBufferHoldsNoPasswordWhenTheCallReturns() {
        var scratch: CharArray? = null

        PasswordBody.encode("bob", "hunter2\"".toCharArray(), { scratch = it })

        val kept = checkNotNull(scratch)
        assertEquals(true, kept.isNotEmpty())
        assertEquals(true, kept.all { it == '\u0000' }, "the working buffer was not scrubbed")
    }

    @Test
    fun eachCallReturnsItsOwnArray() {
        val pw = "x".toCharArray()
        val first = PasswordBody.encode("bob", pw)
        val second = PasswordBody.encode("bob", pw)

        first.fill(0)

        assertNotSame(first, second)
        assertEquals("{\"Username\":\"bob\",\"Pw\":\"x\"}", String(second, Charsets.UTF_8))
    }
}
