// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Plex's own server and account IDs reach the lineup in the form `LineupService.ownerOf` accepts (#1602). */
class PlexIdsTest {
    // A Plex machineIdentifier is 40 hexadecimal characters; the demo server's value is invented here.
    private val machine = "0123456789abcdef0123456789abcdef01234567"

    @Test
    fun aServerIdIsCanonicalAndTheSameEveryTime() {
        val id = PlexIds.server(machine)
        assertNotNull(CanonicalId.parseCanonicalOrNull(id.value))
        assertEquals(id, PlexIds.server(machine))
        assertNotEquals(id, PlexIds.server(machine.replace('7', '8')))
    }

    @Test
    fun anIdThatIsAlreadyCanonicalIsKept() {
        val canonical = "0123456789abcdef0123456789abcdef"
        assertEquals(canonical, PlexIds.server(canonical).value)
    }

    @Test
    fun anAccountNumberIsCanonicalAndReadsBack() {
        val user = PlexIds.user("4242")
        assertNotNull(CanonicalId.parseCanonicalOrNull(user.value))
        assertEquals("0000000000000000000000000000" + "1092", user.value)
    }

    @Test
    fun onlyTheCanonicalFormCountsAsStoredInTheNewForm() {
        assertTrue(PlexIds.isCanonical(PlexIds.server(machine), PlexIds.user("4242")))
        assertFalse(PlexIds.isCanonical(ServerId(machine), PlexIds.user("4242")))
        assertFalse(PlexIds.isCanonical(PlexIds.server(machine), UserId("4242")))
    }
}
