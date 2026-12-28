// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import android.content.Context
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.lineup.ChangeResult
import tv.stationbreak.core.domain.lineup.ChannelChange
import tv.stationbreak.core.domain.lineup.ChannelEditor
import tv.stationbreak.core.domain.lineup.ChannelNumbers
import tv.stationbreak.core.domain.lineup.ChannelProperties
import tv.stationbreak.core.domain.lineup.ChannelPropertiesReader
import tv.stationbreak.core.domain.lineup.ChannelReadiness
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.FillerSetting
import tv.stationbreak.core.domain.lineup.HouseholdSetting
import tv.stationbreak.core.domain.lineup.LineupAccess
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.lineup.builder.CatalogPicker
import tv.stationbreak.core.domain.lineup.builder.ChannelBuilder
import tv.stationbreak.core.domain.store.StoreEntitlement
import tv.stationbreak.core.domain.watched.WatchedSetting
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.FourByThreeChannels
import tv.stationbreak.feature.channels.builder.BuilderMode
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/** How long the lineup stays quiet before the reasons are read again (a burst of edits is read once). */
internal val REASONS_DEBOUNCE = 1.seconds

/** The list's last two stops, after the rows: Reset, then the more destructive Forget. */
private val LAST_STOPS = listOf(ChannelsFocus.Reset, ChannelsFocus.Forget)

/** How long a New, Copy or Edit press waits for the lineup to be known before it says it is not ready. */
internal val ACCESS_WAIT = 10.seconds

/**
 * Holds channel management (spec 21): the lineup as rows, the focus, the dialog over it, and the changes the viewer
 * makes through the [ChannelEditor]. The ViewModel outlives the screen (it is scoped to live's back-stack entry), so
 * [open] starts clean. The focus is a value by [ChannelId], so it follows a row that moves group.
 *
 * State is changed under [lock] in one assignment of [ChannelsUi], so a collector never reads a half-made state. A
 * result that arrives after the screen was opened again is dropped.
 *
 * A write started in one visit finishes on this ViewModel's scope even if the screen goes meanwhile. A reset that
 * finishes after the screen was opened again is not used by [closing] (accepted: the new visit starts from the list).
 */
@Suppress(
    "TooManyFunctions", // One screen's actions, each small.
    "LongParameterList", // Its ports, one each.
    "LargeClass", // The whole screen's state machine; its pure parts are in ChannelsTransitions and ChannelsRows.
)
@HiltViewModel
internal class ChannelsViewModel
    internal constructor(
        private val library: LibraryRepository,
        private val repository: ChannelRepository,
        private val household: HouseholdSetting,
        private val editor: ChannelEditor,
        private val pro: ProEntitlement,
        private val builder: ChannelBuilder,
        private val schedule: ScheduleSource,
        private val propertiesReader: ChannelPropertiesReader,
        private val readiness: ChannelReadiness,
        private val clock: Clock,
        dispatcher: CoroutineDispatcher,
        /** The channels shown in a 4:3 window, kept on this TV (#92). */
        private val frames: ChannelFrames,
        /** Whether the store is available (#99): off, Pro is never mentioned and its choices stay hidden. */
        private val storeAvailable: StateFlow<Boolean> = MutableStateFlow(false),
        /** The filler the viewer gave each channel (#1821). */
        private val fillers: ChannelFillers = NoFillers,
        /** What the viewer chose for titles they have played (#95). */
        private val watched: WatchedSetting = NoWatchedSetting,
    ) : ViewModel() {
        @Inject
        constructor(
            library: LibraryRepository,
            repository: ChannelRepository,
            household: HouseholdSetting,
            editor: ChannelEditor,
            pro: ProEntitlement,
            builder: ChannelBuilder,
            schedule: ScheduleSource,
            propertiesReader: ChannelPropertiesReader,
            readiness: ChannelReadiness,
            clock: Clock,
            store: StoreEntitlement,
            fillers: FillerSetting,
            watched: WatchedSetting,
            picker: CatalogPicker,
            @ApplicationContext context: Context,
        ) : this(
            library,
            repository,
            household,
            editor,
            pro,
            builder,
            schedule,
            propertiesReader,
            readiness,
            clock,
            Dispatchers.Default,
            StoredFrames(FourByThreeChannels.get(context)),
            store.available,
            LineupFillers(fillers, picker, propertiesReader),
            watched,
        )

        private val scope = CoroutineScope(SupervisorJob() + dispatcher)
        private val lock = Any()
        private var model = ChannelsModel()
        private var session: Job? = null
        private var waiting: Job? = null
        private var reading: Job? = null

        /** Between [open] and [close]: nothing is published outside it. */
        private var visible = false
        private val shown = MutableStateFlow(ChannelsUi.Empty)

        val ui: StateFlow<ChannelsUi> = shown.asStateFlow()

        /** What to tune when the screen closes, or null to leave the picture as it is. */
        fun closing(): ChannelId? = synchronized(lock) { closingOf(model) }

        override fun onCleared() {
            scope.cancel()
        }

        fun open(current: ChannelId?) {
            val generation: Int
            synchronized(lock) {
                session?.cancel()
                waiting?.cancel()
                reading?.cancel()
                generation = model.generation + 1
                // New is always drawn, so with no channel to start on the focus is on it at once, without waiting for
                // an account or a list; a channel to start on is waited for (until the first list, see onList).
                val start = if (current == null) ChannelsFocus.New else null
                model =
                    ChannelsModel(
                        generation = generation,
                        current = current,
                        wantFocus = current,
                        focus = start,
                        isPro = pro.pro.value,
                        proOffered = storeAvailable.value,
                    )
                visible = true
                shown.value = uiOf(model)
                // Inside the lock, so a close() or another open() never sees the old job beside the new model.
                session = scope.launch { run(generation) }
            }
        }

        /**
         * The screen has gone: nothing is read or watched until the next [open], and nothing of this visit is shown
         * again (a panel left open must not appear for a frame when the screen comes back).
         */
        fun close() {
            synchronized(lock) {
                session?.cancel()
                waiting?.cancel()
                reading?.cancel()
                session = null
                visible = false
                shown.value = ChannelsUi.Empty
            }
        }

        private suspend fun run(generation: Int) =
            coroutineScope {
                val account = library.activeAccount().filterNotNull().first()
                change(generation) { it.copy(account = account) }
                val reasons = launch { readReasons(generation) }
                val access =
                    launch {
                        editor.access(account).collect { a -> change(generation) { it.copy(access = a) } }
                    }
                val entitled = launch { pro.pro.collect { p -> change(generation) { proChanged(it, p) } } }
                val framed =
                    launch { frames.marked.collect { set -> change(generation) { it.copy(fourByThree = set) } } }
                val given = launch { readFillers(generation, account) }
                val worn = watching(account, generation)
                val offered = launch { storeAvailable.collect { o -> change(generation) { it.copy(proOffered = o) } } }
                val capped =
                    launch {
                        builder.canAddCustom(account).collect { c -> change(generation) { it.copy(canAddCustom = c) } }
                    }
                val flag =
                    launch {
                        combine(household.useMyCollections(account), household.changesStartAt(account), ::Pair)
                            .collect { (on, at) ->
                                change(generation) { it.copy(useMyCollections = on, changesStartAtMs = at) }
                            }
                    }
                var pending: Job? = reasons
                var first = true
                // A channel that stops getting ready has had its day built: its reason, if it has one, is read now.
                val ready =
                    launch {
                        var before = emptySet<ChannelId>()
                        var reread: Job? = null
                        try {
                            readiness.pending.collect { now ->
                                change(generation) { it.copy(gettingReady = now) }
                                if (!now.containsAll(before)) reread = rereadLater(generation, reread)
                                before = now
                            }
                        } finally {
                            reread?.cancel()
                        }
                    }
                try {
                    repository.channels(account).collect { list ->
                        change(generation) { onList(it, list) }
                        if (first) first = false else pending = rereadLater(generation, pending)
                    }
                } finally {
                    pending?.cancel()
                    ready.cancel()
                    access.cancel()
                    entitled.cancel()
                    offered.cancel()
                    capped.cancel()
                    flag.cancel()
                    framed.cancel()
                    given.cancel()
                    worn.cancel()
                }
            }

        // Keeps the model's watched choices as the account's (#95), until the job is cancelled.
        private fun CoroutineScope.watching(
            account: LibraryAccount,
            generation: Int,
        ): Job =
            launch {
                watched.watchedChoices(account).collect { w -> change(generation) { it.copy(watched = w) } }
            }

        private fun CoroutineScope.rereadLater(
            generation: Int,
            pending: Job?,
        ): Job {
            pending?.cancel()
            return launch {
                delay(REASONS_DEBOUNCE)
                readReasons(generation)
            }
        }

        // The filler the viewer chose, for every channel and for each (#1821, #1884).
        private suspend fun readFillers(
            generation: Int,
            account: LibraryAccount,
        ) {
            fillers.choices(account).collect { all ->
                val chosen = all.library != null
                val next: (ChannelsModel) -> ChannelsModel = {
                    it.copy(fillers = all.channels, fillerDefault = all.default, fillerLibraryChosen = chosen)
                }
                change(generation, next)
                val name = all.library?.let { fillers.libraryName(account, it) }
                change(generation) { it.copy(fillerLibraryName = name) }
            }
        }

        @Suppress("TooGenericExceptionCaught") // A failed read leaves the reasons as they were.
        private suspend fun readReasons(generation: Int) {
            val airings =
                try {
                    schedule.airings(clock.now())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The reasons stay as they were; the read has been tried, so Watch is not held back for good.
                    change(generation) { it.copy(reasonsRead = true) }
                    return
                }
            val reasons = airings.associate { it.id to it.hidden }
            change(generation) { it.copy(reasons = reasons, reasonsRead = true) }
        }

        /** Applies [f] to the model of [generation], mends the focus, and publishes. */
        private fun change(
            generation: Int,
            f: (ChannelsModel) -> ChannelsModel,
        ) {
            synchronized(lock) {
                if (model.generation != generation) return
                apply(f)
            }
        }

        private fun apply(f: (ChannelsModel) -> ChannelsModel) {
            val old = model
            var next = f(old)
            // The rows are sorted only when the channels or their reasons changed: a key press does no sorting.
            val rowsChanged =
                next.channels !== old.channels ||
                    next.reasons !== old.reasons ||
                    next.gettingReady !== old.gettingReady ||
                    next.fourByThree !== old.fourByThree ||
                    next.fillers !== old.fillers ||
                    next.watched != old.watched
            if (rowsChanged) next = next.copy(rows = rowsOf(next))
            // A new panel (or the reset question) starts with its own choice and digits, in the same assignment.
            if (next.panel != old.panel || next.confirmingReset != old.confirmingReset || next.about != old.about) {
                next =
                    next.copy(
                        choice = enteredAt(old, next),
                        picker = (next.panel as? ChannelsPanel.Number)?.let { PickerState.of(it.start) },
                    )
            }
            next = builderWhenKnown(next)
            next = aboutRead(old, next)
            next = rulesFillerRead(old, next)
            next = choiceWithinList(next)
            val ids = next.rows.map { it.id }
            val pending = next.pendingFocus
            next =
                if (pending != null && pending in ids) {
                    next.copy(focus = ChannelsFocus.Row(pending), pendingFocus = null)
                } else {
                    next
                }
            model = next.copy(focus = mended(next, old.rows.map { it.id }, ids))
            if (visible) shown.value = uiOf(model)
        }

        // The choices of an open panel can shrink under it (its row goes, or its rules change): the highlight stays on
        // the last one that is left.
        private fun choiceWithinList(m: ChannelsModel): ChannelsModel {
            if (!m.dialogOpen) return m
            val last = choicesOf(uiOf(m)).lastIndex.coerceAtLeast(0)
            return if (m.choice > last) m.copy(choice = last) else m
        }

        // The sheet's rules are read when it opens and again when its channel (or why it has nothing to air) changes.
        private fun aboutRead(
            old: ChannelsModel,
            next: ChannelsModel,
        ): ChannelsModel {
            val id = next.about
            if (id == null) {
                reading?.cancel()
                return if (next.properties != null) next.copy(properties = null) else next
            }
            val changed = next.about != old.about || next.channels !== old.channels || next.reasons !== old.reasons
            if (changed) {
                reading?.cancel()
                val generation = next.generation
                reading =
                    scope.launch {
                        val read = readProperties(id)
                        change(generation) { m -> if (m.about == id && read != null) m.withRead(id, read) else m }
                    }
            }
            return if (next.about != old.about) next.copy(properties = null) else next
        }

        // The channel an actions panel opens on: whether its own rules air filler, which the Filler row says (#1884).
        private fun rulesFillerRead(
            old: ChannelsModel,
            next: ChannelsModel,
        ): ChannelsModel {
            val id = next.panel?.id
            if (id != null && id != old.panel?.id) {
                val generation = next.generation
                scope.launch {
                    val own = fillers.airsOwnFiller(id, clock.now())
                    change(generation) { it.copy(rulesFiller = if (own) it.rulesFiller + id else it.rulesFiller - id) }
                }
            }
            return next
        }

        @Suppress("TooGenericExceptionCaught") // A failed read leaves the sheet as it was.
        private suspend fun readProperties(id: ChannelId): ChannelProperties? =
            try {
                propertiesReader.read(id, clock.now())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

        /** A D-pad key inside the open panel: the choice moves, or the number picker's digit or position does. */
        fun panelMove(move: PanelMove) {
            synchronized(lock) {
                if (model.builder != null) return
                val picker = model.picker
                if (picker != null) {
                    apply {
                        it.copy(
                            picker =
                                when (move) {
                                    PanelMove.Up -> picker.up()
                                    PanelMove.Down -> picker.down()
                                    PanelMove.Left -> picker.left()
                                    PanelMove.Right -> picker.right()
                                },
                        )
                    }
                } else if (model.panel != null || model.confirmingReset || model.about != null) {
                    val last = choicesOf(uiOf(model)).lastIndex
                    val step = if (move == PanelMove.Up || move == PanelMove.Left) -1 else 1
                    apply { it.copy(choice = (it.choice + step).coerceIn(0, last.coerceAtLeast(0))) }
                }
            }
        }

        /**
         * Select inside the open panel acts on the choice or number the state shows, so a key always does what was on
         * screen. Returns the channel to tune when the choice is Watch (tuning is the caller's), else null. 000 is not
         * a channel number: Select on it does nothing.
         */
        fun panelSelect(): ChannelId? {
            val ui = synchronized(lock) { uiOf(model) }
            if (ui.builder != null) return null
            val panel = ui.panel
            val picker = ui.picker
            val choice = choicesOf(ui).getOrNull(ui.choice)
            return when {
                picker != null && panel is ChannelsPanel.Number -> {
                    if (picker.value > 0) setNumber(panel.id, picker.value)
                    null
                }

                choice == Choice.Cancel -> {
                    dismiss()
                    null
                }

                choice == Choice.SeePro -> {
                    seePro()
                    null
                }

                choice == Choice.Confirm -> {
                    confirm(panel)
                    null
                }

                (panel?.id ?: ui.about) == null || choice == null -> {
                    null
                }

                else -> {
                    choose(choice, checkNotNull(panel?.id ?: ui.about), ui)
                }
            }
        }

        // The choice of an actions panel; the channel to tune for Watch, else null. A choice that is part of Pro, or
        // held to the free cap, does nothing more than its note, which offers the purchase screen (#793, #99).
        private fun choose(
            choice: Choice,
            id: ChannelId,
            ui: ChannelsUi,
        ): ChannelId? {
            val need = proNeedOf(choice, ui.rows.firstOrNull { it.id == id }, ui.isPro, ui.canAddCustom)
            return when {
                need != null -> {
                    synchronized(lock) { apply { it.copy(panel = ChannelsPanel.NeedsPro(need, id), holder = null) } }
                    null
                }

                else -> {
                    act(choice, id)
                    id.takeIf { choice == Choice.Watch }
                }
            }
        }

        @Suppress("CyclomaticComplexMethod") // One branch for each choice.
        private fun act(
            choice: Choice,
            id: ChannelId,
        ) = when (choice) {
            // The panel is closed in the model first, so the screen is finished with nothing open over it.
            Choice.Watch -> {
                dismiss()
            }

            Choice.SwitchOn -> {
                switchOn(id)
            }

            Choice.SwitchOff -> {
                switchOff(id)
            }

            Choice.CopyToCustomise -> {
                openBuilder(BuilderMode.Copy(id))
            }

            Choice.Edit -> {
                openBuilder(BuilderMode.Edit(id))
            }

            Choice.FourByThreeOn, Choice.FourByThreeOff -> {
                frames.toggle(id)
                dismiss()
            }

            Choice.Filler -> {
                openFillerList(id)
            }

            Choice.FillerFollows, Choice.FillerOff, Choice.FillerStationIds, Choice.FillerVideos, Choice.FillerBoth -> {
                setFiller(id, choice)
            }

            Choice.Watched -> {
                openWatchedList(id)
            }

            Choice.WatchedInclude, Choice.WatchedSkip, Choice.WatchedPrefer -> {
                setWatched(id, choice)
            }

            Choice.ChangeNumber -> {
                startNumber(id)
            }

            Choice.DefaultNumber -> {
                defaultNumber(id)
            }

            Choice.About -> {
                openAbout(id)
            }

            Choice.Confirm, Choice.Cancel, Choice.SeePro -> {
                Unit
            }
        }

        private fun confirm(panel: ChannelsPanel?) {
            when (panel) {
                is ChannelsPanel.ConfirmOptIn -> confirmOptIn()
                is ChannelsPanel.Swap -> swap()
                is ChannelsPanel.ConfirmForget -> forget()
                null -> reset()
                else -> Unit
            }
        }

        private fun rowsOf(m: ChannelsModel): List<ChannelRow> =
            channelRows(
                m.channels,
                m.reasons,
                m.gettingReady,
                clock.now().toEpochMilliseconds(),
                m.fourByThree,
                m.fillers,
                m.watched,
            )

        /** Focus to the row above or below; the "Use my collections" switch is the first stop and Forget the last. */
        fun move(up: Boolean) {
            synchronized(lock) {
                if (model.builder != null) return
                val ids = model.rows.map { it.id }
                val rows = ids.map { ChannelsFocus.Row(it) }
                val stops =
                    listOf(ChannelsFocus.Household, ChannelsFocus.New) + rows + LAST_STOPS
                val at = stops.indexOf(model.focus)
                val step = if (up) at - 1 else at + 1
                val to = if (at < 0) stops.indexOf(ChannelsFocus.New) else step.coerceIn(0, stops.lastIndex)
                apply { it.copy(focus = stops[to], wantBuilder = null, pendingFocus = null) }
            }
        }

        /**
         * On the switch: flips "Use my collections". On New: opens the builder. On a row: opens its actions. On Reset:
         * asks to reset. On Forget: asks to forget the account's channels.
         */
        fun select() {
            synchronized(lock) {
                if (model.builder != null) return
                when (val focus = model.focus) {
                    is ChannelsFocus.Row -> {
                        apply {
                            it.copy(panel = ChannelsPanel.Actions(focus.id), message = null, pendingFocus = null)
                        }
                    }

                    ChannelsFocus.Household -> {
                        flipHousehold()
                    }

                    ChannelsFocus.New -> {
                        openBuilder(BuilderMode.New)
                    }

                    ChannelsFocus.Reset -> {
                        askReset()
                    }

                    ChannelsFocus.Forget -> {
                        askForget()
                    }

                    null -> {
                        Unit
                    }
                }
            }
        }

        // Flips from the value last asked for, so a second press while a change is out is not lost: it is sent when
        // the first is done. Under [lock].
        private fun flipHousehold() {
            val want = !(model.householdWant ?: model.useMyCollections)
            apply { it.copy(householdWant = want) }
            if (!model.pending) sendHousehold(want)
        }

        // A change that did not go out (the lineup may not be changed, say) leaves no asked-for value behind.
        private fun sendHousehold(want: Boolean) {
            submit(ChannelChange.UseMyCollections(want))
            synchronized(lock) { if (!model.pending) apply { it.copy(householdWant = null) } }
        }

        // Shows the builder for [mode] when the lineup can be written; the focus stays on what it left from.
        private fun openBuilder(mode: BuilderMode) {
            synchronized(lock) {
                if (!model.settledFor(mode)) {
                    // Not known yet whether the lineup can be written, or whether another channel fits: ask again when
                    // it is, but not for ever.
                    apply { it.copy(wantBuilder = mode, panel = null, holder = null, message = null) }
                    giveUpWaitingLater(model.generation, mode)
                    return
                }
                if (notEditable() || atCustomCap(mode)) return
                apply { it.copy(builder = mode, panel = null, holder = null, message = null, pendingFocus = null) }
            }
        }

        // A new channel (made or copied) is refused with a note while the free allowance is used up; an edit is free
        // (#793). The domain's create is the binding check. Under [lock].
        private fun atCustomCap(mode: BuilderMode): Boolean {
            if (mode is BuilderMode.Edit || model.canAddCustom != false) return false
            apply { capReached(it).copy(holder = null) }
            return true
        }

        // A wait that is still on after ACCESS_WAIT is dropped and says so; one that resolved (or was cancelled by a
        // key) is left alone, and a newer wait is not cut short by an older timer.
        private fun giveUpWaitingLater(
            generation: Int,
            mode: BuilderMode,
        ) {
            waiting?.cancel()
            waiting =
                scope.launch {
                    delay(ACCESS_WAIT)
                    change(generation) {
                        if (it.wantBuilder == mode && !it.settledFor(mode)) {
                            it.copy(wantBuilder = null, message = ChannelsMessage.NotReady)
                        } else {
                            it
                        }
                    }
                }
        }

        /** The builder was left without making a channel: the list shows again, on the row or New it left from. */
        fun builderClosed() {
            synchronized(lock) { apply { it.copy(builder = null, pendingFocus = null) } }
        }

        /**
         * The builder made (or changed) the channel [id]. With [andWatch] the screen is finished and the channel to
         * tune is returned; without it the list shows again, on that channel's row once the row is there.
         */
        fun builderSaved(
            id: ChannelId,
            andWatch: Boolean,
        ): ChannelId? {
            synchronized(lock) {
                apply { it.copy(builder = null, pendingFocus = if (andWatch) null else id) }
            }
            return id.takeIf { andWatch }
        }

        /** Closes the panel, else the reset question, else the message. */
        fun dismiss() {
            synchronized(lock) {
                if (model.builder == null) apply(::dismissed)
            }
        }

        /** See Pro on a note: the purchase screen shows over the list, the note staying under it. */
        fun seePro() = synchronized(lock) { apply(::seeingProFromNote) }

        /**
         * See Pro on the builder's own Pro line (#1146): the purchase screen shows over the builder. Only with a store,
         * as on the list's note; the builder offers it only then, and the keys stay the builder's until Back.
         */
        fun seeProFromBuilder() = synchronized(lock) { apply(::seeingProFromBuilder) }

        /**
         * The purchase screen has finished (Back): the viewer is where they were, on the note, which closes when Pro
         * was bought meanwhile (it has nothing left to say).
         */
        fun proDone() {
            synchronized(lock) {
                apply { m -> if (m.isPro) m.copy(seeingPro = false, panel = null) else m.copy(seeingPro = false) }
            }
        }

        /** Opens the properties sheet over the list for [id]; its rules are read while it shows. */
        fun openAbout(id: ChannelId) {
            synchronized(lock) {
                if (model.builder != null || model.channels.none { it.id == id }) return
                apply { it.copy(panel = null, holder = null, about = id) }
            }
        }

        fun switchOn(id: ChannelId) {
            val asks =
                synchronized(lock) {
                    if (notEditable()) return
                    val optIn = model.channels.firstOrNull { it.id == id }?.optIn == true
                    if (optIn) apply { it.copy(panel = ChannelsPanel.ConfirmOptIn(id)) }
                    optIn
                }
            if (!asks) submit(ChannelChange.SwitchOn(id, confirmedOptIn = false))
        }

        /** When the lineup may not be changed: closes what is open, says so, and returns true. Under [lock]. */
        private fun notEditable(): Boolean {
            if (model.access == LineupAccess.Editable) return false
            apply {
                it.copy(panel = null, holder = null, confirmingReset = false, message = ChannelsMessage.NotEditable)
            }
            return true
        }

        fun confirmOptIn() {
            val id = synchronized(lock) { (model.panel as? ChannelsPanel.ConfirmOptIn)?.id } ?: return
            submit(ChannelChange.SwitchOn(id, confirmedOptIn = true))
        }

        fun switchOff(id: ChannelId) = submit(ChannelChange.SwitchOff(id))

        /** Opens the number dialog for [id], at its number (or the first free band's start). */
        fun startNumber(id: ChannelId) {
            synchronized(lock) {
                val c = model.channels.firstOrNull { it.id == id } ?: return
                if (notEditable()) return
                val start = c.number ?: ChannelNumbers.startFor(c.kid)
                apply { it.copy(panel = ChannelsPanel.Number(id, start)) }
            }
        }

        fun setNumber(
            id: ChannelId,
            number: Int,
        ) = submit(ChannelChange.SetNumber(id, number))

        fun defaultNumber(id: ChannelId) = submit(ChannelChange.ClearNumber(id))

        // The Filler row opens the list of what [id] can be on (#1884).
        private fun openFillerList(id: ChannelId) {
            synchronized(lock) { apply { it.copy(panel = ChannelsPanel.FillerPick(id)) } }
        }

        // Gives [id] the filler [choice] stands for (#1821, #1884) and closes the list; the row now says it.
        private fun setFiller(
            id: ChannelId,
            choice: Choice,
        ) {
            val (generation, account, own) =
                synchronized(lock) {
                    val account = model.account ?: return
                    apply(::fillerClosed)
                    Triple(model.generation, account, model.fillers[id])
                }
            scope.launch {
                if (!fillers.set(account, id, choice.fillerOption(own))) {
                    change(generation) { it.copy(message = ChannelsMessage.SaveFailed) }
                }
            }
        }

        // The Watched row opens the list of what [id] can do with played titles (#95).
        private fun openWatchedList(id: ChannelId) {
            synchronized(lock) { apply { it.copy(panel = ChannelsPanel.WatchedPick(id)) } }
        }

        // Gives [id] the watched setting [choice] stands for (#95) and closes the list; the row now says it.
        private fun setWatched(
            id: ChannelId,
            choice: Choice,
        ) {
            val policy = choice.watchedPolicy() ?: return
            val (generation, account) =
                synchronized(lock) {
                    val account = model.account ?: return
                    apply(::fillerClosed)
                    model.generation to account
                }
            scope.launch {
                if (!watched.setWatchedPolicy(account, id, policy)) {
                    change(generation) { it.copy(message = ChannelsMessage.SaveFailed) }
                }
            }
        }

        /** Takes the number from the holder the Swap panel names, who gets this channel's number. */
        fun swap() {
            submit(synchronized(lock) { swapChange(model) } ?: return)
        }

        private fun submit(change: ChannelChange) {
            val (generation, account) =
                synchronized(lock) {
                    if (notEditable() || model.pending || model.choosing) return
                    val account = model.account ?: return
                    apply { it.copy(pending = true) }
                    model.generation to account
                }
            scope.launch {
                val result = editor.change(account, change)
                change(generation) { applyResult(it, change, result) }
                // A household press that came while any change was out is sent now if it differs from the value in
                // force (the one just sent, else the one shown by the lineup); otherwise it is dropped.
                val send =
                    synchronized(lock) {
                        val want = model.householdWant
                        val sent = (change as? ChannelChange.UseMyCollections)?.on
                        val inForce = sent ?: model.useMyCollections
                        if (want != null && want != inForce) {
                            want
                        } else {
                            if (want != null) this@ChannelsViewModel.apply { it.copy(householdWant = null) }
                            null
                        }
                    }
                if (send != null && !(change is ChannelChange.UseMyCollections && result != ChangeResult.Done)) {
                    sendHousehold(send)
                }
            }
        }

        fun askReset() {
            synchronized(lock) {
                when {
                    notEditable() -> Unit
                    !model.isPro -> apply { it.copy(panel = ChannelsPanel.NeedsPro(ProNeed.Reset)) }
                    else -> apply { it.copy(confirmingReset = true, panel = null) }
                }
            }
        }

        fun reset() {
            val (generation, account) =
                synchronized(lock) {
                    if (notEditable() || model.pending || model.choosing) return
                    val account = model.account ?: return
                    apply {
                        it.copy(
                            confirmingReset = false,
                            choosing = true,
                            panel = null,
                            message = null,
                            listsDuringReset = 0,
                            awaitingList = false,
                        )
                    }
                    model.generation to account
                }
            scope.launch {
                val result = editor.reset(account)
                change(generation) { resetDone(it, result) }
            }
        }

        /** Asks to forget the account's channels: free of Pro, shut wherever a reset is (nothing can be written). */
        fun askForget() = synchronized(lock) { if (!notEditable()) apply(::forgetAsked) }

        /**
         * Forgets the account's channels once the viewer has said yes to the question (a press with none open does
         * nothing); [forgetDone] shows how it ended, and a forget that did not finish is never reported as done.
         */
        fun forget() {
            val (generation, account) =
                synchronized(lock) {
                    val account = model.account
                    val started = forgetStarted(model)
                    if (started == null || account == null || notEditable()) return
                    apply { started }
                    model.generation to account
                }
            scope.launch {
                val forgotten = editor.forget(account)
                change(generation) { forgetDone(it, forgotten) }
            }
        }
    }

// The rules just read for [id]: the sheet's properties, and whether its own rules air filler.
private fun ChannelsModel.withRead(
    id: ChannelId,
    read: ChannelProperties,
): ChannelsModel = copy(properties = read, rulesFiller = withRules(id, read))

private fun ChannelsModel.withRules(
    id: ChannelId,
    read: ChannelProperties,
): Set<ChannelId> = if (read.airsOwnFiller) rulesFiller + id else rulesFiller - id
