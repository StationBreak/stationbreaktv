// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.os.Process
import android.util.Log
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import tv.stationbreak.app.BuildConfig
import tv.stationbreak.app.appBuildOf
import tv.stationbreak.app.daySnapshotLine
import tv.stationbreak.app.lineupTimingProbeFor
import tv.stationbreak.app.standardOffsetMinutes
import tv.stationbreak.core.domain.DayStore
import tv.stationbreak.core.domain.FirstSync
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.SelectionStore
import tv.stationbreak.core.domain.ServerSettings
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.StayCurrentRequests
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.domain.kids.KidsLockView
import tv.stationbreak.core.domain.kids.KidsLockedChannelRepository
import tv.stationbreak.core.domain.kids.KidsLockedScheduleSource
import tv.stationbreak.core.domain.lineup.BuildProbes
import tv.stationbreak.core.domain.lineup.BuiltInChannelHoldings
import tv.stationbreak.core.domain.lineup.BuiltInChannelProperties
import tv.stationbreak.core.domain.lineup.BuiltInChannelReadiness
import tv.stationbreak.core.domain.lineup.BuiltInOnDemandCatalog
import tv.stationbreak.core.domain.lineup.BuiltInScheduleSource
import tv.stationbreak.core.domain.lineup.ChannelEditor
import tv.stationbreak.core.domain.lineup.ChannelHoldingsReader
import tv.stationbreak.core.domain.lineup.ChannelIdentityReader
import tv.stationbreak.core.domain.lineup.ChannelManager
import tv.stationbreak.core.domain.lineup.ChannelPropertiesReader
import tv.stationbreak.core.domain.lineup.ChannelReadiness
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.ChannelSwitchOns
import tv.stationbreak.core.domain.lineup.CollectionsAtSetup
import tv.stationbreak.core.domain.lineup.FillerSetting
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.HouseholdSetting
import tv.stationbreak.core.domain.lineup.InMemoryDays
import tv.stationbreak.core.domain.lineup.LineupEvent
import tv.stationbreak.core.domain.lineup.LineupRefresher
import tv.stationbreak.core.domain.lineup.LineupService
import tv.stationbreak.core.domain.lineup.LineupStore
import tv.stationbreak.core.domain.lineup.OnDemandCatalogReader
import tv.stationbreak.core.domain.lineup.PersistedDays
import tv.stationbreak.core.domain.lineup.ProLockedChannelRepository
import tv.stationbreak.core.domain.lineup.ProLockedHoldings
import tv.stationbreak.core.domain.lineup.ProLockedIdentities
import tv.stationbreak.core.domain.lineup.ProLockedIds
import tv.stationbreak.core.domain.lineup.ProLockedProperties
import tv.stationbreak.core.domain.lineup.ProLockedScheduleSource
import tv.stationbreak.core.domain.lineup.ProRevocation
import tv.stationbreak.core.domain.lineup.RebuildPending
import tv.stationbreak.core.domain.lineup.RestOfToday
import tv.stationbreak.core.domain.lineup.RestOfTodayService
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.lineup.ScheduleWarmer
import tv.stationbreak.core.domain.lineup.SharedSnapshots
import tv.stationbreak.core.domain.lineup.SyncActivity
import tv.stationbreak.core.domain.lineup.builder.BuiltInChannelPreviews
import tv.stationbreak.core.domain.lineup.builder.CatalogPicker
import tv.stationbreak.core.domain.lineup.builder.ChannelBuildManager
import tv.stationbreak.core.domain.lineup.builder.ChannelBuilder
import tv.stationbreak.core.domain.lineup.builder.ChannelPreviews
import tv.stationbreak.core.domain.lineup.builder.LibraryCatalogPicker
import tv.stationbreak.core.domain.lineup.builder.NewSeed
import tv.stationbreak.core.domain.lineup.builder.SourceLabels
import tv.stationbreak.core.domain.lineup.builder.newCustomId
import tv.stationbreak.core.domain.lineup.eitherWriting
import tv.stationbreak.core.domain.lineup.repair.LostRepairHook
import tv.stationbreak.core.domain.lineup.repair.Successors
import tv.stationbreak.core.domain.lineup.repair.TodayRepairer
import tv.stationbreak.core.domain.lineup.savedSelectionOf
import tv.stationbreak.core.domain.ondemand.OnDemandHandoff
import tv.stationbreak.core.domain.selection.AddLandings
import tv.stationbreak.core.domain.selection.FirstSyncLibraries
import tv.stationbreak.core.domain.selection.HoldExpiry
import tv.stationbreak.core.domain.selection.LibraryChoices
import tv.stationbreak.core.domain.selection.LibraryPasses
import tv.stationbreak.core.domain.selection.LibrarySelection
import tv.stationbreak.core.domain.selection.LibrarySelectionView
import tv.stationbreak.core.domain.selection.LibrarySetup
import tv.stationbreak.core.domain.selection.ResumeGate
import tv.stationbreak.core.domain.selection.SelectionConfig
import tv.stationbreak.core.domain.selection.SelectionReady
import tv.stationbreak.core.domain.selection.SelectionResume
import tv.stationbreak.core.domain.selection.ServerListings
import tv.stationbreak.core.domain.watched.PlayedSink
import tv.stationbreak.core.domain.watched.WatchedSetting
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library
import tv.stationbreak.data.library.FirstSyncRunner
import tv.stationbreak.data.library.RoomLibraryRepository
import tv.stationbreak.data.library.StayCurrent
import tv.stationbreak.data.settings.lineup.FileDayStore
import tv.stationbreak.data.settings.lineup.FileLineupStore
import javax.inject.Provider
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration

private const val TAG = "Lineup"

/**
 * The channel lineup (spec 12): its file store, the one service that owns it in memory, what features read it through,
 * and the refresher that keeps it current. The store is deliberately **not** given to the `SessionRepository` or any
 * `AccountCache`: signing out or a rejected session forgets the saved library, never the lineup (ruling 2).
 */
@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions") // One provider for each thing the lineup is made of.
internal object LineupModule {
    @Provides
    @Singleton
    fun lineupStore(
        @ApplicationContext context: Context,
    ): LineupStore = FileLineupStore(context)

    /**
     * The built days on disk (#480). Unlike the lineup it is a cache of the library: it is an `AccountCache`, composed
     * with the library's in [LibraryModule], so sign-out and a switch of account clear it, and the lineup's own
     * `forget` clears it too.
     */
    @Provides
    @Singleton
    fun dayStore(
        @ApplicationContext context: Context,
    ): DayStore = FileDayStore(context)

    /**
     * The built days kept on disk, so that a new process starts from the day the last one built (#480). Keyed on this
     * install, so no other build of the app reads days this one made; disabled when the install cannot be told.
     */
    @Provides
    @Singleton
    fun persistedDays(
        @ApplicationContext context: Context,
        store: DayStore,
    ): PersistedDays {
        val app = appBuildOf(BuildConfig.VERSION_CODE, installTimeOf(context)) ?: return PersistedDays.disabled()
        return PersistedDays(store, app) { Log.i(TAG, daySnapshotLine(it)) }
    }

    /** Whether the viewer's filler choices apply: read at each day build, so a flip of Pro reaches the next one. */
    internal fun fillersOnWith(pro: ProEntitlement): () -> Boolean = { pro.pro.value }

    // Events carry no ID, name or content, so their names are safe to log. The timings are numbers only. The probe is
    // debug builds only (null in release); it needs the schedule source, which needs this service, hence the Provider.
    @Provides
    @Singleton
    @Suppress("InjectDispatcher", "LongParameterList") // The probe's own scope: a root; and the service's ports.
    fun lineupService(
        store: LineupStore,
        library: LibraryRepository,
        days: DayStore,
        schedule: Provider<ScheduleSource>,
        builtIn: Provider<BuiltInScheduleSource>,
        pro: ProEntitlement,
    ): LineupService {
        val failed = CoroutineExceptionHandler { _, _ -> Log.w(TAG, "ProbeFailed") }
        val probeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + failed)
        val probe =
            lineupTimingProbeFor(
                BuildConfig.DEBUG,
                probeScope,
                { schedule.get() },
                { builtIn.get().airingNowhereCounts(it) },
            ) { Log.i(TAG, it) }
        return LineupService(
            store,
            library,
            Clock.System,
            { standardOffsetMinutes() },
            { Log.i(TAG, it.name) },
            { ms ->
                Log.i(TAG, "RefreshTookMs=$ms")
                probe?.onRefreshed()
            },
            derived = days,
            unknownSeries = { Log.i(TAG, "UnknownSeriesEpisodes=$it") },
            // What a save trimmed from the repair record to fit: counts only.
            trimmed = { fixes, covering, selection ->
                Log.i(TAG, "RepairsTrimmed fixes=$fixes coveringFixes=$covering selection=$selection")
            },
            // The rules formats of the stored lineup, once, at its first read, and how many the read upgraded: counts
            // only (ADR-0026, the gate check, until the diagnostics screen shows them).
            rulesFormats = { Log.i(TAG, it.line()) },
            // The viewer's filler choices stay stored while Pro is off and apply again with it (#1836).
            fillersOn = fillersOnWith(pro),
        )
    }

    /**
     * The lineup features read: the service's, with what Kids Mode hides left out while it is on (#789). Anything that
     * must see the whole lineup (the editor, the builder, the properties) takes the service itself.
     */
    @Provides
    fun channelRepository(
        service: LineupService,
        lock: KidsLockView,
        pro: ProEntitlement,
    ): ChannelRepository = KidsLockedChannelRepository(ProLockedChannelRepository(service, pro), lock)

    /** The customs a refund locked, read from the whole lineup (#99): what the schedule leaves out while Pro is off. */
    @Provides
    @Singleton
    fun proLockedIds(
        pro: ProEntitlement,
        library: LibraryRepository,
        service: LineupService,
    ): ProLockedIds = ProLockedIds(pro, library, service)

    /** What a refund does to the starters (#99, ADR-0023); started by [ProRevocationWatch] at app start. */
    @Provides
    @Singleton
    fun proRevocation(
        service: LineupService,
        settings: ServerSettings,
    ): ProRevocation = ProRevocation(service) { settings.loadPlayableLibraries() }

    /** The "Use my collections" flag, read by the Channels screen. */
    @Provides
    fun householdSetting(service: LineupService): HouseholdSetting = service

    @Provides
    fun fillerSetting(service: LineupService): FillerSetting = service

    /** What the viewer chose for the titles they have played, per channel (#95). */
    @Provides
    fun watchedSetting(service: LineupService): WatchedSetting = service

    /** Where a sync run leaves the titles the viewer played (#95). */
    @Provides
    fun playedSink(service: LineupService): PlayedSink = service

    /** The "Use my collections" switch at library selection (onboarding). */
    @Provides
    fun collectionsAtSetup(service: LineupService): CollectionsAtSetup = service

    /**
     * How features change the lineup (spec 21): through the service's lock, with the playable libraries the viewer
     * chose (spec 26: none while the selection is gone, never one being added).
     */
    @Provides
    @Singleton
    fun channelEditor(
        service: LineupService,
        settings: ServerSettings,
        switchOns: ChannelSwitchOns,
        pro: ProEntitlement,
    ): ChannelEditor = ChannelManager(service, pro, switchOns) { settings.loadPlayableLibraries() }

    /**
     * The channels the viewer switched on that are getting ready, and the notice that they are ready (#776): one for
     * the whole app, on the [AppScope] that outlives any screen. Only the channel manager tells it of a switch-on.
     */
    @Provides
    @Singleton
    fun channelReadiness(
        schedule: ScheduleSource,
        library: LibraryRepository,
        clock: Clock,
        @AppScope scope: CoroutineScope,
    ): BuiltInChannelReadiness = BuiltInChannelReadiness(schedule, clock, scope, library.activeAccount())

    @Provides
    fun channelReadinessView(readiness: BuiltInChannelReadiness): ChannelReadiness = readiness

    @Provides
    fun channelSwitchOns(readiness: BuiltInChannelReadiness): ChannelSwitchOns = readiness

    /** The draw of a new channel's or a reshuffle's seed: 64 bits from the platform's secure random source. */
    @Provides
    @Singleton
    fun newSeed(): NewSeed = NewSeed.secure()

    /**
     * The server's libraries for [account], by the names the server gives them: the one existing current-state read
     * (ruling 13), through the signed-in session, and only when that session is [account]'s. Null when there is none
     * or the server can't be reached.
     */
    private suspend fun serverLibraries(
        sessions: SessionRepository,
        server: MediaServer,
        account: LibraryAccount,
    ): List<Library>? {
        val session = sessions.current.value ?: return null
        val ours = session.server.id == account.server && session.userId == account.user
        return if (ours) server.libraries(session).getOrNull() else null
    }

    /** What the builder's source pickers read (spec 22): the saved library, and the server's library names. */
    @Provides
    @Singleton
    fun catalogPicker(
        library: LibraryRepository,
        sessions: SessionRepository,
        server: MediaServer,
        settings: ServerSettings,
    ): CatalogPicker {
        val libraries: suspend (LibraryAccount) -> List<Library>? = { serverLibraries(sessions, server, it) }
        // The chosen libraries, not the playable ones: the picker takes null as "no filter", so a gone selection
        // (nothing playable) would list every library on the server.
        return LibraryCatalogPicker(library, libraries) { settings.loadLibraries() }
    }

    /** How features build channels (spec 22): through the service's lock, with the sources' words from the pickers. */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // One port for each thing the builder reads, and the entitlement.
    fun channelBuilder(
        service: LineupService,
        newSeed: NewSeed,
        library: LibraryRepository,
        sessions: SessionRepository,
        server: MediaServer,
        pro: ProEntitlement,
    ): ChannelBuilder {
        val labels = SourceLabels(library) { serverLibraries(sessions, server, it) }
        return ChannelBuildManager(service, pro, newSeed, { newCustomId() }, labels::invoke, labels::studios)
    }

    /**
     * What a channel's properties screen reads (#631): the lineup, the catalog and the schedule's hidden reason, with
     * the sources' words from the same lookups the builder's open uses.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // One port for each thing the sheet reads.
    fun builtInChannelProperties(
        service: LineupService,
        library: LibraryRepository,
        schedule: ScheduleSource,
        sessions: SessionRepository,
        server: MediaServer,
        holdings: ChannelHoldingsReader,
    ): BuiltInChannelProperties {
        val labels = SourceLabels(library) { serverLibraries(sessions, server, it) }
        return BuiltInChannelProperties(service, library, schedule, labels::invoke, labels::studios, holdings)
    }

    @Provides
    fun channelProperties(
        properties: BuiltInChannelProperties,
        locked: ProLockedIds,
    ): ChannelPropertiesReader = ProLockedProperties(properties, locked)

    /**
     * Who each channel is (#777), for the guide's channel box the moment focus reaches it: the properties reader's own
     * recipe, rules and lookups, so the box and the sheet word a channel the same way.
     */
    @Provides
    fun channelIdentities(
        properties: BuiltInChannelProperties,
        locked: ProLockedIds,
    ): ChannelIdentityReader = ProLockedIdentities(properties, locked)

    /**
     * What a channel holds today (#757), for the guide's channel box and the properties sheet: one reader, so the two
     * show the same value. The titles are named by the library's own title lookup, the one the sheet's source labels
     * use. A custom channel a refund locked holds nothing (#1063).
     */
    @Provides
    @Singleton
    @Suppress("InjectDispatcher") // The reader's own work, off the main thread, as the schedule source's is.
    fun channelHoldings(
        source: BuiltInScheduleSource,
        library: LibraryRepository,
        locked: ProLockedIds,
    ): ChannelHoldingsReader = ProLockedHoldings(BuiltInChannelHoldings(source, library, Dispatchers.Default), locked)

    /** The ask the On Demand browse makes of live TV, shared by both screens (#1920). */
    @Provides
    @Singleton
    fun onDemandHandoff(): OnDemandHandoff = OnDemandHandoff()

    /** What the On Demand area lists (ADR-0041): each channel's day as titles, read from the days already built. */
    @Provides
    @Singleton
    @Suppress("InjectDispatcher") // The reader's own work, off the main thread, as the holdings reader's is.
    fun onDemandCatalog(
        source: BuiltInScheduleSource,
        library: LibraryRepository,
    ): OnDemandCatalogReader = BuiltInOnDemandCatalog(source, library, Dispatchers.Default)

    /**
     * The library snapshots the schedule source and the channel preview share (spec 22): a preview of a draft reads no
     * cut-off again that the lineup's days have read. Reads run in a scope of their own, not in a caller.
     */
    @Provides
    @Singleton
    @Suppress("InjectDispatcher") // A root scope for the snapshot reads, with nothing to inject a dispatcher into.
    fun sharedSnapshots(): SharedSnapshots = SharedSnapshots(CoroutineScope(SupervisorJob() + Dispatchers.Default))

    /** What a channel being built would air (spec 22): the real scheduler over the shared snapshots. */
    @Provides
    @Singleton
    fun channelPreviews(
        service: LineupService,
        library: LibraryRepository,
        shared: SharedSnapshots,
        settings: ServerSettings,
        pro: ProEntitlement,
    ): ChannelPreviews = BuiltInChannelPreviews(service, library, shared, pro) { settings.loadPlayableLibraries() }

    @Provides
    @Singleton
    @Suppress("LongParameterList") // What the source reads, and the sign-out's hold on its days (#1416).
    fun builtInScheduleSource(
        persisted: PersistedDays,
        service: LineupService,
        library: LibraryRepository,
        settings: ServerSettings,
        shared: SharedSnapshots,
        memory: InMemoryDays,
    ): BuiltInScheduleSource =
        // The timings are numbers only: day index, milliseconds and counts, never an ID or a title.
        BuiltInScheduleSource(
            service,
            library,
            timed = { day, ms -> Log.i(TAG, "NextDayBuild day=$day ms=$ms") },
            built = {
                Log.i(
                    TAG,
                    "DayBuild day=${it.day} ms=${it.ms} snapshotsMs=${it.snapshotsMs} poolsMs=${it.poolsMs} " +
                        "channels=${it.channels} poolsCpuMs=${it.poolsCpuMs} " +
                        "snapshotsProcCpuMs=${it.snapshotsProcCpuMs} " +
                        "poolsProcCpuMs=${it.poolsProcCpuMs} gcCount=${it.gcCount} gcBlockMs=${it.gcBlockMs} " +
                        "snapshot=${it.snapshot} evaluations=${it.evaluations} allocKb=${it.allocKb} " +
                        "diskMs=${it.diskMs} inputsMs=${it.inputsMs} reused=${it.reused} reuseMs=${it.reuseMs} " +
                        it.reuseMisses,
                )
            },
            laidOut = { day, ms -> Log.i(TAG, "DayLayout day=$day ms=$ms") },
            probes =
                BuildProbes(
                    threadCpuNanos = { Debug.threadCpuTimeNanos() },
                    processCpuMs = { Process.getElapsedCpuTime() },
                    gcCount = { runtimeStat("art.gc.gc-count") },
                    gcBlockMs = { runtimeStat("art.gc.blocking-gc-time") },
                    allocatedBytes = { runtimeStat("art.gc.bytes-allocated") },
                ),
            persisted = persisted,
            shared = shared,
            // One lock-free read of the stored selection (spec 26): the chosen libraries, their seq and reset seq, and
            // the playable ones. The source hands the seqs on to the service's prune and trim.
            saved = savedSelectionOf(settings),
        ).also(memory::held)

    /**
     * The schedule features read (live TV, the guide, the channel screen's reasons, setup's cheer): the built-in
     * source's, with what Kids Mode hides left out while it is on (#789), so nothing can tune a hidden channel. The
     * warmer, the repairer and the selection take the built-in source itself.
     */
    @Provides
    fun scheduleSource(
        source: BuiltInScheduleSource,
        lock: KidsLockView,
        locked: ProLockedIds,
    ): ScheduleSource = ProLockedScheduleSource(KidsLockedScheduleSource(source, lock), locked)

    /**
     * Builds the schedule's days ahead of the tune that needs them (#392). The builds are the source's own, at the
     * normal priority: a tune that meets one joins it, and must not wait on a slower thread than its own.
     */
    @Provides
    @Singleton
    fun scheduleWarmer(
        source: BuiltInScheduleSource,
        service: LineupService,
        library: LibraryRepository,
    ): ScheduleWarmer = ScheduleWarmer(source, service, library, Clock.System)

    /**
     * Whether a sync is writing the saved library (#434, #480): the first sync, or the quiet stay-current runs of the
     * process's one `StayCurrent`. One signal, so the refresher's one rule covers both. Both flows must be the
     * runners' own, the same instances the workers run: a copy would never turn on.
     */
    @Provides
    fun syncActivity(
        firstSync: FirstSyncRunner,
        stayCurrent: StayCurrent,
    ): SyncActivity = eitherWriting(firstSync.running, stayCurrent.runner.running)

    /**
     * The repair engine (spec 26): one per process, as its calls take turns on one lock. Its successors are the
     * library's own conservative matches of an item that came back under a new id; its stored seq is the one the
     * settings keep after a sign-out, for a setup; its household list is the store the library's overlay reads (#1611).
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // What the repairer reads, one for one.
    fun todayRepairer(
        service: LineupService,
        source: BuiltInScheduleSource,
        library: LibraryRepository,
        settings: ServerSettings,
        room: RoomLibraryRepository,
        overrides: HouseholdOverrideStore,
    ): TodayRepairer =
        repairerOf(service, source, library, settings, overrides).also {
            checkHoldGuard(room.holdClockGuard, it.pauseHold)
        }

    /** [todayRepairer]'s own, without the library cache its hold guard is checked against. */
    fun repairerOf(
        service: LineupService,
        source: BuiltInScheduleSource,
        library: LibraryRepository,
        settings: ServerSettings,
        overrides: HouseholdOverrideStore,
    ): TodayRepairer =
        TodayRepairer(
            service,
            source,
            library,
            Successors { a, l, g -> library.successors(a, l, g) },
            household = overrides::load,
        ) {
            settings.loadSelectionSeq()
        }

    /**
     * The library cache's hold-expiry clock guard must be no longer than the pause hold the repairer is configured
     * with (spec 26, Task 4.5): a forward clock jump the guard lets through then ends a hold at most its pause early,
     * never inside the pinned programme. Checked once, where the repairer is built.
     */
    fun checkHoldGuard(
        guard: Duration,
        pauseHold: Duration,
    ) {
        require(guard <= pauseHold) { "The hold-expiry clock guard is longer than the pause hold" }
    }

    /**
     * The one writer of the library selection (spec 26, Part 4): onboarding's setup, the Settings changes, the landing
     * of an added library and the resume at start all go through it. Its events are names only, and the resume's time
     * and each change's times by step are numbers. Its restart asks for the add pass ([LibraryPasses], in
     * LibraryWorkModule). It is bound under [AppStart] only, as its resume opens the gate: everything else gets one of
     * its narrow ports. Its listings are followed on the [AppScope], which outlives any caller.
     */
    @Provides
    @Singleton
    @AppStart
    @Suppress("LongParameterList") // What the selection writes and asks, one for one.
    fun librarySelection(
        store: SelectionStore,
        library: LibraryRepository,
        server: MediaServer,
        sessions: SessionRepository,
        repairer: TodayRepairer,
        service: LineupService,
        source: BuiltInScheduleSource,
        passes: LibraryPasses,
        firstSync: FirstSync,
        stayCurrent: StayCurrentRequests,
        @AppStart gate: ResumeGate,
        @AppScope followScope: CoroutineScope,
    ): LibrarySelection =
        LibrarySelection(
            store,
            library,
            server,
            { sessions.current.value },
            repairer,
            service,
            source,
            passes,
            firstSync,
            stayCurrent,
            gate,
            SelectionConfig(),
            Clock.System,
            // How long the resume at start took: a number only. Logging is best effort.
            { ms -> runCatching { Log.i(TAG, "SelectionResumed ms=$ms") } },
            // How long each change took, by step (numbers only), so a slow step shows on a TV.
            { took -> runCatching { Log.i(TAG, took.line()) } },
            followScope = followScope,
        ) { Log.i(TAG, it.name) }

    /**
     * Whether the household's changes wait to be rebuilt into today (#1634): followed on the [AppScope], which outlives
     * the Lineup changes screen, and built at the app's start (#1817), so a change made before a screen asks counts.
     */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // The household, the accounts, the lineup, the repairer, the filler and the scope.
    fun rebuildPending(
        overrides: HouseholdOverrideStore,
        library: LibraryRepository,
        service: LineupService,
        repairer: TodayRepairer,
        fillers: FillerSetting,
        @AppScope scope: CoroutineScope,
    ): RebuildPending {
        val accounts = library.activeAccount()
        return RebuildPending(
            overrides,
            accounts,
            service,
            repairer,
            scope,
            Clock.System,
            { Log.i(TAG, it) },
            fillers.changes,
        )
    }

    /** The "Rebuild rest of today" action: the selection's own rebuild, under the selection's lock. */
    @Provides
    @Singleton
    fun restOfToday(
        @AppStart selection: LibrarySelection,
        pending: RebuildPending,
        library: LibraryRepository,
        fillers: FillerSetting,
        @AppScope scope: CoroutineScope,
    ): RestOfToday =
        RestOfTodayService(selection, pending, scope) { rebuild ->
            library.activeAccount().first()?.let { fillers.fromToday(it, rebuild) } ?: rebuild()
        }

    @Provides
    fun libraryChoices(
        @AppStart selection: LibrarySelection,
    ): LibraryChoices = selection

    /** The guide's and live's read-only side of the selection: its stored choice and nothing else. */
    @Provides
    fun librarySelectionView(
        @AppStart selection: LibrarySelection,
    ): LibrarySelectionView = selection

    @Provides
    fun librarySetup(
        @AppStart selection: LibrarySelection,
    ): LibrarySetup = selection

    /** The add pass's side of the selection (Task 4.4b). */
    @Provides
    fun addLandings(
        @AppStart selection: LibrarySelection,
    ): AddLandings = selection

    /** The first sync's library set, written under the selection's lock (Task 4.4b). */
    @Provides
    fun firstSyncLibraries(
        @AppStart selection: LibrarySelection,
    ): FirstSyncLibraries = selection

    /** Stay current's listings, followed by the selection (Task 4.5). */
    @Provides
    fun serverListings(
        @AppStart selection: LibrarySelection,
    ): ServerListings = selection

    /** Stay current's expiry of ended holds after its incremental pass completed, run by the selection (Task 4.5). */
    @Provides
    fun holdExpiry(
        @AppStart selection: LibrarySelection,
    ): HoldExpiry = selection

    /** The resume at start, which the app's start alone runs: qualified, so nothing else can inject it. */
    @Provides
    @AppStart
    fun selectionResume(
        @AppStart selection: LibrarySelection,
    ): SelectionResume = selection

    /**
     * The seam every selection operation and library worker waits on. It is its own object, opened by the selection's
     * resume and by the app's start whatever happened, so a selection that could not even be built never leaves
     * onboarding or the guide waiting.
     */
    @Provides
    @Singleton
    @AppStart
    fun resumeGate(): ResumeGate = ResumeGate()

    /** What features and workers wait on: the gate as a [SelectionReady] only, which cannot open it. */
    @Provides
    fun selectionReady(
        @AppStart gate: ResumeGate,
    ): SelectionReady = SelectionReady { gate.await() }

    /**
     * A stay-current run soon, for a library whose unproven add was set back to be read again (spec 26): the open
     * trigger's own entry, so its rules (not while a sync runs, not before the first sync ended) hold. The provider is
     * lazy: stay current's runner follows the selection's listings and expires its holds (Task 4.5), so the two need
     * each other.
     *
     * `onOpen` drops a request that comes while a run is going (it queues nothing then). That loses nothing: the
     * set-back library carries a durable rewalk mark in the cache, and the next run that gets past the first-sync gate
     * (the next open, or the periodic run) reads it.
     */
    @Provides
    @Singleton
    @Suppress("InjectDispatcher") // A root scope for the request, which only enqueues; nothing to inject one into.
    fun stayCurrentRequests(stayCurrent: Provider<StayCurrent>): StayCurrentRequests {
        val failed = CoroutineExceptionHandler { _, _ -> Log.w(TAG, "StayCurrentRequestFailed") }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + failed)
        return StayCurrentRequests { scope.launch { stayCurrent.get().onOpen() } }
    }

    /** Follows the account the saved library holds and the libraries the user ticked, as the sync does. */
    @Provides
    @Singleton
    @Suppress("LongParameterList") // The lineup, the library, the sync signal, the repairer and the selection's seq.
    fun lineupRefresher(
        service: LineupService,
        library: LibraryRepository,
        settings: ServerSettings,
        sync: SyncActivity,
        repairer: TodayRepairer,
        @AppStart selection: LibrarySelection,
        overrides: HouseholdOverrideStore,
    ): LineupRefresher {
        val report: (LineupEvent) -> Unit = { Log.i(TAG, it.name) }
        // After a run that wrote the library, and once after the start check, the blocks whose item left it are
        // repaired for today (spec 26). The repairer reads the playable libraries itself, under its lock, from the
        // schedule source's saved selection.
        val now = { Clock.System.now().toEpochMilliseconds() }
        val afterSync = LostRepairHook(repairer::repairLost, now, report) { Log.i(TAG, it) }
        // The playable libraries: none while the selection is gone, never one being added.
        val playable: suspend () -> Set<ItemId>? = { settings.loadPlayableLibraries() }
        // The selection's seq, published once each change is saved: a change of it is a trigger (spec 26).
        return LineupRefresher(
            service,
            library,
            playable,
            sync,
            selection.selectionChanges,
            afterSync = afterSync::invoke,
            selectionOwner = { settings.loadSelection()?.owner },
            householdChanges = overrides.changes,
            report = report,
        )
    }
}

/**
 * When this install of the app was made (`PackageInfo.lastUpdateTime`), or null when it cannot be told: then the days
 * are not kept on disk at all.
 */
@Suppress("TooGenericExceptionCaught") // Any failure to tell the install means no days on disk, never a crash.
private fun installTimeOf(context: Context): Long? =
    try {
        val packages = context.packageManager
        val info =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packages.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION") // The only form before API 33.
                packages.getPackageInfo(context.packageName, 0)
            }
        info.lastUpdateTime
    } catch (_: Exception) {
        null
    }

/** A number from ART's runtime statistics, or -1 where the runtime does not give it (or not as a number). */
private fun runtimeStat(name: String): Long = Debug.getRuntimeStat(name)?.toLongOrNull() ?: -1L
