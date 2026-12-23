// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import org.junit.Assert.assertFalse
import org.junit.Test

/** The Play release ships with Pro locked (#1457), like the Amazon release (ProReleaseGuardTest, #793). */
class ProPlayReleaseGuardTest {
    @Test
    fun thePlayReleaseShipsWithProLocked() {
        assertFalse("PRO_UNLOCKED must be false in the Play release build", BuildConfig.PRO_UNLOCKED)
    }
}
