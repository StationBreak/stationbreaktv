// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.FakeSyncNow
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryStatus
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.KidsLock
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelHoldingsReader
import tv.stationbreak.core.domain.lineup.ChannelIdentityReader
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.FakeChannelEditor
import tv.stationbreak.core.domain.lineup.FakeSchedule
import tv.stationbreak.core.domain.lineup.RestOfToday
import tv.stationbreak.core.domain.lineup.ScheduleBuild
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH9
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.slate
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import tv.stationbreak.core.domain.selection.FakeLibraryChoices
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import kotlin.time.Clock
import kotlin.time.Instant

/** A schedule that lets a test change the lineup as the guide asks for it. */
internal class HookedSchedule(
    val inner: FakeSchedule,
) : ScheduleSource by inner {
    var calls = 0
    var onSchedule: (call: Int) -> Unit = {}

    /** Runs after the call has its answer, before it returns it. */
    var afterSchedule: (call: Int) -> Unit = {}

    /** When set, an `AsNeeded` read waits for it (a slow build). */
    var asNeededGate: CompletableDeferred<Unit>? = null

    /** When set, a `CachedOnly` read has no answer at all. */
    var cachedNull = false

    /** When set, the answer to a `CachedOnly` read, in place of the lineup's. */
    var cachedAnswer: ScheduleWindow? = null

    /** When set, the answer to an `AsNeeded` read, in place of the lineup's. */
    var asNeededAnswer: ScheduleWindow? = null

    /** When set, a `CachedOnly` read waits for it (a slow read of what is built). */
    var cachedGate: CompletableDeferred<Unit>? = null

    override suspend fun schedule(
        from: Instant,
        until: Instant,
        build: ScheduleBuild,
    ): ScheduleWindow? {
        calls++
        onSchedule(calls)
        if (build == ScheduleBuild.AsNeeded) asNeededGate?.await()
        if (build == ScheduleBuild.CachedOnly) cachedGate?.await()
        val cached = build == ScheduleBuild.CachedOnly
        val said = if (cached) cachedAnswer else asNeededAnswer
        return when {
            cached && cachedNull -> null
            said != null -> said
            else -> inner.schedule(from, until, build).also { afterSchedule(calls) }
        }
    }
}

/** A lineup a test changes while channel management shows. */
internal class FakeChannels(
    initial: List<ChannelSummary> = emptyList(),
) : ChannelRepository {
    val list = MutableStateFlow(initial)

    override fun channels(account: LibraryAccount): Flow<List<ChannelSummary>> = list

    override fun activeChannels(): Flow<List<ChannelSummary>> = list
}

/** What the guide's ViewModel tests share: a lineup, a clock the test moves, and a guide on them. */
@OptIn(SecretAccess::class)
open class GuideRig {
    internal val fake = FakeSchedule()
    internal val schedule = HookedSchedule(fake)
    internal val server = FakeMediaServer()
    internal val sessions = SessionRepository(InMemorySecretStore(), server)
    internal val lineupList = FakeChannels()

    /** The saved library's state the guide reads; none until a test sets it. */
    internal val libraryStatus = MutableStateFlow<LibraryStatus?>(null)
    internal var filler: GuideFiller = GuideFiller.None
    internal var restOfToday: RestOfToday? = null

    /** The stored library selection the guide reads (spec 26); none stored by default. */
    internal val choices = FakeLibraryChoices(null)

    /** The Kids Mode lock the guide reads (#789); off with no PIN by default. */
    internal val kidsLock = FakeKidsLock()

    /** The lock the guide is built over: [kidsLock], unless a test swaps in one that has not been read yet. */
    internal var kidsForGuide: KidsLock = kidsLock

    /** How many times the guide asked for the stored hours to be deleted (Turn off Family Mode, settings cleared). */
    internal var hoursCleared = 0

    /** Makes the guide's delete of the stored hours fail, as a write error would. */
    internal var hoursClearFails = false

    /** The moved-channel note's pending notices and their acknowledgement (#1107), as the lineup holds them. */
    internal val movedEditor = FakeChannelEditor()
    private val movedAccount = LibraryAccount(ServerId("srv1"), UserId("u1"))

    /** Sync now as the guide's Settings panel starts it (spec 26); idle by default. */
    internal val syncNow = FakeSyncNow()

    // Channel 7 airs half-hour programs, channel 5 hour-long ones, channel 9 a long program, a slate, then more.
    internal fun lineup(
        untilMin: Long = 600,
        stopCh7AtMin: Long = untilMin,
    ) {
        fake.channels.clear()
        fake.channel(CH7, 7, halfHours(stopCh7AtMin))
        fake.channel(CH5, 5, (0 until untilMin step 60).map { program(it, it + 60, 200 + (it / 60).toInt()) })
        fake.channel(
            CH9,
            9,
            (
                listOf(program(0, 150, 300), slate(150, 210)) +
                    (210 until untilMin step 60).map { program(it, it + 60, 301 + (it / 60).toInt()) }
            ).filter { it.startMs < T0 + untilMin * MIN },
        )
    }

    internal fun halfHours(
        untilMin: Long,
        fromMin: Long = 0,
    ): List<AiringBlock> = (fromMin until untilMin step 30).map { program(it, it + 30, 100 + (it / 30).toInt()) }

    /** A program from [fromMin] to [extraMs] past [toMin]: back-to-back programs end on any second (#440). */
    internal fun offMinute(
        fromMin: Long,
        toMin: Long,
        extraMs: Long,
        n: Int,
    ): AiringBlock = program(fromMin, toMin, n).let { it.copy(endMs = it.endMs + extraMs) }

    /** Channel 7 with no cell starting at 90: one runs 0 to 95 and the next 95 to 120. */
    internal fun splitAround90(untilMin: Long = 600): List<AiringBlock> =
        listOf(program(0, 95, 900), program(95, 120, 901)) + halfHours(untilMin, fromMin = 120)

    /** How far behind the scheduler the clock's next [lagReads] reads are; the reads after them are on time again. */
    internal var lagNextReadMs = 0L

    /** How many reads [lagNextReadMs] holds for. */
    internal var lagReads = 1

    /** Where the guide reads and builds, when a test keeps it apart from the main thread's dispatcher. */
    internal var work: CoroutineDispatcher? = null

    /** The logos the guide's panel is offered; none unless a test brings some. */
    internal var logos: GuideLogos = GuideLogos.None

    /** What the channel box is told a channel holds; nothing unless a test brings some (#757). */
    internal var holdings: ChannelHoldingsReader = ChannelHoldingsReader.None
    internal var identities: ChannelIdentityReader = ChannelIdentityReader.None

    internal fun TestScope.clock(startMin: Long) =
        object : Clock {
            override fun now(): Instant {
                val lag = lagNextReadMs
                if (lag != 0L && --lagReads <= 0) {
                    lagNextReadMs = 0L
                    lagReads = 1
                }
                return Instant.fromEpochMilliseconds(T0 + startMin * MIN + testScheduler.currentTime - lag)
            }
        }

    internal suspend fun TestScope.newGuide(startMin: Long): GuideViewModel {
        val address = ServerAddress(Scheme.Https, "jellyfin.example", 443)
        val info = ServerInfo("Home", ServerId("srv1"), ServerVersion(12, 2, 0))
        sessions.save(Session(UserId("u1"), AccessToken("fake-token-0123"), info, address, null, true))
        val dispatcher = StandardTestDispatcher(testScheduler)
        val cache = ProgramDetailsCache(server, sessions, CoroutineScope(SupervisorJob() + dispatcher))
        return GuideViewModel(
            schedule,
            cache,
            clock(startMin),
            work ?: dispatcher,
            lineupList,
            selection = choices.selection,
            sync = syncNow,
            logos = logos,
            holdings = holdings,
            identities = identities,
            kids = kidsForGuide,
            peekMoved = { movedEditor.peekMovedNotices(movedAccount) },
            acknowledgeMoved = { movedEditor.acknowledgeMoved(movedAccount) },
            clearHours = { !hoursClearFails.also { hoursCleared++ } },
            filler = filler,
            restOfToday = restOfToday,
            libraryStatus = libraryStatus,
            main = dispatcher,
        )
    }

    /** Runs [body] with a guide whose clock reads [startMin] minutes into the test day, and stops it after. */
    internal fun guideTest(
        startMin: Long = 65,
        body: suspend TestScope.(GuideViewModel) -> Unit,
    ) = runTest {
        lineup()
        val vm = newGuide(startMin)
        try {
            body(vm)
        } finally {
            vm.close()
        }
    }

    internal fun TestScope.after(ms: Long) {
        testScheduler.advanceTimeBy(ms)
        testScheduler.runCurrent()
    }

    internal fun min(m: Long) = T0 + m * MIN

    internal fun GuideViewModel.ready() = snapshot.value.state as GuideState.Ready

    internal fun GuideViewModel.focused() = checkNotNull(snapshot.value.focus)

    // The two halves of the snapshot, each as it changes.
    internal fun GuideViewModel.states() = snapshot.map { it.state }.distinctUntilChanged()

    internal fun GuideViewModel.focuses() = snapshot.map { it.focus }.distinctUntilChanged()
}
