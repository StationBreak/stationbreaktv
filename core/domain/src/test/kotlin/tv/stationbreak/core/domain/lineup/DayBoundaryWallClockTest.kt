// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The broadcast day starts at 06:00 at the lineup's fixed standard UTC offset, with no daylight saving. Where a zone
 * has summer time, that is 07:00 on the wall clock while it is on (the guide docs say so). The offset is not changed,
 * because that would move existing lineups; these pin the behaviour.
 */
class DayBoundaryWallClockTest {
    private fun service(offsetMinutes: Int) =
        LineupService(RecordingStore(), CountingLibrary(), Clock.System, { offsetMinutes }, {}, TestCatalog)

    private fun boundaryAfter(
        offsetMinutes: Int,
        now: String,
    ): Instant =
        Instant.fromEpochMilliseconds(
            service(offsetMinutes).nextBoundary(null, Instant.parse(now).toEpochMilliseconds()),
        )

    private fun wallClock(
        at: Instant,
        zone: String,
    ): String =
        java.time.Instant
            .ofEpochMilli(at.toEpochMilliseconds())
            .atZone(ZoneId.of(zone))
            .toLocalTime()
            .toString()

    @Test
    fun usEasternStandardOffsetIsSixAmInWinterAndSevenAmInSummer() {
        val winter = boundaryAfter(-300, "2026-01-15T12:00:00Z")
        val summer = boundaryAfter(-300, "2026-07-15T12:00:00Z")
        assertEquals(Instant.parse("2026-01-16T11:00:00Z"), winter)
        assertEquals(Instant.parse("2026-07-16T11:00:00Z"), summer)
        assertEquals("06:00", wallClock(winter, "America/New_York"))
        assertEquals("07:00", wallClock(summer, "America/New_York"))
    }

    @Test
    fun theBoundaryIsAt1100ZEveryDayOfTheYearForAFixedOffset() {
        val days = listOf("2026-03-07", "2026-03-08", "2026-03-09", "2026-11-01", "2026-11-02")
        for (day in days) {
            val boundary = boundaryAfter(-300, day + "T12:00:00Z")
            assertEquals(11, boundary.toEpochMilliseconds() / 3_600_000L % 24)
            assertEquals(0L, boundary.toEpochMilliseconds() % 3_600_000L)
        }
    }

    @Test
    fun aZoneWithNoDaylightSavingStaysAtSixAmOnTheWallClock() {
        for (now in listOf("2026-01-15T12:00:00Z", "2026-07-15T12:00:00Z")) {
            val boundary = boundaryAfter(330, now)
            assertEquals("06:00", wallClock(boundary, "Asia/Kolkata"), now)
            assertEquals(Instant.parse(now.substring(0, 8) + "16T00:30:00Z"), boundary, now)
        }
    }

    @Test
    fun aSouthernZoneIsSevenAmInItsSummerJanuaryAndSixAmInJuly() {
        val january = boundaryAfter(600, "2026-01-15T12:00:00Z")
        val july = boundaryAfter(600, "2026-07-15T12:00:00Z")
        assertEquals(Instant.parse("2026-01-15T20:00:00Z"), january)
        assertEquals(Instant.parse("2026-07-15T20:00:00Z"), july)
        assertEquals("07:00", wallClock(january, "Australia/Sydney"))
        assertEquals("06:00", wallClock(july, "Australia/Sydney"))
    }

    @Test
    fun aSavedLineupsOwnOffsetWinsOverTheDevicesCurrentOne() {
        val saved = lineupOf(offset = -300)
        val boundary = service(600).nextBoundary(saved, Instant.parse("2026-01-15T12:00:00Z").toEpochMilliseconds())
        assertEquals(Instant.parse("2026-01-16T11:00:00Z"), Instant.fromEpochMilliseconds(boundary))
    }
}
