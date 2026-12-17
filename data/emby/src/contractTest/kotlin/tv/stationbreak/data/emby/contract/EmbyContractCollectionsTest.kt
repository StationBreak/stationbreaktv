// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby.contract

import org.junit.jupiter.api.Test
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.CollectionPage
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Box sets and seasons list without error, on the contract suite's rules. */
class EmbyContractCollectionsTest : EmbyContractBase() {
    @Test
    fun boxSetsAndSeasonsListWithoutError() {
        withSession { server, session ->
            val sets = call { server.collections(session, 0, PAGE, null) }
            assertIs<ServerResult.Success<CollectionPage>>(sets, "step 'collections'")
            assertTrue(sets.value.totalCount != null, "first page total")
            assertIs<ServerResult.Success<*>>(call { server.collectionIds(session, 0, PAGE) }, "step 'collectionIds'")
            val seasons = call { server.seasonIds(session, 0, PAGE) }
            assertIs<ServerResult.Success<*>>(seasons, "step 'seasonIds'")
        }
    }

    private companion object {
        const val PAGE = 25
    }
}
