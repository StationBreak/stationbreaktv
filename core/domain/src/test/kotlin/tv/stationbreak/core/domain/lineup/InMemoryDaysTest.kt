// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import kotlin.test.Test

/** #1416: with no source made yet there are no days in memory, so a sign-out has nothing to drop. */
class InMemoryDaysTest {
    private val account =
        LibraryAccount(
            ServerId("a0a0a0a0a0a0a0a0a0a0a0a0a0a0a0a0"),
            UserId("b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0"),
        )

    @Test
    fun aForgetBeforeTheSourceIsHeldDoesNothingAndDoesNotThrow() {
        runBlocking { InMemoryDays().forget(account) }
    }
}
