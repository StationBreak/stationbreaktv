// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.LibraryStatus
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.SyncNow
import tv.stationbreak.core.domain.SyncNowState
import tv.stationbreak.core.domain.SyncState
import tv.stationbreak.core.domain.details.LogoCache
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.hours.HoursEdit
import tv.stationbreak.core.domain.hours.HoursOfOperation
import tv.stationbreak.core.domain.hours.HoursSchedule
import tv.stationbreak.core.domain.kids.KidsCap
import tv.stationbreak.core.domain.kids.KidsLock
import tv.stationbreak.core.domain.kids.KidsLockState
import tv.stationbreak.core.domain.kids.KidsPinRecovery
import tv.stationbreak.core.domain.kids.PinRecovery
import tv.stationbreak.core.domain.kids.PinResult
import tv.stationbreak.core.domain.lineup.ChannelEditor
import tv.stationbreak.core.domain.lineup.ChannelHoldings
import tv.stationbreak.core.domain.lineup.ChannelHoldingsReader
import tv.stationbreak.core.domain.lineup.ChannelIdentity
import tv.stationbreak.core.domain.lineup.ChannelIdentityReader
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.FillerSetting
import tv.stationbreak.core.domain.lineup.MovedChannel
import tv.stationbreak.core.domain.lineup.PlayKey
import tv.stationbreak.core.domain.lineup.PlayingAiring
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import tv.stationbreak.core.domain.lineup.RestOfToday
import tv.stationbreak.core.domain.lineup.RestOfTodayStatus
import tv.stationbreak.core.domain.lineup.ScheduleBuild
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import tv.stationbreak.core.domain.lineup.builder.CatalogPicker
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.domain.lineup.onGuide
import tv.stationbreak.core.domain.selection.ChoiceView
import tv.stationbreak.core.domain.selection.LibrarySelectionView
import tv.stationbreak.core.domain.store.ProOffer
import tv.stationbreak.core.domain.store.StoreEntitlement
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.ui.ProgramText
import tv.stationbreak.core.ui.chip.ChipSubject
import tv.stationbreak.core.ui.chip.TitleChipPort
import tv.stationbreak.core.ui.timings.TuneTimingsPort
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Holds the program guide (spec 17): loads the schedule window, keeps focus and the viewport, fetches the details of
 * the focused program after a short dwell, ticks the clock, and asks for the channel to be tuned.
 *
 * What the grid draws is one [GuideSnapshot]: the [GuideState] and the focus, replaced together in a single assignment,
 * so a collector that conflates (a Compose frame) can never read a model from one moment and a focus from another. A
 * screen reads [snapshot] and derives each cell's "focused" from it. The focus is by identity ([GuideFocus]), and a
 * published one always resolves with `indexOf` in the snapshot's model. The details [panel] is a flow of its own, so a
 * key press does not recompose the grid.
 *
 * Each [open] starts a session that [close] (or the next [open]) ends; the session owns the clock tick, the fill-in,
 * the extensions and every details request, so nothing runs while the guide is closed. State is read and written on
 * [main] only, the thread the keys arrive on, so it needs no lock. The schedule is read and the model built on
 * [dispatcher], so a key press never waits on a rebuild; what comes back is checked against the session and the grid
 * as they are by then.
 */
@Suppress("TooManyFunctions", "LongParameterList", "LargeClass") // One session's steps, each small; its ports.
@HiltViewModel
internal class GuideViewModel
    internal constructor(
        private val schedule: ScheduleSource,
        private val details: ProgramDetailsCache,
        private val clock: Clock,
        private val dispatcher: CoroutineDispatcher,
        /** The lineup, watched for a change while channel management shows and just after (spec 21). */
        private val lineup: ChannelRepository,
        /** Whether this build writes the guide's measurement line (Task 9); the app decides, per build type. */
        val measure: Boolean = false,
        /** Where the one line about a lineup watch that ended by an error goes; numbers only. */
        private val log: (String) -> Unit = {},
        /**
         * The stored library selection (spec 26). While it is gone (the server lists none of the chosen libraries) the
         * screen says so where the grid goes, and the focus stays on the menu row, where Settings leads to Libraries.
         */
        private val selection: StateFlow<ChoiceView?> = MutableStateFlow(null),
        /** Sync now (spec 26, Part 5), which the Settings panel's row starts and whose state it shows. */
        private val sync: SyncNow = SyncNow.None,
        /** The details panel's logos (#723): decoded, or null for none. */
        private val logos: GuideLogos = GuideLogos.None,
        /** What a channel holds (#757), read for the channel box once focus has rested on a channel. */
        private val holdings: ChannelHoldingsReader = ChannelHoldingsReader.None,
        /** Who each channel is (#777), for the channel box at once: its tag line and tags. */
        private val identities: ChannelIdentityReader = ChannelIdentityReader.None,
        /** The Kids Mode lock (#789): while it is on, channel management and a channel's properties stay shut. */
        private val kids: KidsLock,
        /** Starts the Kids Mode PIN's reset with a server administrator's approval (#789); see [recoverPin]. */
        private val recoverPin: () -> Flow<PinRecovery> = { emptyFlow() },
        /** The stored hours schedule (#789, Pro), for the Settings sheet's hours screen. */
        private val storedHours: Flow<HoursSchedule> = emptyFlow(),
        /** Whether Pro is unlocked (#789): without it the hours screen is a notice and a save is refused. */
        private val pro: StateFlow<Boolean> = MutableStateFlow(false),
        /** Saves the hours schedule ([HoursOfOperation.edit]), which says why when it cannot. */
        private val editHours: suspend (HoursSchedule) -> HoursEdit = { HoursEdit.ProRequired },
        /** What this build offers for Pro (#99): the Settings row's words and screen follow it. */
        val offer: ProOffer = ProOffer.Store,
        /** Whether the store can be bought from (#99): off, the Pro row is not on the sheet. */
        val storeAvailable: StateFlow<Boolean> = MutableStateFlow(false),
        /** The channels moved to their band's floor that the viewer has not been told of (#1107): a read only. */
        private val peekMoved: suspend () -> List<MovedChannel> = { emptyList() },
        /** The viewer has dismissed the moved-channel note (#1107): true once it is saved, false and still pending. */
        private val acknowledgeMoved: suspend () -> Boolean = { true },
        /** Deletes the stored hours ([HoursOfOperation.clear]), for Turn off Family Mode with the settings cleared. */
        private val clearHours: suspend () -> Boolean = { true },
        /** The hide and age-gate chip (#991): what the Title entry opens, and the tags the panel draws from it. */
        val chip: TitleChipPort = TitleChipPort.None,
        /** The recent channel changes (#553): what the Settings row Channel change times lists. */
        val tuneTimings: TuneTimingsPort = TuneTimingsPort.None,
        /** The filler for every channel (#1821): what the Settings row Filler between shows reads and sets. */
        filler: GuideFiller = GuideFiller.None,
        /** Rebuilds the rest of today (#1852): what Refresh now asks for on leaving Settings. */
        private val restOfToday: RestOfToday? = null,
        /** The saved library's state: while its first sync runs, an empty guide says it is loading. */
        private val libraryStatus: Flow<LibraryStatus?> = emptyFlow(),
        /** Where all of the guide's state is read and written: the thread the keys arrive on. */
        private val main: CoroutineDispatcher = Dispatchers.Main.immediate,
    ) : ViewModel() {
        @Inject
        constructor(
            schedule: ScheduleSource,
            details: ProgramDetailsCache,
            clock: Clock,
            lineup: ChannelRepository,
            @GuideMeasured measure: Boolean,
            choices: LibrarySelectionView,
            syncNow: SyncNow,
            logos: LogoCache,
            holdings: ChannelHoldingsReader,
            identities: ChannelIdentityReader,
            kids: KidsLock,
            recovery: KidsPinRecovery,
            hours: HoursOfOperation,
            entitlement: ProEntitlement,
            offer: ProOffer,
            store: StoreEntitlement,
            library: LibraryRepository,
            editor: ChannelEditor,
            chip: TitleChipPort,
            tuneTimings: TuneTimingsPort,
            fillers: FillerSetting,
            catalog: CatalogPicker,
            restOfToday: RestOfToday,
        ) : this(
            schedule,
            details,
            clock,
            Dispatchers.Default,
            lineup,
            measure,
            { Log.w(LOG_TAG, it) },
            choices.selection,
            syncNow,
            CachedGuideLogos(logos),
            holdings,
            identities,
            kids,
            recovery::recover,
            hours.stored,
            entitlement.pro,
            hours::edit,
            offer,
            store.available,
            {
                library
                    .activeAccount()
                    .first()
                    ?.let { editor.peekMovedNotices(it) }
                    .orEmpty()
            },
            { library.activeAccount().first()?.let { editor.acknowledgeMoved(it) } ?: true },
            hours::clear,
            chip,
            tuneTimings,
            GuideFiller.of(fillers, library, catalog),
            restOfToday,
            library.activeStatus(),
        )

        private val shownSnapshot = MutableStateFlow(GuideSnapshot.Closed)
        private val shownKids = MutableStateFlow<KidsLockState?>(null)
        private var waitingAtOpen = false
        private val shownRefreshFailed = MutableStateFlow(false)
        private var refreshFailedTimer: Job? = null
        private val shownHours = MutableStateFlow(HoursSchedule.EMPTY)
        private val shownPanel = MutableStateFlow<CellDetails?>(null)
        private val shownHoldings = MutableStateFlow<ShownHoldings?>(null)
        private val shownIdentities = MutableStateFlow<Map<ChannelId, ChannelIdentity>>(emptyMap())
        private val shownMoved = MutableStateFlow<List<MovedChannel>>(emptyList())
        private val shownLibraries = MutableStateFlow<List<PickerEntry>>(emptyList())
        private val eventChannel = Channel<GuideEvent>(Channel.BUFFERED)

        /** The grid and its focus, always consistent with each other. */
        val snapshot: StateFlow<GuideSnapshot> = shownSnapshot.asStateFlow()

        /**
         * The details of the focused cell, filled in after [DWELL_MS] of staying on it, unless they are held. Its logo
         * comes with them at once when the logo is held decoded too, else whenever it arrives while the focus stays.
         */
        val panel: StateFlow<CellDetails?> = shownPanel.asStateFlow()

        /**
         * What the channel the focus rests on holds, once it has rested [DWELL_MS] on the channel column: null before
         * then, off the column, and for a channel that is off or has nothing today. Never another channel's.
         */
        internal val channelHoldings: StateFlow<ShownHoldings?> = shownHoldings.asStateFlow()

        /**
         * Who each channel is, read once a session opens (and again at each reload), with no rest on a channel: the
         * channel box draws its tag line and tags from it the moment focus reaches the column. Empty until the first
         * read; each map the reader gives replaces the last whole, and a read that fails keeps the last.
         */
        internal val channelIdentities: StateFlow<Map<ChannelId, ChannelIdentity>> = shownIdentities.asStateFlow()

        /**
         * The moved-channel note's rows (#1107), by new number, while the note is to be shown: read when the guide
         * opens, and only with Family Mode off (it is a grown-up's message, and shows the first time the guide opens
         * with the lock off). A read only: nothing is cleared until [movedDismissed]. Empty otherwise.
         */
        val movedNote: StateFlow<List<MovedChannel>> = shownMoved.asStateFlow()

        /**
         * The viewer dismissed the note (OK, Select or Back): it goes at once, and its acknowledgement is saved. A save
         * that fails leaves the notices pending, so the next time the guide opens it is shown again.
         */
        fun movedDismissed() {
            if (shownMoved.value.isEmpty()) return
            shownMoved.value = emptyList()
            CoroutineScope(dispatcher + SupervisorJob(root)).launch { acknowledgeMoved() }
        }

        /** Where Sync now stands, for the line beside the Settings panel's row (spec 26, Part 5). */
        val syncNowState: StateFlow<SyncNowState> = sync.state

        /** Select on the Settings panel's Sync now row: starts a sync, or nothing while one runs or Kids Mode is on. */
        fun syncNow(): Boolean = !kidsOn && sync.start()

        /** The stored hours schedule as it is now (#789): none until it has been read. */
        val hoursState: StateFlow<HoursSchedule> = shownHours.asStateFlow()

        /** The filler for every channel (#1821): what the Settings row shows. */
        val fillerState: StateFlow<FillerChoice> get() = fillerRow.shown

        /** A step on the Settings row Filler between shows: shown at once, and stored in order with the others. */
        fun chooseFiller(choice: FillerChoice) = fillerRow.choose(choice)

        /** The library the filler videos come from (#1854): what the Settings row Filler videos from shows. */
        val fillerLibraryState: StateFlow<CanonicalId?> get() = libraryRow.shown

        /** The server's libraries the viewer can pick, as last read ([loadFillerLibraries]); empty until then. */
        val fillerLibraries: StateFlow<List<PickerEntry>> get() = shownLibraries

        /** A step on the Settings row Filler videos from: shown at once, and stored in order with the others. */
        fun chooseFillerLibrary(library: CanonicalId?) = libraryRow.choose(library)

        /** Reads the server's libraries for the row; an unreachable server leaves the last read as it was. */
        suspend fun loadFillerLibraries() {
            listLibraries().takeIf { it.isNotEmpty() }?.let { shownLibraries.value = it }
        }

        /** True for a few seconds after a Refresh now that could not be saved (#1853): the guide says so, once. */
        val refreshFailed: StateFlow<Boolean> get() = shownRefreshFailed

        /** Refresh now, on leaving Settings after a change that waits for the next schedule (#1852). */
        fun refreshToday() {
            val rest = restOfToday ?: return
            // After the steps taken in Settings are stored, so the rebuild lays the choice that was made.
            CoroutineScope(main + SupervisorJob(root)).launch {
                fillerRow.settled()
                libraryRow.settled()
                if (rest.rebuild() in REFRESH_FAILED) showRefreshFailed()
            }
        }

        // One timer for the line: a second failure inside the seconds starts them again, not the first one's end.
        private fun CoroutineScope.showRefreshFailed() {
            refreshFailedTimer?.cancel()
            shownRefreshFailed.value = true
            refreshFailedTimer =
                launch {
                    delay(REFRESH_FAILED_MS.milliseconds)
                    shownRefreshFailed.value = false
                }
        }

        private val onDemandOffered = MutableStateFlow(false)

        /** Whether the menu has the On Demand row (#1920): the app gives a way in, and Pro is owned or offered. */
        fun offerOnDemand(offered: Boolean) {
            onDemandOffered.value = offered
        }

        /** Whether Pro is unlocked, as it is now (#789). */
        val proState: StateFlow<Boolean> get() = pro

        /**
         * Saves [schedule] as the hours (#789): what [HoursOfOperation.edit] says. While Kids Mode is on (or not yet
         * read) the Settings row is switched off, and nothing is saved: [HoursEdit.Unavailable].
         */
        suspend fun saveHours(schedule: HoursSchedule): HoursEdit {
            if (kidsOn) return HoursEdit.Unavailable
            return editHours(schedule)
        }

        /** The Kids Mode lock as it is now, or null until the stored lock has been read. */
        val kidsState: StateFlow<KidsLockState?> = shownKids.asStateFlow()

        /**
         * Whether Kids Mode is on, as it is now. Until the stored lock has been read (a moment after the guide is first
         * built) it fails closed and reads as on: every guard that blocks editing waits for the lock's own answer.
         */
        val kidsOn: Boolean get() = shownKids.value?.enabled ?: true

        /**
         * What the Kids Mode PIN pad asked for ([step]): the lock's answer, never anything of the PIN. A pad for
         * turning the lock on sets the first PIN and then turns the lock on with it.
         */
        suspend fun submitPin(step: PinSubmit): PinResult =
            when (step) {
                is PinSubmit.SetFirst -> setFirstPin(step.pin)
                is PinSubmit.TurnOff -> kids.disable(step.pin)
                is PinSubmit.CheckOld -> kids.verify(step.pin)
                is PinSubmit.ChangeTo -> kids.changePin(step.old, step.new)
                is PinSubmit.SetCap -> kids.setCap(step.cap, step.pin)
                is PinSubmit.RemovePin -> kids.removePin(step.pin)
                is PinSubmit.TurnOffFamily -> turnOffFamily(step)
            }

        // Family Mode is off for good first; the hours are deleted after it, so a failed delete leaves them inert.
        private suspend fun turnOffFamily(step: PinSubmit.TurnOffFamily): PinResult {
            val done = kids.exitFamilyMode(step.pin, step.clearSettings)
            return if (done == PinResult.Ok && step.clearSettings && !clearHours()) PinResult.HoursNotCleared else done
        }

        /**
         * The PIN's reset (#789): collecting the flow starts a Quick Connect request for a server administrator to
         * approve, and cancelling the collector stops it. Its last state says how it ended.
         */
        fun resetPin(): Flow<PinRecovery> = recoverPin()

        /**
         * Changes the Kids Mode cap to [cap] with no PIN, which only a lock that is off allows (#993). Fails closed:
         * [PinResult.Unavailable], and nothing asked of the lock, until the stored lock has been read and whenever it
         * is on (a cap change then goes through the PIN pad, so a wrong PIN is never counted by a key press).
         */
        suspend fun setKidsCap(cap: KidsCap): PinResult {
            val lock = shownKids.value
            return if (lock == null || lock.enabled) PinResult.Unavailable else kids.setCap(cap, null)
        }

        private suspend fun setFirstPin(pin: String): PinResult {
            val set = kids.setPin(pin)
            return if (set == PinResult.Ok && !kids.enable()) PinResult.Unavailable else set
        }

        /** Select on Kids Mode while it is off with a PIN set: turns it on at once. */
        suspend fun enableKids(): Boolean = kids.enable()

        /**
         * The time a break must last on the grid to be a focus stop: a shorter one is drawn too narrow for its
         * label and Left, Right, Up and Down pass it by ([isNarrowBreak]). The screen sets it from its geometry; 0
         * until then, when every break is a stop.
         */
        var narrowBreakBelowMs: Long = 0L

        /** Things for the screen to do once, in order. Events from an ended session are dropped. */
        val events: Flow<GuideEvent> = eventChannel.receiveAsFlow()

        private val root = SupervisorJob()

        init {
            CoroutineScope(main + SupervisorJob(root)).launch { kids.state.collect { shownKids.value = it } }
            CoroutineScope(main + SupervisorJob(root)).launch {
                storedHours.flowOn(dispatcher).collect { shownHours.value = it }
            }
        }

        private val listLibraries = filler.libraries
        private val fillerScope = CoroutineScope(main + SupervisorJob(root))
        private val fillerRow = FillerRow(FillerChoice.Off, filler.stored, filler.set, fillerScope, dispatcher)
        private val libraryRow =
            FillerRow<CanonicalId?>(null, filler.library, filler.setLibrary, fillerScope, dispatcher)

        // Everything below is read and written on [main] only.
        private var session: CoroutineScope? = null
        private var window: ScheduleWindow? = null
        private var currentChannel: ChannelId? = null

        // What live is playing on [currentChannel], which the schedule's now cell gives way to until it ends (#556).
        private var playing: PlayingAiring? = null
        private var loaded = false
        private var tickJob: Job? = null
        private var dwellJob: Job? = null
        private var extensionJob: Job? = null
        private var extendedFrom = NEVER
        private var scrollAsked: Pair<ChannelId, Long>? = null

        // The lineup as channel management opened and as it stands, while that screen shows; null when it does not.
        private var lineupWatch: Job? = null
        private var lineupAtOpen: List<Triple<ChannelId, Int?, PlayKey>>? = null
        private var lineupNow: List<Triple<ChannelId, Int?, PlayKey>>? = null
        private var managing = false

        // Days were kept while channel management showed over a guide with no grid: the grid loads when it closes.
        private var daysLanded = false

        // How the sheet was opened when Select on Exit made Back leave regardless (see [selectOnMenu]); null otherwise.
        private var openerBeforeExit: Boolean? = null
        private var movedJob: Job? = null
        private var loadJob: Job? = null
        private var loadId = 0
        private var firstWindowMs = NO_MEASURE
        private val wrapHold = WrapHold()
        private var asked = 0
        private var applied = 0
        private var tickLag = 0L
        private var tickLate = 0L

        /**
         * Opens the guide with the cell on air now on [current] focused (or the first channel's, when unknown). [playing]
         * is what live is playing on it, shown as its now cell until that ends (#556); one for another channel is not
         * the playing channel's, and is ignored.
         */
        fun open(
            current: ChannelId?,
            playing: PlayingAiring? = null,
        ) {
            endSession()
            openerBeforeExit = null
            currentChannel = current
            this.playing = playing?.takeIf { it.channel == current }
            startWork(newSession())
            startMovedNote()
        }

        // The note of channels moved to their band's floor (#1107): decided once per opening, when the lock has been
        // read. With Family Mode on it waits for a later opening; with it off the notices are read, not cleared.
        // A reload of the grid does not start it again, nor end it.
        private fun startMovedNote() {
            movedJob?.cancel()
            shownMoved.value = emptyList()
            movedJob =
                CoroutineScope(main + SupervisorJob(root)).launch {
                    val lock = shownKids.first { it != null }
                    if (lock?.enabled == false) shownMoved.value = withContext(dispatcher) { peekMoved() }
                }
        }

        // What a session runs, at an open and again at each reload (which starts a fresh session): the first read,
        // build and fill-in, the lineup watch, and the library selection.
        private fun startWork(s: CoroutineScope) {
            // The flag is right from the first snapshot, not only once the collector below has run.
            shownSnapshot.value = shownSnapshot.value.copy(noLibraries = selection.value?.gone == true)
            // Listening before the first read: days kept while it runs are not missed.
            s.launch(start = CoroutineStart.UNDISPATCHED) { followDays(s) }
            startLoad(s)
            startWatch(s)
            s.launch { followSelection(s) }
            s.launch { followLibrary(s) }
            s.launch { followHoldings() }
            s.launch { followIdentities() }
        }

        // Every channel's identity: what needs no lookup at once, then the whole map. A read that fails keeps what the
        // box had.
        private suspend fun followIdentities() {
            try {
                identities.identities().flowOn(dispatcher).collect { shownIdentities.value = it }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Nothing more to show: the box keeps the identities it has.
            }
        }

        // The channel the focus is on while it is on the channel column; its holdings are read after a rest on it. A
        // move to another channel or off the column drops them at once, and ends a read still out. The follower
        // is part of the session, so a reload of the grid (which starts a new session) starts it again, and it reads
        // again; a change that reloads nothing is not seen until the focus moves.
        private suspend fun followHoldings() {
            shownSnapshot
                .map { snap -> snap.focus?.channel?.takeIf { snap.onChannel && snap.menu == null } }
                .distinctUntilChanged()
                .collectLatest { channel ->
                    shownHoldings.value = null
                    if (channel != null) {
                        delay(DWELL_MS.milliseconds)
                        showHoldings(channel)
                    }
                }
        }

        // Reads and shows [channel]'s holdings, and reads again when the broadcast day they were read for ends (the
        // new day's pool is another), for as long as the focus rests on the channel. A channel with nothing held has
        // no day to wait for.
        private suspend fun showHoldings(channel: ChannelId) {
            while (true) {
                val read = readHoldings(channel)
                currentCoroutineContext().ensureActive()
                shownHoldings.value = read?.let { ShownHoldings(channel, it) }
                val until = read?.validUntilMs?.takeIf { it != Long.MAX_VALUE } ?: return
                delay((until - nowMs()).coerceAtLeast(DWELL_MS).milliseconds)
            }
        }

        private suspend fun readHoldings(channel: ChannelId): ChannelHoldings? =
            try {
                withContext(dispatcher) { holdings.read(channel, clock.now()) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Nothing held, whatever went wrong: the box shows the channel as it did.
                null
            }

        // No libraries: the grid is not shown, so the focus goes to the menu row, on Settings. It stays on the menu
        // row (Down does nothing) until a library is chosen again.
        private suspend fun followSelection(s: CoroutineScope) {
            selection.collect { view ->
                val gone = view?.gone == true
                val current = shownSnapshot.value
                if (session === s) {
                    shownSnapshot.value =
                        when {
                            gone && current.menu == null -> current.toSettings().copy(noLibraries = true)
                            else -> current.copy(noLibraries = gone)
                        }
                }
            }
        }

        // Days kept while the guide shows no grid (it opened before the library was downloaded: Loading or Empty) load
        // the grid again, whoever built them: the lineup watch cannot see it, as the channels and their numbers did not
        // change, only what they hold, and the sync's end comes before the refresh that rebuilds the days (#1699).
        // While channel management shows, the grid loads when it closes ([daysLanded]).
        private suspend fun followDays(s: CoroutineScope) {
            schedule.daysKept.collect {
                when {
                    session !== s || !hasNoGrid() -> Unit
                    managing -> daysLanded = true
                    else -> reload(menu = shownSnapshot.value.menu)
                }
            }
        }

        // Whether the first library sync is running: an empty guide says it is loading then.
        private suspend fun followLibrary(s: CoroutineScope) {
            libraryStatus.flowOn(dispatcher).collect { status ->
                val filling = status?.state is SyncState.FirstSyncRunning
                val shown = shownSnapshot.value
                if (session === s && shown.filling != filling) shownSnapshot.value = shown.copy(filling = filling)
            }
        }

        private fun hasNoGrid() = shownSnapshot.value.state.let { it == GuideState.Empty || it == GuideState.Loading }

        // The one value: the flag the snapshot carries, set by [followSelection] and at each start of work.
        private fun noLibraries(): Boolean = shownSnapshot.value.noLibraries

        // The menu row, on Settings, with nothing left focused on the channel column: where the libraries are chosen.
        private fun GuideSnapshot.toSettings(): GuideSnapshot = copy(menu = GuideMenuEntry.Settings, onChannel = false)

        private fun newSession(): CoroutineScope {
            val fresh = CoroutineScope(main + SupervisorJob(root))
            session = fresh
            return fresh
        }

        // Runs the first read, build and fill-in of a session or of its reload.
        private fun startLoad(s: CoroutineScope) {
            val id = ++loadId
            // A reload has a grid on screen: it stays, with its focus, until a window with rows arrives.
            val keepsGrid = shownSnapshot.value.state is GuideState.Ready
            loadJob = s.launch { load(s, id, keepsGrid) }
        }

        /** How long the session's first schedule call took, in milliseconds, or -1 before it has returned (Task 9). */
        val windowMs: Long get() = firstWindowMs

        /** How often this session asked for more of the built schedule, for the measurement line (numbers only). */
        val extensionsAsked: Int get() = asked

        /** How many of this session's extensions reached the grid (one that lost a race is dropped). */
        val extensionsApplied: Int get() = applied

        /**
         * The most this session's ticks fell behind, in milliseconds: how many minutes earlier than the minute a tick
         * was due at the moment it showed was (0 normally; 60000 for a tick that read the clock a minute short). For
         * the measurement line, to settle on a device whether the panel's clock can lag (#440).
         */
        val tickLagMaxMs: Long get() = tickLag

        /**
         * The latest this session's ticks read the clock after the moment they were due, in milliseconds (a late
         * wake-up, or a wall clock ahead of the timer); 0 when none was late. Early reads are [tickLagMaxMs]'s.
         */
        val tickLateMaxMs: Long get() = tickLate

        /** Closes the guide and stops everything its session was doing. */
        fun close() {
            movedJob?.cancel()
            shownMoved.value = emptyList()
            endSession()
        }

        /**
         * One step of focus. Scrolling toward the end of what is loaded asks for more of what is already built, as the
         * clock does; so does a key that cannot move on at the end of a row, since more may have been built since.
         */
        fun move(
            direction: GuideDirection,
            repeat: Boolean = false,
            atMs: Long,
        ) {
            val current = shownSnapshot.value
            when {
                // A cell of a grid that is not shown is never moved to: the menu row takes the focus.
                current.menu == null && noLibraries() -> shownSnapshot.value = current.toSettings()

                current.menu != null -> moveOnMenu(current, current.menu, direction)

                current.onChannel -> moveOnChannel(current, direction, repeat, atMs)

                else -> moveOnGrid(current, direction, repeat, atMs)
            }
        }

        // On the channel column Up and Down move between the channels, staying on the column (the grid's own wrap and
        // held-key wait); Right goes back to the row's cell; Left has nowhere to go.
        private fun moveOnChannel(
            current: GuideSnapshot,
            direction: GuideDirection,
            repeat: Boolean,
            atMs: Long,
        ) {
            when (direction) {
                GuideDirection.Right -> shownSnapshot.value = current.copy(onChannel = false)
                GuideDirection.Left -> Unit
                GuideDirection.Up, GuideDirection.Down -> moveOnGrid(current, direction, repeat, atMs)
            }
        }

        // On the menu sheet Up and Down move between the entries (and stop at the ends); Left and Right do nothing.
        private fun moveOnMenu(
            current: GuideSnapshot,
            entry: GuideMenuEntry,
            direction: GuideDirection,
        ) {
            val step =
                when (direction) {
                    GuideDirection.Up -> -1
                    GuideDirection.Down -> 1
                    GuideDirection.Left, GuideDirection.Right -> 0
                }
            if (step != 0) {
                // About and Title are stops only while the sheet has those rows; an absent one is stepped over.
                generateSequence(entry.ordinal + step) { it + step }
                    .map { GuideMenuEntry.entries.getOrNull(it) }
                    .takeWhile { it != null }
                    .firstOrNull { it != null && current.hasRow(it) }
                    ?.let { shownSnapshot.value = current.withOpenerRestored().copy(menu = it) }
            }
        }

        private fun GuideSnapshot.hasRow(entry: GuideMenuEntry): Boolean =
            when (entry) {
                GuideMenuEntry.OnDemand -> onDemandOffered.value
                GuideMenuEntry.About -> aboutRow() != null
                GuideMenuEntry.Title -> titleCell() != null
                else -> true
            }

        // The opener the sheet had before Select on Exit changed it, if it did.
        private fun GuideSnapshot.withOpenerRestored(): GuideSnapshot =
            openerBeforeExit?.let { opener ->
                openerBeforeExit = null
                copy(menuByBack = opener)
            } ?: this

        // Up and Down on the grid wrap at the ends of the rows, a held key waiting at the end first. The menu sheet is
        // reached by Back and the Menu key only, so a guide with no cell to focus (nothing on) has nothing to do.
        private fun moveOnGrid(
            current: GuideSnapshot,
            direction: GuideDirection,
            repeat: Boolean,
            atMs: Long,
        ) {
            val ready = current.state as? GuideState.Ready
            val from = current.focus
            if (from == null || ready == null) return
            if (direction == GuideDirection.Left && current.leftGoesToChannel(narrowBreakBelowMs)) {
                // Where Left used to do nothing: onto the channel column, which names this row.
                shownSnapshot.value = current.copy(onChannel = true)
            } else if (direction == GuideDirection.Right && panForward(ready, from)) {
                // A cell that runs past the right edge: Right pans the range 30 minutes, the focus stays.
                Unit
            } else {
                val to = ready.model.move(from, direction, ready.nowMs, narrowBreakBelowMs)
                val wraps = ready.model.wrapped(from, to, direction)
                if (wrapHold.allows(wraps, repeat, atMs)) step(ready, from, to, direction)
            }
        }

        private fun panForward(
            ready: GuideState.Ready,
            from: GuideFocus,
        ): Boolean {
            val viewport = panForwardFrom(from, ready.model, ready.viewportStartMs) ?: return false
            val panned = ready.copy(viewportStartMs = viewport).also { publish(it, from) }
            session?.let { extendIfScrolledNearTheEnd(it, panned, from) }
            return true
        }

        private fun step(
            ready: GuideState.Ready,
            from: GuideFocus,
            to: GuideFocus,
            direction: GuideDirection,
        ) {
            val shown =
                if (to == from) {
                    ready
                } else {
                    val viewport = viewportStartFor(to, ready.model, ready.viewportStartMs, direction)
                    val row = ready.firstRowFor(to, ready.firstVisibleRow)
                    ready.copy(viewportStartMs = viewport, firstVisibleRow = row).also { publish(it, to) }
                }
            session?.let { extendIfScrolledNearTheEnd(it, shown, to) }
        }

        /**
         * Select on the focused cell: tunes its channel. On a cell on air now (a slate too) that is changing channel;
         * on a program that has not begun, or has ended but is still on the grid, it is the same: the channel plays
         * what is on it now (the hint says "Watch channel"), and the details panel already carries what Select once
         * opened. A later slate or unavailable cell has nothing to watch, so Select does nothing there.
         */
        fun select() {
            val current = shownSnapshot.value
            when {
                // About (the channel's properties) and Channels (channel management) edit the lineup: shut while
                // Kids Mode is on. The rows are still there, drawn inert, so the sheet's keys are as they were.
                current.menu != null && kidsOn && current.menu.editsLineup -> Unit

                current.menu != null -> selectOnMenu(current, current.menu)

                // No grid is shown without libraries: there is no cell or channel to act on.
                !noLibraries() -> selectOnGrid(current)
            }
        }

        // Select on the grid's focus, a cell or a channel.
        private fun selectOnGrid(current: GuideSnapshot) {
            val ready = current.state as? GuideState.Ready
            val located = current.focus?.let { ready?.model?.indexOf(it) }
            if (ready == null || located == null) return
            val row = ready.model.rows[located.first]
            if (current.onChannel) {
                // Properties can edit the channel: shut while Kids Mode is on.
                if (!kidsOn) eventChannel.trySend(GuideEvent.OpenChannelProperties(row.channel))
            } else {
                selectCell(row, row.cells[located.second], ready.nowMs)
            }
        }

        // The moment the grid shows, as the hint does: what OK does must be what the hint said. A cell on air tunes its
        // channel; a later or aired program asks first (SPEC Q21), and what it offers is the dialog's.
        private fun selectCell(
            row: GuideRow,
            cell: GuideCell,
            now: Long,
        ) {
            val timing = timingOf(cell, now)
            when {
                cell.kind != CellKind.Program && timing != ProgrammeTiming.OnAir -> Unit

                // The old grid stays up while a reload runs: a channel a known lineup has dropped is not tuned.
                lineupNow.orEmpty().let { on -> on.isNotEmpty() && on.none { it.first == row.channel } } -> Unit

                timing == ProgrammeTiming.OnAir -> eventChannel.trySend(GuideEvent.Tune(row.channel))

                else -> eventChannel.trySend(GuideEvent.OpenProgramme(ProgrammeRequest.of(row, cell, held = false)))
            }
        }

        // Whether Select has been pressed on a cell on air and neither released nor held yet (see [pressSelect]).
        private var selectPending = false

        /**
         * Select pressed. On the program on air it waits, for Hold OK opens its dialog and a press that is released
         * tunes, as it always did, a moment later; anywhere else it is [select] at once.
         */
        fun pressSelect() {
            val current = shownSnapshot.value
            val ready = current.state as? GuideState.Ready
            val cell = ready?.let { onAirProgram(current, it) }
            if (cell != null && !noLibraries()) selectPending = true else select()
        }

        /** Select held: the dialog of the program on air, if Select is still waiting on it. */
        fun holdSelect() {
            if (!selectPending) return
            selectPending = false
            val current = shownSnapshot.value
            val ready = current.state as? GuideState.Ready
            val located = current.focus?.let { ready?.model?.indexOf(it) }
            val cell = ready?.let { onAirProgram(current, it) }
            if (ready != null && located != null && cell != null) {
                val request = ProgrammeRequest.of(ready.model.rows[located.first], cell, held = true)
                eventChannel.trySend(GuideEvent.OpenProgramme(request))
            }
        }

        /** Select released before it was held: the press goes through as [select]. */
        fun releaseSelect() {
            if (!selectPending) return
            selectPending = false
            select()
        }

        // The focused cell when it is a program on air on the grid (not the channel column, not the menu sheet).
        private fun onAirProgram(
            current: GuideSnapshot,
            ready: GuideState.Ready,
        ): GuideCell? {
            val located = current.focus?.let { ready.model.indexOf(it) }
            val cell = located?.let { ready.model.rows[it.first].cells[it.second] }
            return cell?.takeIf {
                current.menu == null && !current.onChannel && it.kind == CellKind.Program &&
                    timingOf(it, ready.nowMs) == ProgrammeTiming.OnAir
            }
        }

        // Select on a menu entry: what it opens, or Exit.
        private fun selectOnMenu(
            current: GuideSnapshot,
            entry: GuideMenuEntry,
        ) {
            // About sends the event OK on the channel column does, and Title the chip's; both close the menu sheet, so
            // Back from the channel's properties or the chip comes to the guide, not to the sheet. A row the sheet no
            // longer has sends nothing.
            val event =
                when (entry) {
                    GuideMenuEntry.About -> current.aboutRow()?.let { GuideEvent.OpenChannelProperties(it.channel) }
                    GuideMenuEntry.Title -> current.titleCell()?.let { GuideEvent.OpenTitleChip(chipSubjectOf(it)) }
                    GuideMenuEntry.Channels -> GuideEvent.OpenChannels
                    GuideMenuEntry.Settings -> GuideEvent.OpenSettings
                    GuideMenuEntry.OnDemand -> GuideEvent.OpenOnDemand
                    GuideMenuEntry.Exit -> GuideEvent.Exit
                }
            if (entry == GuideMenuEntry.Exit && !current.menuByBack) {
                // The screen leaves by dispatching Back, which the guide handles first: from a sheet the Menu key
                // opened that Back would only close it. So Back leaves from here, as from a sheet Back opened; the
                // opener comes back if the viewer moves, closes the sheet, or that Back arrives and does not leave.
                openerBeforeExit = false
                shownSnapshot.value = current.copy(menuByBack = true)
            }
            if (entry in MENU_CLOSING && event != null) {
                shownSnapshot.value = current.copy(menu = null, menuByBack = false)
                openerBeforeExit = null
            }
            event?.let { eventChannel.trySend(it) }
        }

        /**
         * Back, one step outwards: from a cell that is not the playing channel's cell on
         * air now to that cell, with the grid back at now and that row at the top, as when the guide opened; from that
         * cell (or when there is none to go to) opens the menu sheet, on Channels; Back in the sheet closes it, the
         * focus where it was. True when it moved. False while the guide loads (libraries chosen), as there is no grid
         * yet to step out of, and when it is closed, so there is no grid or sheet to go to: Back then leaves live TV
         * and never sits ignored on "Getting the listings…" (#1215, which reverses #1081's swallowed Back). False too
         * in the sheet when there are no libraries (it is all
         * there is): Back then leaves live TV. Nothing is added for a screen reader: the jump changes the focused
         * cell or entry, so the details panel's polite live region reads the playing program as it does after any
         * move.
         */
        fun back(): Boolean {
            val current = shownSnapshot.value
            val ready = current.state as? GuideState.Ready
            val target = current.playingFocus(currentChannel)
            val focus = current.focus
            val showsMenu = ready != null || current.state == GuideState.Empty
            return when {
                // A sheet Back opened is left by Back again, as the menu row was (and with no libraries the sheet
                // is all there is): the activity leaves live TV.
                current.menu != null && (current.menuByBack || noLibraries()) -> {
                    // If this is the Back Exit asked for and the activity does not leave, the sheet is as it was.
                    shownSnapshot.value = current.withOpenerRestored()
                    false
                }

                // Back in a sheet the Menu key opened closes it: the focus is where it was when it opened.
                current.menu != null -> {
                    shownSnapshot.value = current.copy(menu = null)
                    true
                }

                // No grid is shown: the menu row, on Settings, where the libraries are chosen again.
                noLibraries() -> {
                    shownSnapshot.value = current.toSettings()
                    true
                }

                // No grid yet (loading, or the guide closed): not the guide's, so Back leaves live TV, as the hint
                // says.
                !showsMenu -> {
                    false
                }

                // From the channel column back to the row's cell, as Right does.
                current.onChannel -> {
                    shownSnapshot.value = current.copy(onChannel = false)
                    true
                }

                ready != null && target != null && focus != null && !focus.sameCellAs(target) -> {
                    showPlaying(ready, target)
                    true
                }

                else -> {
                    shownSnapshot.value = current.copy(menu = GuideMenuEntry.Channels, menuByBack = true)
                    true
                }
            }
        }

        /**
         * The Menu key: opens the menu sheet from anywhere in the guide (on Channels, the focus on the grid or the
         * channel column kept as it is), and closes it when it is open, returning the focus to where it was. True when
         * it did either. With no libraries the sheet is all there is (Settings is where they are chosen), so it
         * stays; and a guide that is closed has no sheet.
         */
        fun toggleMenu(): Boolean {
            val current = shownSnapshot.value
            return when {
                current.state == GuideState.Closed -> {
                    false
                }

                current.menu != null -> {
                    (!noLibraries()).also {
                        if (it) shownSnapshot.value = current.copy(menu = null, menuByBack = false)
                        openerBeforeExit = null
                    }
                }

                else -> {
                    shownSnapshot.value = current.copy(menu = GuideMenuEntry.Channels, menuByBack = false)
                    true
                }
            }
        }

        // The grid at now, [target] focused and its row at the top.
        private fun showPlaying(
            ready: GuideState.Ready,
            target: GuideFocus,
        ) {
            val viewport = viewportStartFor(target, ready.model, ready.model.originMs, direction = null)
            val shown = ready.copy(viewportStartMs = viewport, firstVisibleRow = 0)
            publish(shown.copy(firstVisibleRow = shown.openingRowFor(target)), target, menu = null)
        }

        /**
         * Channel management opens over the guide: the session stays, the clock stops ticking under it, and a change
         * of the lineup waits until [channelsClosed] (the screen shows what it is changing).
         */
        fun channelsOpened() {
            waitingAtOpen = changesWaiting()
            if (session == null) return
            managing = true
            tickJob?.cancel()
            tickJob = null
        }

        /**
         * Whether leaving channel management left changes waiting for today that were not waiting when it opened
         * (#1853: a channel's own filler), so the guide offers Refresh now as Settings does.
         */
        fun refreshNowWanted(): Boolean = !waitingAtOpen && changesWaiting()

        private fun changesWaiting(): Boolean = (restOfToday?.status?.value as? RestOfTodayStatus.Idle)?.pending == true

        /** The Libraries screen opens over the guide: as for channel management, the clock and reloads wait. */
        fun librariesOpened() = channelsOpened()

        /**
         * The Libraries screen closed: the guide shows again as it was (on Settings, where the panel was left open),
         * and a lineup that changed meanwhile loads the grid again, as for [channelsClosed].
         */
        fun librariesClosed() = uncovered(shownSnapshot.value.menu)

        // The lineup (the On channels and their numbers) is watched for the whole session, against what the grid was
        // loaded from. A change that lands while the screen is not showing reloads the grid in place, with the focus
        // where it is: a slow write (a reset on older hardware) can land long after the screen closed. A lineup that
        // cannot be read is a lineup that did not change, as far as the guide knows; the watch ending that way is
        // logged once.
        //
        // The baseline is the watch's first emission, with no read of the lineup ahead of the schedule read (the open
        // path waits for nothing but the schedule). So a write that lands between that read and the first emission is
        // missed until the next change or the next open: accepted.
        private fun startWatch(s: CoroutineScope) {
            lineupWatch = s.launch { watchLineup(s) }
        }

        private suspend fun watchLineup(s: CoroutineScope) {
            try {
                lineup
                    .activeChannels()
                    .map { it.onGuide() }
                    .distinctUntilChanged()
                    .flowOn(dispatcher)
                    .collect { now ->
                        if (session === s) {
                            if (lineupAtOpen == null) lineupAtOpen = now
                            lineupNow = now
                            if (!managing && now != lineupAtOpen) reload(menu = shownSnapshot.value.menu)
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                log("guide lineupWatch=failed")
            }
        }

        /**
         * Channel management closed without tuning: the guide shows again on the Channels entry. When the lineup
         * changed meanwhile the grid is loaded again (see [reload]) so it shows the new lineup at once; otherwise it is
         * as it was.
         */
        fun channelsClosed() = uncovered(GuideMenuEntry.Channels)

        /**
         * A channel's properties sheet closed without tuning: the guide shows again as it was, on the grid or the
         * channel column, with no menu sheet (opening About closed it). Like [channelsClosed], a lineup that changed
         * meanwhile loads the grid again; the focus stays where it is.
         */
        fun propertiesClosed() = uncovered(null)

        // A screen that covered the guide closed without tuning: the guide shows again, on [menu].
        private fun uncovered(menu: GuideMenuEntry?) {
            managing = false
            if (daysLanded || (lineupAtOpen != null && lineupNow != lineupAtOpen)) {
                reload(menu = menu)
            } else {
                shownSnapshot.value = shownSnapshot.value.copy(menu = menu)
                resumeTick()
            }
        }

        /** Channel management ended with a tune: the guide goes with it. */
        fun channelsEnded() {
            managing = false
            resumeTick()
        }

        // The clock under the screen stopped; it starts again with a tick at once, as the minute may have turned.
        private fun resumeTick() {
            val s = session ?: return
            if (window != null && tickJob == null) {
                tickJob =
                    s.launch {
                        tickLoop(s, tick(s, nowMs()))
                    }
            }
        }

        // The grid loaded again from the lineup as it is now, in a session of its own: the old one is cancelled whole,
        // so a read or build of it that is already past its last suspension point finds `session === s` false and
        // publishes nothing. The shown grid stays until the new one replaces it, and the focus stays on its cell
        // (found again by identity, or the nearest row when its channel is gone), or on the menu entry [menu] names.
        // The measurement stays as it is: the line describes the opening, so [windowMs] stays the first read's, while
        // the extensions and tick lag of the reload count in the session's totals.
        private fun reload(menu: GuideMenuEntry?) {
            val old = session ?: return
            old.coroutineContext[Job]?.cancel()
            val fresh = newSession()
            resetLoadState()
            lineupWatch = null
            lineupAtOpen = lineupNow
            if (shownSnapshot.value.menu != menu) {
                shownSnapshot.value = shownSnapshot.value.copy(menu = menu)
            }
            startWork(fresh)
        }

        override fun onCleared() {
            root.cancel()
        }

        // Sessions

        // What a load, a tick and the extensions of one scope hold, forgotten when that scope is replaced.
        private fun resetLoadState() {
            wrapHold.reset()
            loadJob = null
            window = null
            loaded = false
            daysLanded = false
            tickJob = null
            dwellJob = null
            extensionJob = null
            extendedFrom = NEVER
            scrollAsked = null
        }

        // Ends the session and resets everything it published, including events it queued and nobody has taken yet.
        private fun endSession() {
            session?.coroutineContext?.get(Job)?.cancel()
            session = null
            resetLoadState()
            lineupWatch = null
            lineupAtOpen = null
            lineupNow = null
            managing = false
            firstWindowMs = NO_MEASURE
            asked = 0
            applied = 0
            tickLag = 0
            tickLate = 0
            while (eventChannel.tryReceive().isSuccess) {
                // Dropped: a Tune from this session must not fire in the next.
            }
            shownPanel.value = null
            shownHoldings.value = null
            shownSnapshot.value = GuideSnapshot.Closed
        }

        // A snapshot of [state], on the menu entry the one it replaces is on: the menu outlives the grid being rebuilt.
        private fun snapshotOf(
            state: GuideState,
            focus: GuideFocus?,
        ) = shownSnapshot.value.let { it.copy(state = state, focus = focus, onChannel = it.onChannel && focus != null) }

        private fun publishIfCurrent(
            s: CoroutineScope,
            state: GuideState,
        ) {
            if (session === s) shownSnapshot.value = snapshotOf(state, null)
        }

        // A first read that is quick shows nothing until the grid; one still out after [LOADING_AFTER_MS] says the
        // guide is loading, so a blank guide does not invite a second Back (which leaves live TV).
        private suspend fun load(
            s: CoroutineScope,
            id: Int,
            keepsGrid: Boolean,
        ) {
            val slow =
                s.launch {
                    delay(LOADING_AFTER_MS.milliseconds)
                    if (session === s && shownSnapshot.value.state == GuideState.Closed) {
                        shownSnapshot.value = snapshotOf(GuideState.Loading, null)
                    }
                }
            try {
                val origin = originMs()
                val nothing = ScheduleWindow(emptyList(), complete = false)
                val cached = windowOrNull(origin, ScheduleBuild.CachedOnly, onFailure = nothing)
                slow.cancel()
                if (showCached(s, cached, keepsGrid)) fillIn(s, origin, keepsGrid)
            } finally {
                slow.cancel()
                if (session === s && loadId == id) loaded = true
            }
        }

        // Shows what the first read found, and says whether the build is still to come. Nothing yet while a grid is
        // shown (a reload) leaves that grid and its focus; the build says whether it is final.
        private suspend fun showCached(
            s: CoroutineScope,
            cached: ScheduleWindow?,
            keepsGrid: Boolean,
        ): Boolean {
            val noRows = cached == null || cached.rows.isEmpty()
            val final = cached == null || cached.complete
            when {
                !noRows -> apply(s, checkNotNull(cached), extension = false)
                keepsGrid -> Unit
                final -> publishIfCurrent(s, GuideState.Empty)
                else -> publishIfCurrent(s, GuideState.Loading)
            }
            // No answer at all while a grid is shown (a reload) is not an answer either: the build decides.
            // A read with no rows is asked again by the build, which sees days kept since the read.
            return if (cached == null) keepsGrid else !final || noRows
        }

        // The one build. An incomplete window after it is final: a channel stopped airing or the lineup changed.
        private suspend fun fillIn(
            s: CoroutineScope,
            origin: Long,
            keepsGrid: Boolean,
        ) {
            val filled = windowOrNull(origin, ScheduleBuild.AsNeeded, onFailure = null)
            if (filled != null && filled.rows.isNotEmpty()) {
                apply(s, filled, extension = false)
                return
            }
            // Nothing came of it. A reload's final build with no rows means nothing is on: the guide is empty. A failed
            // read, or any other guide that already has a grid, keeps it; one still loading is empty.
            val finalEmpty = keepsGrid && filled != null
            if (session === s && (finalEmpty || shownSnapshot.value.state !is GuideState.Ready)) {
                shownSnapshot.value = snapshotOf(GuideState.Empty, null)
            }
        }

        private suspend fun windowOrNull(
            fromMs: Long,
            build: ScheduleBuild,
            onFailure: ScheduleWindow?,
            untilMs: Long = fromMs + WINDOW.inWholeMilliseconds,
        ): ScheduleWindow? {
            val owner = session
            val started = System.nanoTime()
            val result =
                try {
                    withContext(dispatcher) {
                        schedule.schedule(
                            Instant.fromEpochMilliseconds(fromMs),
                            Instant.fromEpochMilliseconds(untilMs),
                            build,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The port reports a lineup that cannot be read as null; anything else is the same to the guide.
                    onFailure
                }
            // Only the session that made the call: an ended session's late answer is not the next one's.
            if (session === owner && firstWindowMs == NO_MEASURE) {
                firstWindowMs = (System.nanoTime() - started) / NANOS_PER_MS
            }
            return result
        }

        // Makes [fresh] the window. The model is built off the main thread, never at a moment before the one
        // shown. A tick that publishes a later moment while it is built wins: the model is built again at that moment
        // (rare), so the origin and the "now" line never go back. An [extension] that would end before
        // the grid does (it lost a race with something that read further) is dropped.
        private suspend fun apply(
            s: CoroutineScope,
            fresh: ScheduleWindow,
            extension: Boolean,
        ) {
            val built = maxOf(nowMs(), shownNowMs())
            var now = built
            var model = modelAt(fresh, now)
            while (session === s && shownNowMs() > now) {
                now = shownNowMs()
                model = modelAt(fresh, now)
            }
            if (session !== s) return
            val endNow = (shownSnapshot.value.state as? GuideState.Ready)?.model?.endMs
            if (extension && endNow != null && model.endMs < endNow) return
            if (extension) applied++
            window = fresh
            commit(model, now)
            if (tickJob == null && !managing) tickJob = s.launch { tickLoop(s) }
        }

        // The grid for [window] at [now], built off the main thread: the playing channel's now cell is what live plays,
        // until that item ends.
        private suspend fun modelAt(
            window: ScheduleWindow,
            now: Long,
        ): GuideModel {
            val live = playing
            return withContext(dispatcher) { buildGuideModel(window.holding(live, now), now) }
        }

        // The moment the grid shows, or the earliest there is when it shows none.
        private fun shownNowMs(): Long = (shownSnapshot.value.state as? GuideState.Ready)?.nowMs ?: Long.MIN_VALUE

        // Ticks

        // Each tick is due at a moment (the next minute, or a block's end) and is told it, so a wake-up a little before
        // that moment by the clock still shows it: see [tick].
        // One clock read per tick, and the next is worked out from that same read (what [tick] returns), never from a
        // fresh one: a tick that read the clock a little short of its minute showed the minute before, and the next
        // must come at the clock's minute; a second read taken after the minute began would wait a whole minute and
        // leave the minute before on screen. Never earlier than the moment shown, so a clock still short of it does not
        // tick that moment again. A loop that follows a tick (the clock restarting) starts from what that tick
        // returned, not from a read of its own: the minute may turn between the two.
        private suspend fun tickLoop(
            s: CoroutineScope,
            first: Long = nowMs(),
        ) {
            var read = first
            while (true) {
                val now = maxOf(read, shownNowMs())
                val wait = (shownSnapshot.value.state as? GuideState.Ready).nextTickDelayMs(now)
                delay(wait)
                read = tick(s, now + wait)
            }
        }

        /**
         * Moves the clock: rebuilds the grid at the new time, dropping cells that ended before the origin, which always
         * advances (the viewport follows it unless the viewer has scrolled away). The next tick is at the next minute
         * or at the end of the nearest block in the visible range, as it stood when the previous tick was published,
         * so a block end revealed by scrolling may be ticked up to a minute late.
         *
         * The tick shows the moment it was [due] at when the clock reads a little short of it (the timer and the wall
         * clock need not agree to the millisecond). Showing the moment before would show the minute before for a whole
         * minute: the next tick is worked out from a later reading, already past [due], so it is a minute away, and
         * every "min left" would read one too many. A clock read further short than [EARLY_WAKE_MS] shows the moment it
         * read, which may be the minute before; the loop then ticks again at the clock's minute, and [tickLagMaxMs]
         * counts it. A read after [due] is counted in [tickLateMaxMs]. Both are for the device check (#440).
         *
         * Returns the moment the next tick counts from: the moment shown, or when nothing was shown the later of the
         * clock's reading and [due]. The loop makes no clock read of its own.
         */
        private suspend fun tick(
            s: CoroutineScope,
            due: Long,
        ): Long {
            val read = nowMs()
            val built = window?.takeIf { session === s } ?: return maxOf(read, due)
            val now = if (due - read in 1..EARLY_WAKE_MS) due else read
            val model = modelAt(built, now)
            // A window that was replaced while this one was built has its own newer grid; a later moment is shown.
            return if (session !== s || window !== built || now < shownNowMs()) {
                maxOf(read, due)
            } else {
                commit(model, now)
                // Measured: how far the shown minute is behind the minute this tick was for, and how late it read.
                val minute = ProgramText.MINUTE_MS
                tickLag = maxOf(tickLag, (due.floorDiv(minute) - now.floorDiv(minute)) * minute)
                tickLate = maxOf(tickLate, read - due)
                scrollAsked = null
                extendIfNearTheEnd(s, model, now)
                now
            }
        }

        // The clock asks for more when the end of the shortest row comes within reach of now, at most once per half
        // hour: the grid's own end is its longest row's, which can run hours past the others (see below).
        private fun extendIfNearTheEnd(
            s: CoroutineScope,
            model: GuideModel,
            now: Long,
        ) {
            val shortest = model.rows.mapNotNull { it.cells.lastOrNull()?.endMs }.minOrNull() ?: model.endMs
            val near = shortest - now < EXTEND_WITHIN.inWholeMilliseconds
            if (near && extendedFrom != model.originMs) extend(s, model)
        }

        // Scrolling asks for more when the visible range or the focused cell comes within reach of the end of the
        // focused row, once for each end that row reaches. The row's end, not the grid's: the grid ends where its
        // longest row does (a channel off air to the end of its day is one slate that runs hours past the window), and
        // a row that stops at the window must still be scrolled past it. Each tick forgets what was asked, so a row
        // whose ask found nothing more built is asked for again, at most once a minute.
        private fun extendIfScrolledNearTheEnd(
            s: CoroutineScope,
            ready: GuideState.Ready,
            focus: GuideFocus,
        ) {
            val model = ready.model
            val located = model.indexOf(focus)
            val cellEnd = located?.let { (r, c) -> model.rows[r].cells[c].endMs } ?: focus.cellStartMs
            val row = located?.let { model.rows[it.first] }
            val rowEnd = row?.cells?.lastOrNull()?.endMs ?: model.endMs
            val reach = maxOf(ready.viewportStartMs + GUIDE_VIEWPORT_SPAN.inWholeMilliseconds, cellEnd)
            val near = rowEnd - reach < EXTEND_WITHIN.inWholeMilliseconds
            val ask = focus.channel to rowEnd
            if (near && scrollAsked != ask && extend(s, model)) scrollAsked = ask
        }

        // Extensions only ever read what is already built (never `AsNeeded`), one at a time, and never while the
        // open's own load (and its fill-in) is still running. True when one was started.
        private fun extend(
            s: CoroutineScope,
            model: GuideModel,
        ): Boolean {
            if (!loaded || extensionJob?.isActive == true) return false
            extendedFrom = model.originMs
            asked++
            extensionJob =
                s.launch {
                    val longer =
                        windowOrNull(
                            model.originMs,
                            ScheduleBuild.CachedOnly,
                            onFailure = null,
                            untilMs = model.endMs + EXTEND_BY.inWholeMilliseconds,
                        )
                    if (longer != null && longer.rows.isNotEmpty()) apply(s, longer, extension = true)
                }
            return true
        }

        // Publishing

        // Shows [model] at [now], keeping focus on its cell, or on the cell that replaced it; a focus on the program
        // that was on now and has just ended goes to what is on now in its row.
        private fun commit(
            model: GuideModel,
            now: Long,
        ) {
            val current = shownSnapshot.value
            val previous = current.state as? GuideState.Ready
            val focus =
                model.focusAfterRebuild(current.focus, currentChannel, now)?.let {
                    model.followingNow(it, previous?.nowMs, now)
                }
            // The range follows the origin unless the viewer has scrolled it away from there.
            val scrolled = previous != null && previous.viewportStartMs != previous.model.originMs
            val viewport =
                if (previous != null && scrolled) maxOf(previous.viewportStartMs, model.originMs) else model.originMs
            val shown = focus?.let { viewportStartFor(it, model, viewport, direction = null) } ?: viewport
            val ready = GuideState.Ready(model, shown, 0, now)
            // The first grid of a session opens with the focused row at the top, as a cable guide does; later ones
            // keep the rows still while the focus is in view.
            val rows =
                if (previous == null) ready.openingRowFor(focus) else ready.firstRowFor(focus, previous.firstVisibleRow)
            publish(ready.copy(firstVisibleRow = rows), focus)
        }

        // One assignment, so the grid and its focus change together; then the panel follows the focus. A focus that
        // does not resolve in the model is a bug in the steps above, never something for the screen to cope with.
        private fun publish(
            ready: GuideState.Ready,
            focus: GuideFocus?,
            menu: GuideMenuEntry? = shownSnapshot.value.menu,
        ) {
            val located = focus?.let { ready.model.indexOf(it) }
            check(focus == null || located != null) { "The focus is not in the model it is published with" }
            val current = shownSnapshot.value
            val before = current.focus
            // The channel column keeps the focus across a move of rows or a rebuild, the menu sheet over it or not.
            val onChannel = current.onChannel && focus != null
            shownSnapshot.value =
                current.copy(
                    state = ready,
                    focus = focus,
                    menu = menu,
                    onChannel = onChannel,
                    menuByBack = menu != null && current.menuByBack,
                    // A grid is shown: the first sync's fill is what an empty guide says, not this.
                    filling = false,
                )
            follow(ready.model, before, focus, located)
        }

        // Details

        private fun follow(
            model: GuideModel,
            before: GuideFocus?,
            focus: GuideFocus?,
            located: Pair<Int, Int>?,
        ) {
            if (focus == null || located == null) {
                dwellJob?.cancel()
                dwellJob = null
                shownPanel.value = null
                return
            }
            val row = model.rows[located.first]
            val cell = row.cells[located.second]
            if (before != null && before.channel == focus.channel && before.cellStartMs == focus.cellStartMs) {
                // Same cell, maybe rebuilt (a window that was extended, or a lineup change that renumbered or renamed
                // its channel): show the new one, keep waiting or showing.
                shownPanel.value =
                    shownPanel.value?.copy(
                        cell = cell,
                        channelNumber = row.number,
                        channelName = row.name,
                        channel = row.channel,
                    )
                return
            }
            dwellJob?.cancel()
            val id = cell.detailsId()
            val cached = id?.let(details::cached)
            val waiting = id != null && cached == null
            // Details held and the logo decoded and held: the whole panel at once, no rest and no text title first.
            val held = cached?.logo?.let(logos::cached)
            if (cached != null && held != null) {
                shownPanel.value =
                    CellDetails(
                        cell,
                        row.number,
                        row.name,
                        cached,
                        loading = false,
                        logo = held,
                        channel = row.channel,
                    )
                dwellJob = null
            } else {
                shownPanel.value = CellDetails(cell, row.number, row.name, cached, waiting, channel = row.channel)
                dwellJob = if (id != null) session?.launch { restOn(id, cached, focus) } else null
            }
        }

        // After the focus has rested on the cell for [DWELL_MS]: its details if they are not held, then its logo. The
        // details are for the focused cell alone, so a move on cancels this and the cache cancels what nobody waits on.
        private suspend fun restOn(
            id: CanonicalId,
            cached: ItemDetails?,
            focus: GuideFocus,
        ) {
            delay(DWELL_MS.milliseconds)
            val item =
                cached
                    ?: fetch(id).also { fetched ->
                        if (isOn(focus)) shownPanel.value = shownPanel.value?.copy(item = fetched, loading = false)
                    }
            item?.logo?.let { fetchLogo(it, focus) }
        }

        // The logo is asked for once the focus has rested and the details are in, and shown whenever it arrives while
        // the focus is still on its cell. It is a request of its own, not the move's: one that arrives after the focus
        // has gone is kept in the loader's memory for the next visit and shown to no one.
        private fun fetchLogo(
            logo: ItemLogo,
            focus: GuideFocus,
        ) {
            session?.launch {
                val image = loadLogo(logo) ?: return@launch
                if (isOn(focus)) shownPanel.value = shownPanel.value?.copy(logo = image)
            }
        }

        private suspend fun loadLogo(logo: ItemLogo): ImageBitmap? =
            try {
                withContext(dispatcher) { logos.load(logo) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // "No logo", whatever went wrong: the text title is there.
                null
            }

        // The focus is still on [focus]'s cell.
        private fun isOn(focus: GuideFocus): Boolean {
            val now = shownSnapshot.value.focus
            return now?.channel == focus.channel && now.cellStartMs == focus.cellStartMs
        }

        private suspend fun fetch(id: CanonicalId): ItemDetails? =
            try {
                withContext(dispatcher) { details.details(id) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The cache gives null for what the server could not say; anything else is the same to the panel.
                null
            }

        // What the chip is told of [cell]'s program: its names and ids, and the rating and genres the hard limit reads.
        private fun chipSubjectOf(cell: GuideCell): ChipSubject {
            val info = checkNotNull(cell.info)
            val facts = cell.detailsId()?.let(details::cached)
            return ChipSubject(
                itemId = info.id.value,
                seriesId = info.seriesId?.value,
                title = info.title,
                seriesName = info.seriesName,
                rating = facts?.officialRating,
                genres = facts?.genres.orEmpty(),
                factsKnown = facts != null,
                // What the cache already holds of the series: an unrated episode is held by its series' rating.
                seriesRating = info.seriesId?.let(details::cached)?.officialRating,
            )
        }

        /** The item whose details are fetched: none for a slate or a program that left the library. */
        private fun GuideCell.detailsId(): CanonicalId? = itemId.takeIf { kind == CellKind.Program }

        private fun nowMs(): Long = clock.now().toEpochMilliseconds()

        private fun originMs(): Long = nowMs().let { it - it.mod(SLOT_MS) }

        private companion object {
            /** How long the focus rests on a cell before its details and logo are asked for. */
            const val DWELL_MS = 200L
            const val LOADING_AFTER_MS = 400L

            /** How long the line that a Refresh now failed stays up. */
            const val REFRESH_FAILED_MS = 8_000L

            /** The outcomes of a rebuild that did not happen and may work when asked again. */
            val REFRESH_FAILED = setOf(RebuildOutcome.Failed, RebuildOutcome.Unavailable, RebuildOutcome.NoLineup)
            const val NEVER = Long.MIN_VALUE
            const val NO_MEASURE = -1L
            const val NANOS_PER_MS = 1_000_000L
            val WINDOW = 6.hours
            val EXTEND_BY = 6.hours
            val EXTEND_WITHIN = 2.hours

            /** How far short of its moment a tick may read the clock and still show that moment. */
            const val EARLY_WAKE_MS = 1_000L
        }
    }

// The entries that close the menu sheet as they open something, so Back comes to the guide and not the sheet.
private val MENU_CLOSING = setOf(GuideMenuEntry.About, GuideMenuEntry.Title, GuideMenuEntry.OnDemand)
