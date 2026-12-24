// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Where a title is now (#1627): the channels that carry it, and, separately, its next airing in the built days. */
class BuiltInTitleWhereaboutsTest {
    private val library = CountingLibrary()
    private val store = RecordingStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)
    private val source = BuiltInScheduleSource(service, library) { selectionOf(LIBRARIES) }
    private val whereabouts = BuiltInTitleWhereabouts(source, library, clock)
    private val laughs = starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy")))
    private val whodunit = starter("whodunit", 210, ChannelState.On, rules("Whodunit", Source.Genre("Crime")))

    // Twelve comedies of 30 minutes, one 30-minute crime film, and a western no channel carries.
    private val comedies = (0 until 12).map { id(100 + it) }
    private val crime = id(150)
    private val western = id(160)

    init {
        runBlocking { library.delegate.useAccount(ACCOUNT) }
        library.seed(comedies.indices.map { movie(100 + it, "Comedy", rating = "R", runtimeMs = 30 * MINUTE) })
        library.seed(movie(150, "Crime", rating = "R", runtimeMs = 30 * MINUTE))
        library.seed(movie(160, "Western", rating = "R", runtimeMs = 30 * MINUTE))
        runBlocking { store.inner.save(ACCOUNT, LineupCodec.encode(lineupOf(laughs, whodunit))) }
    }

    private fun where(ids: Set<CanonicalId>) = checkNotNull(runBlocking { whereabouts.of(ids) })

    @Test
    fun aTitleIsCarriedByTheChannelsWhoseDayHoldsIt() {
        val found = where(setOf(comedies.first(), crime))

        assertEquals(listOf(110), found.getValue(comedies.first()).carriedBy.map { it.number })
        assertEquals(listOf(210), found.getValue(crime).carriedBy.map { it.number })
    }

    @Test
    fun aTitleNoChannelCarriesIsCarriedByNone_andHasNoNextAiring() {
        val found = where(setOf(western)).getValue(western)

        assertTrue(found.carriedBy.isEmpty())
        assertNull(found.next)
    }

    @Test
    fun theNextAiringIsTheFirstBlockFromNowOnTheChannelThatCarriesIt() {
        val nowMs = NOON.toEpochMilliseconds()
        val found = where(setOf(crime)).getValue(crime)

        val next = assertNotNull(found.next)
        assertEquals(210, next.channel.number)
        assertTrue(next.startMs + 30 * MINUTE > nowMs, "it ends after now")
        assertEquals(next.startMs <= nowMs, next.onAirNow)
    }

    @Test
    fun carriedAndNextAreSeparateAnswers() {
        // Twelve 30-minute comedies fill 6 hours of a day that is 24 hours long: some are carried and not yet on.
        val found = where(comedies.toSet())

        val carriedOnly = comedies.filter { found.getValue(it).let { w -> w.carriedBy.isNotEmpty() && w.next == null } }
        val scheduled = comedies.filter { found.getValue(it).next != null }
        assertTrue(scheduled.isNotEmpty(), "some comedy airs in the built days")
        assertEquals(comedies.size, scheduled.size + carriedOnly.size, "every comedy is carried")
    }

    @Test
    fun noTitlesAskedMeansAnEmptyAnswer() {
        assertEquals(emptyMap(), where(emptySet()))
    }

    private companion object {
        const val MINUTE = 60_000L
    }
}
