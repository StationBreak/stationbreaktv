// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.lineup.FillerSetting
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId

/** The guide's filler on the lineup's choices (#1821): Off while signed out, and nothing stored without an account. */
class GuideFillerOfTest {
    private val account = LibraryAccount(ServerId("srv1"), UserId("u1"))
    private val library = InMemoryLibraryRepository()
    private val choices = MutableStateFlow(FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(2), 0L))
    private val stored = mutableListOf<Pair<LibraryAccount, FillerChoice>>()

    private val setting =
        object : FillerSetting {
            override fun fillerChoices(account: LibraryAccount): Flow<FillerChoices> = choices.map { it }

            override suspend fun setFillerDefault(
                account: LibraryAccount,
                choice: FillerChoice,
            ): Boolean = stored.add(account to choice)

            override suspend fun setChannelFiller(
                account: LibraryAccount,
                channel: ChannelId,
                choice: FillerChoice?,
            ): Boolean = false
        }

    @Test
    fun signedOutShowsOff_andStoresNothing() =
        runTest {
            val guide = GuideFiller.of(setting, library)
            assertEquals(FillerChoice.Off, guide.stored.first())
            assertEquals(false, guide.set(FillerChoice.AfterEvery(1)))
            assertEquals(emptyList<Pair<LibraryAccount, FillerChoice>>(), stored)
        }

    @Test
    fun signedInShowsTheAccountsDefault_andStoresForIt() =
        runTest {
            library.useAccount(account)
            val guide = GuideFiller.of(setting, library)
            assertEquals(FillerChoice.AfterEvery(2), guide.stored.first())
            assertEquals(true, guide.set(FillerChoice.AfterEvery(1)))
            assertEquals(listOf(account to FillerChoice.AfterEvery(1)), stored)
        }
}
