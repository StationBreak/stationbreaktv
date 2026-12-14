// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.rules.Source
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** The hardening of the day cache after #532 (#533): what forgets drop, and what a failing listener does not skip. */
class DayCacheHardeningTest {
    private val library = CountingLibrary().apply { seed(fillingLibrary()) }
    private val lineups = RecordingStore()
    private val disk = MemoryDayStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(lineups, library, clock, { 0 }, {}, LineupSeams(TestCatalog, derived = disk))
    private val laughs = starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy")))

    private val held = CountDownLatch(1)
    private val release = CountDownLatch(1)
    private val probeCalls = AtomicInteger()

    // Held once, after the build made its days: another account's forget lands there.
    private val source =
        BuiltInScheduleSource(
            service,
            library,
            probes =
                BuildProbes(
                    threadCpuNanos = {
                        if (probeCalls.incrementAndGet() == 2) {
                            held.countDown()
                            check(release.await(WAIT_SECONDS, TimeUnit.SECONDS)) { "not released" }
                        }
                        -1L
                    },
                ),
            persisted = PersistedDays(disk, "1:100", {}),
        ) { selectionOf(LIBRARIES) }

    @Test
    fun aListenerThatThrowsDoesNotSkipTheDaysOnDisk() =
        runBlocking<Unit> {
            disk.write(ACCOUNT, "day", byteArrayOf(1))
            service.alsoForget { error("listener broke") }

            service.forget(ACCOUNT)

            assertTrue(disk.names(ACCOUNT).isEmpty(), "the days on disk went though a listener threw")
        }

    @Test
    fun resetForgetsTheDaysAgainAfterItPublishes() =
        runBlocking<Unit> {
            lineups.inner.save(ACCOUNT, LineupCodec.encode(lineupOf(laughs)))
            service.loaded(ACCOUNT)
            val revisions = mutableListOf<Long?>()
            service.alsoForget { revisions += service.lineup(it).value?.revision }

            assertIs<Saved.Ok<*>>(service.reset(ACCOUNT, LIBRARIES))

            assertEquals(2, revisions.size)
            assertEquals(service.lineup(ACCOUNT).value?.revision, revisions.last(), "the last drop saw the new lineup")
        }

    @Test
    fun aListenerThatThrowsDoesNotSkipTheNextListener() =
        runBlocking<Unit> {
            var told = false
            service.alsoForget { error("listener broke") }
            service.alsoForget { told = true }

            service.forget(ACCOUNT)

            assertTrue(told, "the listener after the one that threw was told")
        }

    @Test
    fun anotherAccountsForgetDoesNotStopABuildWritingItsDays() =
        runBlocking<Unit> {
            val others =
                listOf(
                    LibraryAccount(
                        ServerId("d1d1d1d1d1d1d1d1d1d1d1d1d1d1d1d1"),
                        UserId("e2e2e2e2e2e2e2e2e2e2e2e2e2e2e2e2"),
                    ),
                    // Neither ID is a canonical ID: it matches no account, not every other one that has none.
                    LibraryAccount(ServerId("not an id"), UserId("nor this")),
                    LibraryAccount(ServerId("nor an id"), UserId("not this")),
                )

            assertEquals(1, writesWhileForgetting(others), "the build's days were written")
        }

    // The control for the test above: the build is held after it made its days and before it writes them, so its own
    // account's forget (here in another spelling of the same IDs) stops the write. Without it, a hold that moved past
    // the write would let the test above pass whatever a forget did.
    @Test
    fun itsOwnAccountsForgetInAnotherSpellingStopsTheWrite() =
        runBlocking<Unit> {
            val spelled = LibraryAccount(ServerId(dashedUpper(SERVER.value)), UserId("{${USER.value.uppercase()}}"))

            assertEquals(0, writesWhileForgetting(listOf(spelled)), "the build's days were not written")
        }

    // Builds ACCOUNT's days, forgets [forgotten] while the build is held, then lets it finish: the days written.
    @Suppress("InjectDispatcher") // A caller on its own thread: the build is held while the test thread forgets.
    private suspend fun writesWhileForgetting(forgotten: List<LibraryAccount>): Int =
        coroutineScope {
            library.delegate.useAccount(ACCOUNT)
            lineups.inner.save(ACCOUNT, LineupCodec.encode(lineupOf(laughs)))
            service.refresh(ACCOUNT, LIBRARIES)

            val caller = async(Dispatchers.Default) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            assertTrue(held.await(WAIT_SECONDS, TimeUnit.SECONDS), "the build made its days")
            forgotten.forEach { source.forget(it) }
            release.countDown()
            caller.await()
            source.awaitSaves()
            disk.writes
        }

    private fun dashedUpper(id: String): String =
        listOf(0..7, 8..11, 12..15, 16..19, 20..31).joinToString("-") { id.substring(it).uppercase() }

    private companion object {
        const val WAIT_SECONDS = 10L
    }
}
