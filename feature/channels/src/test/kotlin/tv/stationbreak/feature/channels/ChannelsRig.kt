// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:OptIn(ExperimentalCoroutinesApi::class)

package tv.stationbreak.feature.channels

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.kids.NO_FLOOR
import tv.stationbreak.core.domain.lineup.ChangeResult
import tv.stationbreak.core.domain.lineup.ChannelChange
import tv.stationbreak.core.domain.lineup.ChannelEditor
import tv.stationbreak.core.domain.lineup.ChannelKind
import tv.stationbreak.core.domain.lineup.ChannelProperties
import tv.stationbreak.core.domain.lineup.ChannelPropertiesReader
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.ChannelStatus
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.FakeChannelEditor
import tv.stationbreak.core.domain.lineup.FakeReadiness
import tv.stationbreak.core.domain.lineup.FakeSchedule
import tv.stationbreak.core.domain.lineup.HouseholdSetting
import tv.stationbreak.core.domain.lineup.PlayKey
import tv.stationbreak.core.domain.lineup.ResetResult
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.lineup.ShelfReason
import tv.stationbreak.core.domain.lineup.builder.FakeChannelBuilder
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.domain.watched.WatchedSetting
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import kotlin.time.Clock
import kotlin.time.Instant

internal val A = ChannelId("ch-a")
internal val B = ChannelId("ch-b")
internal val C = ChannelId("ch-c")
internal val D = ChannelId("ch-d")

@Suppress("LongParameterList") // A test builder: every field has a default.
internal fun summary(
    id: ChannelId,
    number: Int?,
    state: ChannelStatus = ChannelStatus.On,
    name: String = "Test ${id.value}",
    kind: ChannelKind = ChannelKind.Starter,
    default: Int? = number,
    kid: Boolean = false,
    optIn: Boolean = false,
    shelfReason: ShelfReason? = null,
) = ChannelSummary(
    id,
    number,
    name,
    state,
    kind,
    Instant.fromEpochMilliseconds(T0),
    default,
    kid,
    optIn,
    PlayKey("test"),
    shelfReason,
    floor = NO_FLOOR,
)

internal class FakeChannels(
    initial: List<ChannelSummary> = emptyList(),
) : ChannelRepository {
    val list = MutableStateFlow(initial)

    override fun channels(account: LibraryAccount): Flow<List<ChannelSummary>> = list

    override fun activeChannels(): Flow<List<ChannelSummary>> = list
}

/** The properties reader: the summary of the channel as the fake lineup holds it, and nothing else. */
internal class FakeProperties(
    private val repo: FakeChannels,
) : ChannelPropertiesReader {
    val reads = mutableListOf<Pair<ChannelId, Instant>>()

    override suspend fun read(
        id: ChannelId,
        at: Instant,
    ): ChannelProperties? {
        reads += id to at
        val summary = repo.list.value.firstOrNull { it.id == id } ?: return null
        return ChannelProperties(summary, null, null, emptyList(), null, null, null)
    }
}

internal class FakeHousehold : HouseholdSetting {
    val flag = MutableStateFlow(true)

    val changesAt = MutableStateFlow(6 * 3_600_000L)

    override fun useMyCollections(account: LibraryAccount): Flow<Boolean> = flag

    override fun changesStartAt(account: LibraryAccount): Flow<Long> = changesAt
}

/** The fake editor, which waits for a gate a test sets before it answers (a slow save or reset). */
internal class GatedEditor(
    val inner: FakeChannelEditor,
) : ChannelEditor by inner {
    var changeGate: CompletableDeferred<Unit>? = null
    var resetGate: CompletableDeferred<Unit>? = null
    var forgetGate: CompletableDeferred<Unit>? = null

    override suspend fun change(
        account: LibraryAccount,
        change: ChannelChange,
    ): ChangeResult {
        changeGate?.await()
        return inner.change(account, change)
    }

    override suspend fun reset(account: LibraryAccount): ResetResult {
        resetGate?.await()
        return inner.reset(account)
    }

    override suspend fun forget(account: LibraryAccount): Boolean {
        forgetGate?.await()
        return inner.forget(account)
    }
}

/** [ChannelFrames] in memory: a toggle shows at once. */
internal class FakeFrames : ChannelFrames {
    override val marked = MutableStateFlow(emptySet<String>())

    override fun toggle(id: ChannelId) {
        marked.value = if (id.value in marked.value) marked.value - id.value else marked.value + id.value
    }
}

/** [ChannelFillers] in memory: a choice shows at once, and a write can be made to fail. */
internal class FakeFillers : ChannelFillers {
    val chosen = MutableStateFlow(emptyMap<ChannelId, FillerChoice>())

    /** The filler for all channels, and the library its videos come from (#1884). */
    val default = MutableStateFlow<FillerChoice>(FillerChoice.Off)
    val library = MutableStateFlow<CanonicalId?>(null)
    var failing = false

    /** The channels whose own rules air filler. */
    val ownRules = mutableSetOf<ChannelId>()

    override suspend fun airsOwnFiller(
        id: ChannelId,
        at: Instant,
    ): Boolean = id in ownRules

    /** The names the server gives its libraries. */
    val names = mutableMapOf<CanonicalId, String>()

    override suspend fun libraryName(
        account: LibraryAccount,
        library: CanonicalId,
    ): String? = names[library]

    override fun choices(account: LibraryAccount) =
        combine(chosen, default, library) { own, all, from ->
            own.entries.fold(FillerChoices.NONE.withDefault(all, 0).withLibrary(from, 0)) { acc, (id, choice) ->
                acc.with(id, choice, 0)
            }
        }

    override suspend fun set(
        account: LibraryAccount,
        id: ChannelId,
        choice: FillerChoice?,
    ): Boolean {
        if (failing) return false
        chosen.value = if (choice == null) chosen.value - id else chosen.value + (id to choice)
        return true
    }
}

/** What the ViewModel tests share: fakes for every port and a ViewModel on them. */
internal class ChannelsRig(
    scope: TestScope,
    channels: List<ChannelSummary> = emptyList(),
) {
    val account = LibraryAccount(ServerId("srv1"), UserId("u1"))
    val library = InMemoryLibraryRepository()
    val repo = FakeChannels(channels)
    val household = FakeHousehold()
    val editor = FakeChannelEditor()
    val gated = GatedEditor(editor)
    val pro = FakeProEntitlement()
    val builder = FakeChannelBuilder()
    val schedule = FakeSchedule()
    val properties = FakeProperties(repo)
    val readiness = FakeReadiness()
    val clock: Clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(T0)
        }

    /** Whether the store is available (#99): off by default, as in the Amazon release before its adapter. */
    val offered = MutableStateFlow(false)
    val frames = FakeFrames()
    val fillers = FakeFillers()
    val watched = FakeWatched()
    val vm =
        ChannelsViewModel(
            library,
            repo,
            household,
            gated,
            pro,
            builder,
            schedule,
            properties,
            readiness,
            clock,
            StandardTestDispatcher(scope.testScheduler),
            frames,
            offered,
            fillers,
            watched,
        )
    val ui get() = vm.ui.value

    suspend fun open(
        scope: TestScope,
        current: ChannelId? = null,
    ) {
        library.useAccount(account)
        vm.open(current)
        scope.runCurrent()
    }
}

internal fun channelsTest(
    channels: List<ChannelSummary> = emptyList(),
    body: suspend TestScope.(ChannelsRig) -> Unit,
) = runTest {
    val rig = ChannelsRig(this, channels)
    body(rig)
}

/** [WatchedSetting] in memory: a choice shows at once, and a write can be made to fail. */
internal class FakeWatched : WatchedSetting {
    val chosen = MutableStateFlow(WatchedChoices.NONE)
    var failing = false
    val writes = mutableListOf<Pair<ChannelId, WatchedPolicy>>()

    override fun watchedChoices(account: LibraryAccount) = chosen

    override suspend fun setWatchedPolicy(
        account: LibraryAccount,
        id: ChannelId,
        policy: WatchedPolicy,
    ): Boolean {
        writes += id to policy
        if (failing) return false
        chosen.value = chosen.value.with(id, policy, 0L)
        return true
    }
}
