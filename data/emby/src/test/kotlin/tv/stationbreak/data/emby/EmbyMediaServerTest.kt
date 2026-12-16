// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class EmbyMediaServerTest {
    private val emby = testAdapter()
    private val address = ServerAddress(Scheme.Https, "media.example.com", 443)

    @Test
    fun quickConnectFailsAtOnce() {
        assertEquals(
            listOf(QuickConnectState.Failed(MediaServerError.NotAMediaServer())),
            runBlocking { emby.quickConnect(address).toList() },
        )
    }

    @Test
    fun capabilitiesHaveNoQuickConnect() {
        assertFalse(emby.capabilities.quickConnect)
    }
}
