// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.crash

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.ui.CrashReportConsentStore

@OptIn(ExperimentalCoroutinesApi::class)
class CrashReportingTest {
    private val endpoint = checkNotNull(CrashReportEndpoint.parse("https://reports.example.invalid/crash"))
    private val calls = mutableListOf<String>()
    private val available = mutableListOf<Boolean>()

    private val library =
        object : CrashLibrary {
            override fun init() {
                calls += "init"
            }

            override fun setEnabled(enabled: Boolean) {
                calls += "enabled=$enabled"
            }

            override fun discardWaitingReports() {
                calls += "discard"
            }
        }

    private class Store(
        on: Boolean,
    ) : CrashReportConsentStore {
        override val available = true
        override val enabled = MutableStateFlow(on)

        override fun choose(
            enabled: Boolean,
            from: String,
        ) {
            this.enabled.value = enabled
        }
    }

    // "Main" runs at once, as Main.immediate does in onCreate; disk work waits until the test runs it.
    private fun TestScope.consent(): CrashConsent {
        val main = UnconfinedTestDispatcher(testScheduler)
        return CrashConsent(library, main, StandardTestDispatcher(testScheduler))
    }

    @Test
    fun noEndpointMarksConsentUnavailableAndDiscardsWaitingReportsOffTheCallingThread() =
        runTest {
            val consent = consent()
            consent.start(null, backgroundScope, { available += it }) { error("the store is not read") }
            assertEquals(emptyList<String>(), calls)
            runCurrent()
            assertEquals(listOf("discard"), calls)
            assertEquals(listOf(false), available)
            assertNull(consent.sendTo())
        }

    @Test
    fun optedOutAtStartNeverInitializesAcra() =
        runTest {
            val consent = consent()
            consent.start(endpoint, backgroundScope, { available += it }) { Store(on = false) }
            assertEquals(emptyList<String>(), calls)
            runCurrent()
            assertEquals(listOf("discard"), calls)
            assertEquals(listOf(true), available)
            assertNull(consent.sendTo())
        }

    @Test
    fun consentAlreadyGivenInitializesAcraBeforeStartReturns() =
        runTest {
            val consent = consent()
            consent.start(endpoint, backgroundScope, { available += it }) { Store(on = true) }
            assertEquals(listOf("init"), calls)
            assertEquals(endpoint, consent.sendTo())
        }

    @Test
    fun optInInitializesOnceAndOptOutDisablesAndDiscards() =
        runTest {
            val store = Store(on = false)
            val consent = consent()
            consent.start(endpoint, backgroundScope, { available += it }) { store }
            runCurrent()
            calls.clear()

            store.choose(true, "test")
            runCurrent()
            store.choose(false, "test")
            runCurrent()
            assertNull(consent.sendTo())
            store.choose(true, "test")
            runCurrent()

            assertEquals(listOf("init", "enabled=false", "discard", "enabled=true"), calls)
            assertEquals(endpoint, consent.sendTo())
        }

    @Test
    fun optingInWhileReportsAreBeingDiscardedStartsAcraAfterwards() =
        runTest {
            val store = Store(on = false)
            consent().start(endpoint, backgroundScope, { available += it }) { store }
            store.choose(true, "test")
            assertEquals(emptyList<String>(), calls)
            runCurrent()
            assertEquals(listOf("discard", "init"), calls)
        }
}
