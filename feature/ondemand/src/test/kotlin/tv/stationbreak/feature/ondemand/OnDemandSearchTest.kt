// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.InMemoryRecentSearches
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.LogoCache
import tv.stationbreak.core.domain.details.LogoStore
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.details.ResumeReader
import tv.stationbreak.core.domain.details.TitleStatusReader
import tv.stationbreak.core.domain.kids.KidsCap
import tv.stationbreak.core.domain.kids.KidsLockState
import tv.stationbreak.core.domain.kids.KidsLockView
import tv.stationbreak.core.domain.lineup.OnDemandCatalog
import tv.stationbreak.core.domain.lineup.OnDemandCatalogReader
import tv.stationbreak.core.domain.lineup.OnDemandChannel
import tv.stationbreak.core.domain.lineup.OnDemandTitle
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.core.domain.ondemand.OnDemandHandoff
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.time.Clock
import kotlin.time.Instant

/** Search in the view model: the wait after the last keystroke, and the searches kept. */
@OptIn(ExperimentalCoroutinesApi::class)
class OnDemandSearchTest {
    private val main = StandardTestDispatcher()

    @Before
    fun setUp() = kotlinx.coroutines.Dispatchers.setMain(main)

    @After
    fun tearDown() = kotlinx.coroutines.Dispatchers.resetMain()

    private val names = mapOf(id(1) to "Apple Pie", id(2) to "Apple Tree", id(3) to "Zebra")
    private val account = LibraryAccount(ServerId("srv"), UserId("u"))
    private val searches = InMemoryRecentSearches()

    private fun library(): LibraryRepository =
        object : LibraryRepository by InMemoryLibraryRepository() {
            override fun activeAccount(): Flow<LibraryAccount?> = flowOf(account)

            override suspend fun titleNames(
                account: LibraryAccount,
                ids: Set<CanonicalId>,
            ) = names.filterKeys { it in ids }
        }

    private fun TestScope.model(): OnDemandViewModel {
        val server = FakeMediaServer()
        val sessions = SessionRepository(InMemorySecretStore(), server)
        val scope = CoroutineScope(SupervisorJob() + main)
        val titles = names.keys.mapIndexed { n, id -> OnDemandTitle(id, ScheduleItemKind.Movie, n.toLong(), null) }
        val catalog = OnDemandCatalog(listOf(OnDemandChannel(CH5, 5, "Five", null, titles)), titles)
        val reader =
            object : OnDemandCatalogReader {
                override suspend fun read(at: Instant) = catalog
            }
        val lock =
            object : KidsLockView {
                override val state = flowOf(KidsLockState(false, KidsCap.Kids, false))
            }
        return OnDemandViewModel(
            reader,
            library(),
            Clock.System,
            ProgramDetailsCache(server, sessions, scope),
            TitleStatusReader(server, sessions),
            OnDemandHandoff(),
            LogoCache(server, sessions, NoLogos, scope, main),
            lock,
            searches,
            ResumeReader(server, sessions),
        )
    }

    private object NoLogos : LogoStore {
        override fun get(
            account: String,
            key: String,
        ): ByteArray? = null

        override fun put(
            account: String,
            key: String,
            bytes: ByteArray,
        ) = Unit

        override fun retainOnly(account: String?) = Unit
    }

    // The filter runs on Dispatchers.Default: wait, in real time, for the answer to land back on the main dispatcher.
    private fun TestScope.ready(
        model: OnDemandViewModel,
        until: (OnDemandState.Ready) -> Boolean,
    ): OnDemandState.Ready {
        repeat(WAITS) {
            runCurrent()
            (model.state.value as? OnDemandState.Ready)?.takeIf(until)?.let { found -> return found }
            pause()
        }
        error("no such state: ${model.state.value}")
    }

    @Test
    fun aSearchWaitsForTheTypingToStopThenRanksTheStartsFirst() =
        runTest(main) {
            val model = model()
            ready(model) { true }
            model.mode(BrowseMode.Search)
            ready(model) { it.view.mode == BrowseMode.Search }

            model.query("app")
            model.query("apple")
            advanceTimeBy(249)
            assertTrue(model.state.value.let { (it as OnDemandState.Ready).search.results.isEmpty() })
            advanceTimeBy(2)

            val found = ready(model) { it.search.results.isNotEmpty() }
            assertEquals(listOf("Apple Tree", "Apple Pie"), found.search.results.map { it.card.title })
        }

    @Test
    fun aSearchOpenedFromAResultIsKeptForNextTime() =
        runTest(main) {
            val model = model()
            ready(model) { true }
            model.mode(BrowseMode.Search)
            model.query("zeb")
            advanceTimeBy(300)
            val found = ready(model) { it.search.results.isNotEmpty() }

            model.open(
                found.search.results
                    .single()
                    .card,
            )
            runCurrent()
            pause()
            runCurrent()

            assertEquals(listOf("zeb"), searches.kept)
        }

    // Real time, not the test clock: the filter runs on a real thread.
    private fun pause() = Thread.sleep(STEP_MS)

    private companion object {
        const val WAITS = 300
        const val STEP_MS = 10L
    }
}
