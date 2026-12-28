// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/** The fake gives each item one owner and keeps `item_also_listed` rows, as `data:library` does (spec 26, #654). */
class InMemoryOwnershipTest {
    private val account = LibraryAccount(ServerId("server-a"), UserId("user-a"))
    private val a = ItemId("a0a0a0a0a0a0a0a0a0a0a0a0a0a0a0a1")
    private val b = ItemId("b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b1")
    private val c = ItemId("c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c1")
    private val film = MediaItem(ItemId("f0f0f0f0f0f0f0f0f0f0f0f0f0f0f0f1"), "Film", ItemKind.Movie, 90.minutes, a)
    private val repo = InMemoryLibraryRepository()

    private fun setUp() = runBlocking { repo.useAccount(account) }

    private fun live(library: ItemId) = repo.liveItems(account, setOf(library)).map { it.id }

    private fun keep(libraries: Set<ItemId>) {
        val none = emptyMap<ItemId, Long>()
        runBlocking { repo.applySelection(account, libraries, none, none, 0L) }
    }

    @Test
    fun secondLibraryListingAnItemGetsARowNotACopy() {
        setUp()
        repo.seed(account, a, film)
        repo.seed(account, b, film)
        assertEquals(a, repo.ownerOf(account, film.id))
        assertEquals(listOf(film.id to b), repo.alsoListed(account))
        assertEquals(listOf(film.id), live(a))
        assertEquals(emptyList(), live(b))
    }

    @Test
    fun aTombstoneGoesToWhoeverWritesTheItemAgain() {
        setUp()
        repo.seed(account, a, film, tombstoned = true)
        repo.seed(account, b, film)
        assertEquals(b, repo.ownerOf(account, film.id))
        assertEquals(emptyList(), repo.alsoListed(account))
    }

    @Test
    fun leavingOwnerHandsTheItemToTheLibraryThatListsIt() {
        setUp()
        keep(setOf(a, b))
        repo.seed(account, a, film)
        repo.seed(account, b, film)
        keep(setOf(b))
        assertEquals(b, repo.ownerOf(account, film.id))
        assertEquals(emptyList(), repo.alsoListed(account))
        assertEquals(listOf(film.id), live(b))
    }

    @Test
    fun leavingListerLosesItsRowAndTheOwnerKeepsTheItem() {
        setUp()
        keep(setOf(a, b))
        repo.seed(account, a, film)
        repo.seed(account, b, film)
        keep(setOf(a))
        assertEquals(a, repo.ownerOf(account, film.id))
        assertEquals(emptyList(), repo.alsoListed(account))
    }

    @Test
    fun leavingOwnerWithNoListerTakesTheItemWithIt() {
        setUp()
        keep(setOf(a, c))
        repo.seed(account, a, film)
        keep(setOf(c))
        assertEquals(null, repo.ownerOf(account, film.id))
    }

    @Test
    fun smallestIdWinsAmongListersOfTheSameClass() {
        setUp()
        keep(setOf(a, b, c))
        repo.seed(account, a, film)
        repo.seed(account, c, film)
        repo.seed(account, b, film)
        keep(setOf(b, c))
        assertEquals(b, repo.ownerOf(account, film.id))
        assertEquals(listOf(film.id to c), repo.alsoListed(account))
    }

    private fun adding(
        libraries: Set<ItemId>,
        library: ItemId,
    ) = runBlocking { repo.applySelection(account, libraries, mapOf(library to 5L), emptyMap(), 0L) }

    @Test
    fun chosenWriterTakesAnItemFromAnOwnerBeingAdded() {
        setUp()
        keep(setOf(b))
        adding(setOf(a, b), a)
        repo.seed(account, a, film)
        repo.seed(account, b, film)
        assertEquals(b, repo.ownerOf(account, film.id))
        assertEquals(listOf(film.id to a), repo.alsoListed(account))
    }

    @Test
    fun aWriterBeingAddedDoesNotTakeFromAChosenOwner() {
        setUp()
        keep(setOf(b))
        repo.seed(account, b, film)
        adding(setOf(a, b), a)
        repo.seed(account, a, film)
        assertEquals(b, repo.ownerOf(account, film.id))
        assertEquals(listOf(film.id to a), repo.alsoListed(account))
    }

    @Test
    fun leavingOwnerPrefersAChosenListerToOneBeingAddedWhoseIdIsSmaller() {
        setUp()
        keep(setOf(a, c))
        repo.seed(account, a, film)
        repo.seed(account, c, film)
        adding(setOf(a, b, c), b)
        repo.seed(account, b, film)
        adding(setOf(b, c), b)
        assertEquals(c, repo.ownerOf(account, film.id))
    }
}
