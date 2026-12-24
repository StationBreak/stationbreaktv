// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.crash

import android.app.Application
import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.acra.ACRA
import org.acra.config.CoreConfiguration
import org.acra.file.ReportLocator
import tv.stationbreak.core.ui.CrashReportConsentStore
import tv.stationbreak.core.ui.CrashReportConsents

private const val TAG = "SBCRASH"

/**
 * Opt-in crash reports (#96, Q-PRIV-1): ACRA, reporting to the owner's own endpoint, and only while the viewer has
 * agreed. In a build with no endpoint ([CrashReportEndpoint]) none of this starts. ACRA does not start either until the
 * viewer first agrees, so a viewer who never does has no crash handler of ours, no collected report and no file on
 * disk.
 * Turning it off stops collecting at once and deletes any report still waiting; a report is also checked against the
 * consent again just before it is sent ([CrashReportSender]).
 */
internal object CrashReporting {
    @Volatile private var running: CrashConsent? = null

    /** The sender ACRA uses: it sends only while there is an endpoint and consent. */
    fun sender(): CrashReportSender = CrashReportSender(endpointNow = { running?.sendTo() })

    /**
     * Starts crash reporting if [rawEndpoint] (the build's `CRASH_REPORT_URL`) is a usable endpoint, and tells the
     * consent store whether there is one, so the Settings sheet shows its switch only then. Call once, from `onCreate`.
     */
    fun start(
        app: Application,
        rawEndpoint: String,
        scope: CoroutineScope,
    ) {
        val consent = CrashConsent(AcraLibrary(app))
        running = consent
        consent.start(CrashReportEndpoint.parse(rawEndpoint), scope, CrashReportConsents::configure) {
            CrashReportConsents.get(app)
        }
    }
}

/** What [CrashConsent] asks of ACRA and of its files. */
internal interface CrashLibrary {
    /** Starts ACRA, which then collects. At most once in a process. */
    fun init()

    fun setEnabled(enabled: Boolean)

    /** Deletes every report not yet sent. Reads the disk, so never on the main thread. */
    fun discardWaitingReports()
}

private class AcraLibrary(
    private val app: Application,
) : CrashLibrary {
    /** What ACRA collects: the allowed fields only. No log, no shared preferences, no device id, no custom data. */
    override fun init() {
        ACRA.init(app, CoreConfiguration(reportContent = CrashReportBody.FIELDS))
        Log.i(TAG, "crash reports on")
    }

    override fun setEnabled(enabled: Boolean) = ACRA.errorReporter.setEnabled(enabled)

    override fun discardWaitingReports() {
        val locator = ReportLocator(app)
        (locator.approvedReports + locator.unapprovedReports).forEach { it.delete() }
    }
}

/** The viewer's consent, applied to [library]. */
@Suppress("InjectDispatcher") // The Application is the root: there is nothing to inject a dispatcher into.
internal class CrashConsent(
    private val library: CrashLibrary,
    private val main: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    @Volatile private var endpoint: CrashReportEndpoint? = null

    @Volatile private var consented = false

    private var started = false

    /** Where a report may go now: null without an endpoint or without consent. */
    fun sendTo(): CrashReportEndpoint? = if (consented) endpoint else null

    /**
     * With an [endpoint], follows the consent: the value now, then every change. Call on the main thread, where a
     * consent already given starts ACRA before this returns.
     */
    fun start(
        endpoint: CrashReportEndpoint?,
        scope: CoroutineScope,
        configure: (available: Boolean) -> Unit,
        consent: () -> CrashReportConsentStore,
    ) {
        configure(endpoint != null)
        this.endpoint = endpoint
        if (endpoint == null) {
            // A build with nowhere to send: whatever an earlier build left waiting is not kept.
            scope.launch(io) { library.discardWaitingReports() }
        } else {
            val enabled = consent().enabled
            scope.launch(main) { enabled.collect { apply(it) } }
        }
    }

    // Suspends until the reports are gone, so a quick "on again" cannot start ACRA while old ones still wait.
    private suspend fun apply(on: Boolean) {
        consented = on
        when {
            on && !started -> {
                started = true
                library.init()
            }

            on -> {
                library.setEnabled(true)
            }

            else -> {
                if (started) library.setEnabled(false)
                Log.i(TAG, "crash reports off")
                // Also when ACRA never started in this process: a report may be left from an earlier run.
                withContext(io) { library.discardWaitingReports() }
            }
        }
    }
}
