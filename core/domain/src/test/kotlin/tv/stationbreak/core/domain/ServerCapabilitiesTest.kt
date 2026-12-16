// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ServerCapabilitiesTest {
    @Test
    fun aServerWithoutQuickConnectFailsItAsDisabledWithoutAskingAnything() =
        runTest {
            val server = FakeMediaServer().apply { capabilities = ServerCapabilities(quickConnect = false) }
            val address = ServerAddress(Scheme.Https, "media.example.com", 443)

            val states = server.quickConnect(address).toList()

            val failed = assertIs<QuickConnectState.Failed>(states.single())
            assertIs<MediaServerError.QuickConnectDisabled>(failed.error)
            assertEquals(emptyList(), server.quickConnectCalls)
        }
}
