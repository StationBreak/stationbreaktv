// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.signin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The sign-in screen's single Back: Quick Connect and the stack's up-to-server never both act. */
class SignInBackTest {
    @Test
    fun quickConnectShowingCancelsItAndStaysOnTheForm() {
        assertEquals(SignInBack.CancelQuickConnect, signInBack(quickConnect = true, upOnBack = false))
    }

    @Test
    fun quickConnectWinsOverUpToTheServerScreen() {
        assertEquals(SignInBack.CancelQuickConnect, signInBack(quickConnect = true, upOnBack = true))
    }

    @Test
    fun withNothingBeneathBackGoesUpToTheServerScreen() {
        assertEquals(SignInBack.EditAddress, signInBack(quickConnect = false, upOnBack = true))
    }

    @Test
    fun withAScreenBeneathBackIsLeftToThePlatform() {
        assertNull(signInBack(quickConnect = false, upOnBack = false))
    }
}
