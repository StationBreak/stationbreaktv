// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.lineup.InMemoryHouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The chip's policy (#991): Pro, the store, the hard limit, the PIN and its grace window, and undo. */
class TitleChipTest {
    private val account = LibraryAccount(ServerId("s"), UserId("u"))
    private val movie = CanonicalId.parse("1".repeat(32))
    private val episode = CanonicalId.parse("2".repeat(32))
    private val series = CanonicalId.parse("3".repeat(32))
    private val store = InMemoryHouseholdOverrideStore()
    private val lock = FakeKidsLock()
    private val pro = FakeProEntitlement(initial = true)
    private val offered = MutableStateFlow(true)
    private var now = 10_000L
    private val grace = PinGrace(MonotonicClock { now })
    private val accounts = MutableStateFlow<LibraryAccount?>(account)
    private val chip = TitleChip(store, accounts, ChipPin(lock, grace), pro, offered)

    private val unrated = ChipSubject(movie, factsKnown = true)
    private val rated = ChipSubject(movie, rating = "R", factsKnown = true)
    private val anEpisode = ChipSubject(episode, series, rating = "TV-PG", factsKnown = true)

    private fun stored() = runBlocking { store.load(account).overrides }

    private fun act(
        subject: ChipSubject,
        action: ChipAction,
        scope: ChipScope = ChipScope.Item,
        pin: String? = null,
    ) = runBlocking { chip.apply(subject, scope, action, pin) }

    private fun menu(
        subject: ChipSubject,
        scope: ChipScope = ChipScope.Item,
    ) = runBlocking { checkNotNull(chip.offer(subject)).menus.getValue(scope) }

    private fun withPin(pin: String = "1234") {
        lock.pin = pin
        lock.current.value = lock.current.value.copy(pinSet = true)
    }

    // The free tier.

    @Test
    fun aFreeViewerHidesAndUnhides() {
        pro.set(false)
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.Hide))
        assertEquals(TitleOverride.Hide, stored()[movie])
        assertEquals(ChipState.Hidden, menu(unrated).state)
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.Unhide))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun aFreeViewerCannotMoveOrMarkEvenIfTheStoreIsOffered() {
        pro.set(false)
        assertEquals(ChipAnswer.ProRequired, act(unrated, ChipAction.MoveTo(NumberBand.Kids)))
        assertEquals(ChipAnswer.ProRequired, act(unrated, ChipAction.MarkExplicit))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun aFreeViewerSeesTheUpsellOnlyWhileTheStoreIsOffered() {
        pro.set(false)
        assertTrue(ChipRow.MoveToBandPro in menu(unrated).rows)
        offered.value = false
        assertEquals(listOf(ChipRow.Hide), menu(unrated).rows)
    }

    @Test
    fun aFreeViewerCanStillPutAProMoveBack() {
        act(unrated, ChipAction.MoveTo(NumberBand.Kids))
        pro.set(false)
        offered.value = false
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.Restore))
        assertTrue(stored().isEmpty())
    }

    // Pro.

    @Test
    fun aProViewerMovesToAnyBandForAnUnratedTitle() {
        for (band in NumberBand.entries) {
            assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.MoveTo(band)))
            assertEquals(TitleOverride.Place(HouseholdPlacement.valueOf(band.name)), stored()[movie])
        }
    }

    @Test
    fun aProViewerMarksExplicit() {
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.MarkExplicit))
        assertEquals(TitleOverride.Place(HouseholdPlacement.Explicit), stored()[movie])
        assertEquals(ChipState.Explicit, menu(unrated).state)
    }

    // The hard limit.

    @Test
    fun aRatedTitleIsOfferedAdultsAlone() {
        assertEquals(listOf(NumberBand.Adults), menu(rated).bands)
    }

    @Test
    fun aRatedTitleIsRefusedAYoungBandIfAskedAnyway() {
        for (band in listOf(NumberBand.Tots, NumberBand.Kids, NumberBand.Teens)) {
            assertEquals(ChipAnswer.Done(OverrideResult.Refused), act(rated, ChipAction.MoveTo(band)))
        }
        assertTrue(stored().isEmpty())
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(rated, ChipAction.MoveTo(NumberBand.Adults)))
    }

    @Test
    fun anUnratedEpisodeOfATvMaSeriesIsUnderTheLimitToo() {
        val unratedEpisode = ChipSubject(episode, series, rating = null, factsKnown = true, seriesRating = "TV-MA")
        assertEquals(listOf(NumberBand.Adults), menu(unratedEpisode).bands)
        assertEquals(listOf(NumberBand.Adults), menu(unratedEpisode, ChipScope.Series).bands)
        assertEquals(
            ChipAnswer.Done(OverrideResult.Refused),
            act(unratedEpisode, ChipAction.MoveTo(NumberBand.Kids), ChipScope.Series),
        )
    }

    @Test
    fun anAdultGenreIsUnderTheLimitToo() {
        val adult = ChipSubject(movie, genres = listOf("Erotica"), factsKnown = true)
        assertEquals(listOf(NumberBand.Adults), menu(adult).bands)
    }

    @Test
    fun titleFactsNotYetKnownOfferAdultsAlone() {
        assertEquals(listOf(NumberBand.Adults), menu(ChipSubject(movie)).bands)
    }

    @Test
    fun aTitleMarkedExplicitIsOfferedAdultsAloneAndRefusedTheRest() {
        act(unrated, ChipAction.MarkExplicit)
        assertEquals(listOf(NumberBand.Adults), menu(unrated).bands)
        assertEquals(ChipAnswer.Done(OverrideResult.Refused), act(unrated, ChipAction.MoveTo(NumberBand.Kids)))
        assertEquals(TitleOverride.Place(HouseholdPlacement.Explicit), stored()[movie])
    }

    @Test
    fun anEpisodeOfASeriesMarkedExplicitIsOfferedAdultsAlone() {
        act(anEpisode, ChipAction.MarkExplicit, ChipScope.Series)
        assertEquals(listOf(NumberBand.Adults), menu(anEpisode, ChipScope.Item).bands)
        assertEquals(
            ChipAnswer.Done(OverrideResult.Refused),
            act(anEpisode, ChipAction.MoveTo(NumberBand.Teens), ChipScope.Item),
        )
    }

    // Episode and series.

    @Test
    fun anEpisodeCanBeActedOnAsItselfOrAsItsSeries() {
        val offer = checkNotNull(runBlocking { chip.offer(anEpisode) })
        assertEquals(listOf(ChipScope.Item, ChipScope.Series), offer.scopes)
        assertEquals(ChipScope.Item, offer.start)
        act(anEpisode, ChipAction.Hide, ChipScope.Item)
        assertEquals(setOf(episode), stored().keys)
        act(anEpisode, ChipAction.Hide, ChipScope.Series)
        assertEquals(setOf(episode, series), stored().keys)
    }

    @Test
    fun aMovieHasNoSeriesScope() {
        assertEquals(listOf(ChipScope.Item), runBlocking { chip.offer(unrated) }?.scopes)
        assertEquals(ChipAnswer.Done(OverrideResult.Refused), act(unrated, ChipAction.Hide, ChipScope.Series))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun anEpisodeOfAHiddenSeriesSaysSoAndStartsOnTheSeries() {
        act(anEpisode, ChipAction.Hide, ChipScope.Series)
        val offer = checkNotNull(runBlocking { chip.offer(anEpisode) })
        assertEquals(ChipState.HiddenWithSeries, offer.menus.getValue(ChipScope.Item).state)
        assertTrue(
            offer.menus
                .getValue(ChipScope.Item)
                .rows
                .isEmpty(),
        )
        assertEquals(ChipScope.Series, offer.start)
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(anEpisode, ChipAction.Unhide, ChipScope.Series))
        assertTrue(stored().isEmpty())
    }

    // Undo.

    @Test
    fun putBackTakesAMoveOffAndLeavesAHideAlone() {
        act(unrated, ChipAction.MoveTo(NumberBand.Teens))
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.Restore))
        assertTrue(stored().isEmpty())
        act(unrated, ChipAction.Hide)
        assertEquals(ChipAnswer.Done(OverrideResult.Refused), act(unrated, ChipAction.Restore))
        assertEquals(TitleOverride.Hide, stored()[movie])
    }

    @Test
    fun anUnhiddenTitleThatWasMarkedExplicitIsMarkedAgain() {
        act(unrated, ChipAction.MarkExplicit)
        act(unrated, ChipAction.Hide)
        assertEquals(TitleOverride.HideMarkedExplicit, stored()[movie])
        act(unrated, ChipAction.Unhide)
        assertEquals(TitleOverride.Place(HouseholdPlacement.Explicit), stored()[movie])
    }

    @Test
    fun aWriteThatFailsIsSaidSoAndChangesNothing() {
        store.failWrites = true
        assertEquals(ChipAnswer.Done(OverrideResult.Unavailable), act(unrated, ChipAction.Hide))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun withNoAccountThereIsNoChipAndNoChange() {
        accounts.value = null
        assertNull(runBlocking { chip.offer(unrated) })
        assertEquals(ChipAnswer.Unavailable, act(unrated, ChipAction.Hide))
    }

    // The PIN.

    @Test
    fun withNoPinSetEveryActionIsASelectionWithNoPrompt() {
        val actions =
            listOf(
                ChipAction.Hide,
                ChipAction.Unhide,
                ChipAction.MoveTo(NumberBand.Kids),
                ChipAction.MarkExplicit,
                ChipAction.Restore,
            )
        for (action in actions) assertFalse(act(unrated, action) == ChipAnswer.NeedsPin, action.toString())
        assertFalse(grace.isOpen)
    }

    @Test
    fun withAPinSetEveryActionAsksForItFirst() {
        withPin()
        val first = listOf(ChipAction.Hide, ChipAction.MoveTo(NumberBand.Kids), ChipAction.MarkExplicit)
        for (action in first) assertEquals(ChipAnswer.NeedsPin, act(unrated, action), action.toString())
        assertTrue(stored().isEmpty())
        // Unhide asks too, and the refusal changes nothing.
        act(unrated, ChipAction.Hide, pin = "1234")
        grace.end()
        assertEquals(ChipAnswer.NeedsPin, act(unrated, ChipAction.Unhide))
        assertEquals(TitleOverride.Hide, stored()[movie])
    }

    @Test
    fun putBackAsksForThePinToo() {
        act(unrated, ChipAction.MoveTo(NumberBand.Kids))
        withPin()
        assertEquals(ChipAnswer.NeedsPin, act(unrated, ChipAction.Restore))
        assertEquals(1, stored().size)
    }

    @Test
    fun aWrongPinChangesNothingAndSaysHowManyTriesAreLeft() {
        withPin()
        assertEquals(ChipAnswer.Wrong(1), act(unrated, ChipAction.Hide, pin = "0000"))
        assertTrue(stored().isEmpty())
        assertFalse(grace.isOpen)
    }

    @Test
    fun aCorrectPinDoesTheActionAndOpensTheWindow() {
        withPin()
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.Hide, pin = "1234"))
        assertTrue(grace.isOpen)
    }

    @Test
    fun insideTheWindowFurtherActionsDoNotAsk() {
        withPin()
        act(unrated, ChipAction.Hide, pin = "1234")
        now += 4.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.Unhide))
        // That action started the window over: another four minutes on, it still runs.
        now += 4.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), act(unrated, ChipAction.Hide))
    }

    @Test
    fun aWriteThatFailsDoesNotStartTheWindowOver() {
        withPin()
        act(unrated, ChipAction.Hide, pin = "1234")
        now += 4.minutes.inWholeMilliseconds
        store.failWrites = true
        assertEquals(ChipAnswer.Done(OverrideResult.Unavailable), act(unrated, ChipAction.Unhide))
        store.failWrites = false
        // Only the first PIN started the window: the failed write four minutes in did not renew it.
        now += 2.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.NeedsPin, act(unrated, ChipAction.Unhide))
    }

    @Test
    fun anActionRefusedDoesNotStartTheWindowOver() {
        withPin()
        act(unrated, ChipAction.Hide, pin = "1234")
        now += 4.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.Done(OverrideResult.Refused), act(unrated, ChipAction.Restore))
        now += 2.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.NeedsPin, act(unrated, ChipAction.Unhide))
    }

    @Test
    fun afterTheWindowTheNextActionAsksAgain() {
        withPin()
        act(unrated, ChipAction.Hide, pin = "1234")
        now += PinGrace.WINDOW.inWholeMilliseconds
        assertEquals(ChipAnswer.NeedsPin, act(unrated, ChipAction.Unhide))
    }

    @Test
    fun endingTheWindowMakesTheNextActionAskAgain() {
        withPin()
        act(unrated, ChipAction.Hide, pin = "1234")
        grace.end()
        assertEquals(ChipAnswer.NeedsPin, act(unrated, ChipAction.Unhide))
        assertEquals(TitleOverride.Hide, stored()[movie])
    }

    @Test
    fun anActionRefusedForNotBeingOfferedDoesNotAskForThePin() {
        withPin()
        assertEquals(ChipAnswer.Done(OverrideResult.Refused), act(rated, ChipAction.MoveTo(NumberBand.Kids)))
        assertFalse(grace.isOpen)
    }

    @Test
    fun theChipNeverTurnsFamilyModeOff() {
        lock.lock()
        withPin()
        act(unrated, ChipAction.Hide, pin = "1234")
        assertTrue(lock.current.value.enabled)
    }

    @Test
    fun theWindowIsNotAWayToSkipTheProGate() {
        pro.set(false)
        withPin()
        grace.open()
        assertEquals(ChipAnswer.ProRequired, act(unrated, ChipAction.MarkExplicit))
    }

    // The marks.

    @Test
    fun theMarksFollowTheHouseholdsList() {
        runBlocking {
            assertTrue(chip.marks().first().isEmpty())
            act(unrated, ChipAction.MoveTo(NumberBand.Kids))
            act(anEpisode, ChipAction.Hide, ChipScope.Series)
            val marks = chip.marks().first()
            assertEquals(ChipMark(ChipState.Moved, NumberBand.Kids), marks[movie])
            assertEquals(ChipMark(ChipState.Hidden, null), marks[series])
        }
    }
}
