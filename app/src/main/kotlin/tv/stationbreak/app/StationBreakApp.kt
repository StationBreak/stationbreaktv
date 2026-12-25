// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import tv.stationbreak.app.chip.GraceEnder
import tv.stationbreak.app.crash.CrashReporting
import tv.stationbreak.app.di.AppStart
import tv.stationbreak.app.di.ProRevocationWatch
import tv.stationbreak.app.di.StoreStartup
import tv.stationbreak.core.domain.kids.KidsIdleFallback
import tv.stationbreak.core.domain.lineup.LineupRefresher
import tv.stationbreak.core.domain.lineup.RebuildPending
import tv.stationbreak.core.domain.lineup.ScheduleWarmer
import tv.stationbreak.core.domain.lineup.chip.PinGrace
import tv.stationbreak.core.domain.selection.ResumeGate
import tv.stationbreak.core.domain.selection.SelectionResume
import tv.stationbreak.core.playback.probe.DeviceCapabilitiesCache
import tv.stationbreak.data.library.AddedLibrariesRunner
import tv.stationbreak.data.library.AddedLibrariesRunnerProvider
import tv.stationbreak.data.library.FirstSyncRunner
import tv.stationbreak.data.library.FirstSyncRunnerProvider
import tv.stationbreak.data.library.StayCurrent
import tv.stationbreak.data.library.StayCurrentProvider

private const val LINEUP_TAG = "Lineup"

/**
 * The Hilt root. The bindings live in `di/`; the server screen's ViewModel consumes `MediaServer` (F0.5).
 *
 * It also hands the sync workers what they run (spec 06, tasks 3.6 and 4.7; the add pass, spec 26). WorkManager
 * builds a worker itself, from its class name, so a worker cannot be injected; it asks the `Application` instead. The
 * graph is built on first use, so this is safe even if WorkManager starts a worker before `onCreate` has finished.
 */
@HiltAndroidApp
class StationBreakApp :
    Application(),
    FirstSyncRunnerProvider,
    StayCurrentProvider,
    AddedLibrariesRunnerProvider {
    /** What the sync workers reach the graph through. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface FirstSyncEntryPoint {
        fun firstSyncRunner(): FirstSyncRunner

        fun stayCurrent(): StayCurrent

        fun addedLibrariesRunner(): AddedLibrariesRunner

        fun lineupRefresher(): LineupRefresher

        fun scheduleWarmer(): ScheduleWarmer

        fun deviceCapabilities(): DeviceCapabilitiesCache

        fun kidsIdleFallback(): KidsIdleFallback

        fun proRevocationWatch(): ProRevocationWatch

        fun pinGrace(): PinGrace

        fun rebuildPending(): RebuildPending
    }

    /** The app's start's own reach into the graph: the selection's resume and the gate it opens, for nothing else. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface AppStartEntryPoint {
        @AppStart
        fun selectionResume(): SelectionResume

        @AppStart
        fun resumeGate(): ResumeGate
    }

    // Each time the app comes to the foreground (a launch, or returning from Home) keep the saved library current,
    // quietly (spec 06 Unit 4). Off the main thread; a configuration change does not fire it.
    @Suppress("InjectDispatcher") // The Application is the root: there is nothing to inject a dispatcher into.
    override fun onCreate() {
        super.onCreate()
        // The store's SDK listener is registered here, first, on the main thread and before any Activity exists: the
        // SDK only knows the Activities that resume after it registers, and a purchase needs one (#1218). The github
        // flavor does nothing.
        StoreStartup.start(this)
        // The handler is the last resort for the lineup refresher, which reports its own failures: anything that still
        // escapes is logged by name and does not crash the process.
        val failed = lineupFailureHandler { Log.w(LINEUP_TAG, it) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + failed)
        // Opt-in crash reports (#96): nothing starts unless this build has an endpoint and the viewer has agreed.
        CrashReporting.start(this, BuildConfig.CRASH_REPORT_URL, scope)
        ProcessLifecycleOwner.get().lifecycle.addObserver(ForegroundTrigger(scope) { stayCurrent().onOpen() })
        // The schedule's days are built ahead from the first time the app is in the foreground, not at process start:
        // a process WorkManager starts for the periodic sync has no screen and needs no day (#434). Coming back from
        // standby later, the warmer's waits did not run, so it looks again now.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            ForegroundTrigger(scope) {
                EntryPointAccessors
                    .fromApplication(this@StationBreakApp, FirstSyncEntryPoint::class.java)
                    .scheduleWarmer()
                    .foreground(scope)
            },
        )
        // A TV left with Kids Mode off goes back to it after a while with no key pressed (#789). A waiting coroutine
        // does not count the time the TV slept, so coming back to the foreground looks at the time again.
        val idle = graph().kidsIdleFallback()
        scope.launch { idle.run() }
        ProcessLifecycleOwner.get().lifecycle.addObserver(ForegroundTrigger(scope) { idle.recheck() })
        // The chip's PIN grace window (#991) ends at once when the app goes to the background or the screen turns off.
        endGraceWhenAway(graph().pinGrace())
        // The household's changes are seen from the start (#1817): the action to rebuild today's tail is on offer for a
        // change made before any screen asked for it. Built off the main thread, like the rest of the graph.
        scope.launch { graph().rebuildPending() }
        // The channel lineup follows the saved library: at start, and after each sync (spec 12), once per quiet sync
        // run, when its writing ends (#434). In a process WorkManager started for the sync, that refresh is best
        // effort: it starts as the worker's doWork returns, so the system may kill the then cached process before it
        // ends. The next open's start check then makes it (the content generation is durable). The worker does not
        // wait for it.
        // It reports its own failures, so nothing it does reaches this scope. Built off the main thread, like the rest
        // of the graph.
        // A refresh is background work that takes seconds on a slow TV, so it runs with a concurrency of one: at most
        // one thread of the default pool at a time, not the whole pool. That limits how many cores it takes. It does
        // not lower the OS priority of the thread it runs on.
        val lineupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1) + failed)
        scope.launch {
            val graph = EntryPointAccessors.fromApplication(this@StationBreakApp, FirstSyncEntryPoint::class.java)
            // The library selection resumes first (spec 26): it repairs what a crash left between a save and the
            // library cache, and every selection operation and library worker waits for it. Its gate opens however it
            // went, even when the selection could not be built.
            // The refresher then starts from the selection as resumed, so its start check plans that one.
            val start = EntryPointAccessors.fromApplication(this@StationBreakApp, AppStartEntryPoint::class.java)
            resumeSelection({ start.selectionResume() }, start.resumeGate()) { Log.w(LINEUP_TAG, it) }
            graph.lineupRefresher().start(lineupScope)
            // A verified refund returns the starters to their defaults (#99); the app scope outlives this block.
            graph.proRevocationWatch().start(scope)
        }
        // The codec probe walks the device's decoder list and takes seconds on a slow TV: do it now, off the main
        // thread, so the first screen that plays finds it done (spec 13). It reports no failure of its own.
        scope.launch {
            EntryPointAccessors
                .fromApplication(this@StationBreakApp, FirstSyncEntryPoint::class.java)
                .deviceCapabilities()
                .get()
        }
    }

    // The ender listens to the process lifecycle, and to the screen turning off: a broadcast a receiver must be
    // registered in code for, and which lives as long as the process.
    private fun endGraceWhenAway(grace: PinGrace) {
        val ender = GraceEnder(grace)
        ProcessLifecycleOwner.get().lifecycle.addObserver(ender)
        val off =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) = ender.onBroadcast(intent.action)
            }
        val screenOff = IntentFilter(Intent.ACTION_SCREEN_OFF)
        ContextCompat.registerReceiver(this, off, screenOff, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun graph() = EntryPointAccessors.fromApplication(this, FirstSyncEntryPoint::class.java)

    override fun firstSyncRunner(): FirstSyncRunner = graph().firstSyncRunner()

    // The graph's one, so the open trigger, the on-open work and the periodic job share one runner and its gate.
    override fun stayCurrent(): StayCurrent = graph().stayCurrent()

    // The graph's one, so its landing retries per stamp are counted for the life of the process (spec 26).
    override fun addedLibrariesRunner(): AddedLibrariesRunner = graph().addedLibrariesRunner()
}
