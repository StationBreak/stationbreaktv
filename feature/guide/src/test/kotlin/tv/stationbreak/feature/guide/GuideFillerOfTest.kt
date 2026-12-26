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
import tv.stationbreak.core.domain.lineup.builder.CatalogPicker
import tv.stationbreak.core.domain.lineup.builder.Listed
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId

/** The guide's filler on the lineup's choices (#1821): Off while signed out, and nothing stored without an account. */
class GuideFillerOfTest {
    private val account = LibraryAccount(ServerId("srv1"), UserId("u1"))
    private val library = InMemoryLibraryRepository()
    private val choices = MutableStateFlow(FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(2), 0L))
    private val stored = mutableListOf<Pair<LibraryAccount, FillerChoice>>()
    private val storedLibraries = mutableListOf<Pair<LibraryAccount, CanonicalId?>>()
    private val movies = CanonicalId.parse("a".repeat(32))
    private var listed: Listed<List<PickerEntry>> = Listed.Ok(listOf(PickerEntry(movies.value, "Movies")))

    private val picker =
        object : CatalogPicker {
            override suspend fun libraries(account: LibraryAccount) = listed

            override suspend fun collections(account: LibraryAccount) = Listed.Unavailable

            override suspend fun tags(account: LibraryAccount) = Listed.Unavailable

            override suspend fun genres(account: LibraryAccount) = Listed.Unavailable

            override suspend fun search(
                account: LibraryAccount,
                text: String,
            ) = Listed.Unavailable
        }

    private val setting =
        object : FillerSetting {
            override fun fillerChoices(account: LibraryAccount): Flow<FillerChoices> = choices.map { it }

            override suspend fun setFillerDefault(
                account: LibraryAccount,
                choice: FillerChoice,
            ): Boolean = stored.add(account to choice)

            override suspend fun setFillerLibrary(
                account: LibraryAccount,
                library: CanonicalId?,
            ): Boolean = storedLibraries.add(account to library)

            override suspend fun setChannelFiller(
                account: LibraryAccount,
                channel: ChannelId,
                choice: FillerChoice?,
            ): Boolean = false
        }

    @Test
    fun signedOutShowsOff_andStoresNothing() =
        runTest {
            val guide = GuideFiller.of(setting, library, picker)
            assertEquals(FillerChoice.Off, guide.stored.first())
            assertEquals(false, guide.set(FillerChoice.AfterEvery(1)))
            assertEquals(emptyList<Pair<LibraryAccount, FillerChoice>>(), stored)
        }

    @Test
    fun signedInShowsTheAccountsDefault_andStoresForIt() =
        runTest {
            library.useAccount(account)
            val guide = GuideFiller.of(setting, library, picker)
            assertEquals(FillerChoice.AfterEvery(2), guide.stored.first())
            assertEquals(true, guide.set(FillerChoice.AfterEvery(1)))
            assertEquals(listOf(account to FillerChoice.AfterEvery(1)), stored)
        }

    @Test
    fun theLibraryIsTheAccountsAndIsStoredForIt() =
        runTest {
            library.useAccount(account)
            choices.value = choices.value.withLibrary(movies, 0L)
            val guide = GuideFiller.of(setting, library, picker)

            assertEquals(movies, guide.library.first())
            assertEquals(true, guide.setLibrary(null))
            assertEquals(listOf<Pair<LibraryAccount, CanonicalId?>>(account to null), storedLibraries)
        }

    @Test
    fun theLibrariesToPickFromAreTheServersOrNoneWhenItCantBeReached() =
        runTest {
            val guide = GuideFiller.of(setting, library, picker)
            // Signed out: nothing to list.
            assertEquals(emptyList<PickerEntry>(), guide.libraries())

            library.useAccount(account)
            assertEquals(listOf(PickerEntry(movies.value, "Movies")), guide.libraries())
            listed = Listed.Unavailable
            assertEquals(emptyList<PickerEntry>(), guide.libraries())
        }
}
