// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import tv.stationbreak.core.model.ServerKind
import kotlin.test.Test
import kotlin.test.assertEquals

class ServerKindSelectionTest {
    @Test
    fun itStartsAsJellyfinAndChangesFollowTheKind() {
        val selection = ServerKindSelection()
        assertEquals(ServerKind.Jellyfin, selection.changes.value)

        selection.kind = ServerKind.Emby

        assertEquals(ServerKind.Emby, selection.kind)
        assertEquals(ServerKind.Emby, selection.changes.value)
    }
}
