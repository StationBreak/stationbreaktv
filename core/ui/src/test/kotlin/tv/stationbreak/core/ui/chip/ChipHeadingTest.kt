// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.ui.RemoteKey

/** The sheet's heading (#1626): the series' name while it can apply to the series, the title's own otherwise. */
class ChipHeadingTest {
    private val menu = ChipMenu(ChipState.Normal, null, listOf(ChipRow.Hide), emptyList())
    private val movieOffer = ChipOffer(listOf(ChipScope.Item), mapOf(ChipScope.Item to menu), ChipScope.Item)
    private val episodeOffer =
        ChipOffer(
            listOf(ChipScope.Item, ChipScope.Series),
            mapOf(ChipScope.Item to menu, ChipScope.Series to menu),
            ChipScope.Item,
        )

    private val movie = ChipSubject("m", null, "The Movie", null)
    private val episode = ChipSubject("e", "s", "Pilot", "The Series")

    @Test
    fun aMovieKeepsItsOwnTitle() {
        assertEquals("The Movie", ChipSheet().opened(movieOffer).headingName(movie))
    }

    @Test
    fun anEpisodeWithNoSeriesKeepsItsOwnTitle() {
        val single = ChipSubject("e", null, "Special", null)
        assertEquals("Special", ChipSheet().opened(movieOffer).headingName(single))
    }

    @Test
    fun anEpisodeNamesItsSeriesWhileTheViewerChoosesWhichToChange() {
        val sheet = ChipSheet().opened(episodeOffer)
        assertEquals(ChipStep.Scopes(), sheet.step)
        assertEquals("The Series", sheet.headingName(episode))
    }

    @Test
    fun chosenSeriesStaysNamedAndChosenEpisodeIsNamedByItsTitle() {
        val series =
            ChipSheet()
                .opened(episodeOffer)
                .press(RemoteKey.Down)
                .sheet
                .press(RemoteKey.Select)
                .sheet
        assertEquals(ChipScope.Series, series.scope)
        assertEquals("The Series", series.headingName(episode))
        val item = ChipSheet().opened(episodeOffer).press(RemoteKey.Select).sheet
        assertEquals(ChipScope.Item, item.scope)
        assertEquals("Pilot", item.headingName(episode))
    }

    @Test
    fun anEpisodeWhoseSeriesHasNoNameFallsBackToItsTitle() {
        val sheet = ChipSheet().opened(episodeOffer)
        assertEquals("Pilot", sheet.headingName(ChipSubject("e", "s", "Pilot", " ")))
    }

    @Test
    fun aBlankNameIsNoName() {
        assertNull(ChipSheet().opened(movieOffer).headingName(ChipSubject("m", null, " ", null)))
    }

    @Test
    fun beforeTheOfferComesTheTitleIsNamed() {
        assertEquals("Pilot", ChipSheet().headingName(episode))
    }
}
