// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.TitleKind
import tv.stationbreak.core.domain.lineup.builder.ChannelPreview
import tv.stationbreak.core.domain.lineup.builder.DraftSource

/** What is already picked shows on the Pick tab without a search, and the suggested name follows what airs (#560). */
class BuilderPickedTest {
    private val show = DraftSource.Show("s1", "A Show")
    private val film = DraftSource.Pick("f1", "A Film")

    @Test
    fun thePickedRowsAreTheShowsAndFilmsTicked() {
        val rows = pickedRows(listOf(DraftSource.Genre("Comedy", "Comedy"), show, film))

        assertEquals(listOf("s1", "f1"), rows.map { it.key })
        assertEquals(listOf(true, true), rows.map { it.ticked })
        assertEquals(listOf(TitleKind.Show, TitleKind.Film), rows.map { it.title?.kind })
    }

    @Test
    fun aPickedRowCanBeUntickedWithoutASearch() {
        val model = BuilderModel(tab = SourceKindTab.Pick, draft = draftOf("Mine", listOf(show, film)))

        assertEquals(listOf("s1", "f1"), model.entryKeys())
        assertEquals(film, model.sourceFor("f1"))
    }

    @Test
    fun theSuggestedNameComesFromTheSourceThatAirs() {
        val draft = draftOf("", listOf(show, film))

        assertEquals("A Film", draft.suggested(film).name)
        assertEquals("A Show", draft.suggested(null).name)
        assertEquals("A Show", draft.suggested(DraftSource.Pick("gone", "Gone")).name)
    }

    @Test
    fun aPreviewThatIsNotReadyForgetsTheAiringSource() {
        val model = BuilderModel(namedBy = film)

        assertNull(model.previewed(ChannelPreview.NothingFits(skipped = emptyList())).namedBy)
        assertNull(model.previewed(ChannelPreview.Unavailable).namedBy)
    }
}
