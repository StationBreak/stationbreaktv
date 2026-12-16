// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby.contract

import org.junit.jupiter.api.Test
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ItemKind
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Item details, user data and the logo of a movie, read without a write, on the contract suite's rules. */
class EmbyContractDetailsTest : EmbyContractBase() {
    @Test
    fun detailsUserDataAndLogoOfAnItemAreReadWithoutAWrite() {
        withSession { server, session ->
            val libraries = (call { server.libraries(session) } as ServerResult.Success).value
            val items =
                libraries.flatMap { library ->
                    (call { server.libraryItems(session, library, 0, PAGE, null) } as? ServerResult.Success)
                        ?.value
                        ?.items
                        .orEmpty()
                }
            val movie = items.firstOrNull { it.kind == ItemKind.Movie } ?: error("the demo has a movie")
            val details = (call { server.itemDetails(session, movie.id) } as? ServerResult.Success)?.value
            assertNotNull(details, "step 'itemDetails'")
            assertTrue(details.year != null && details.runtime != null, "step 'itemDetails fields'")
            assertIs<ServerResult.Success<*>>(call { server.userData(session, movie.id) }, "step 'userData'")
            // markPlayed is not run here: it writes the demo account's watched state and the port cannot undo it.
            details.logo?.let { logo ->
                val bytes = (call { server.logo(session, logo, LOGO_HEIGHT) } as? ServerResult.Success)?.value
                assertTrue(bytes != null && bytes.isNotEmpty(), "step 'logo'")
            }
            assertLogIsOutcomesOnly()
        }
    }

    private companion object {
        const val PAGE = 25
        const val LOGO_HEIGHT = 200
    }
}
