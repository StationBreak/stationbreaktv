// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** R18: the log seam's no-op default, and the redacting decorator that goes in front of a real sink. */
class AdapterLogTest {
    @Test
    fun theDefaultSeamDoesNothing() {
        AdapterLog.NONE.log("anything")
        AdapterLog.NONE.log("anything", IllegalStateException("anything"))
    }

    @Test
    fun theRedactingDecoratorMasksTheLineBeforeTheSink() {
        val seen = mutableListOf<String>()
        val log = AdapterLog.redacting { seen += it }
        log.log("GET /Items?api_key=dummy-token-0001&limit=5 failed")
        assertEquals(listOf("GET /Items?api_key=<redacted>&limit=5 failed"), seen)
    }

    @Test
    fun theRedactingDecoratorMasksTheThrowableMessageBeforeTheSink() {
        val seen = mutableListOf<String>()
        val log = AdapterLog.redacting { seen += it }
        val error = IOException("Unable to resolve http://jf.example.test/Videos/a?ApiKey=dummy-token-0001")
        log.log("stream failed", error)
        assertEquals(1, seen.size)
        assertFalse("dummy-token-0001" in seen.single(), seen.single())
        assertTrue("IOException" in seen.single(), seen.single())
        assertTrue("stream failed" in seen.single(), seen.single())
    }

    @Test
    fun aPlainSinkGetsTheThrowableTypeAndMessageThroughTheDefault() {
        val seen = mutableListOf<String>()
        AdapterLog { seen += it }.log("boom", IllegalStateException("why"))
        assertEquals(listOf("boom: IllegalStateException: why"), seen)
    }

    @Test
    fun aThrowableWithNoMessageLogsItsTypeOnly() {
        val seen = mutableListOf<String>()
        AdapterLog { seen += it }.log("boom", IllegalStateException())
        assertEquals(listOf("boom: IllegalStateException"), seen)
    }
}
