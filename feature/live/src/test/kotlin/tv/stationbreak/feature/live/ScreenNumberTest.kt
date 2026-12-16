// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import org.junit.Assert.assertEquals
import org.junit.Test

/** The screen tells when the number on it changes, once per distinct number (#399). */
class ScreenNumberTest {
    private val shown = mutableListOf<Int>()

    private fun screen() = Screen(LiveState.Watching(null), onNumber = { shown += it })

    private fun tag(number: Int) = LiveState.Choosing(ChannelTag(number, "Test Channel $number"), overPicture = false)

    @Test
    fun eachNewNumberIsToldOnceAndARepeatIsNot() {
        val s = screen()
        s.choose(tag(2))
        s.choose(tag(2))
        s.choose(tag(5))
        assertEquals(listOf(2, 5), shown)
    }

    @Test
    fun theSameNumberAfterTheScreenWentBackIsToldAgain() {
        val s = screen()
        s.choose(tag(2))
        s.drop()
        s.choose(tag(2))
        assertEquals(listOf(2, 2), shown)
    }

    @Test
    fun aCommitsNumberIsToldToo() {
        val s = screen()
        s.commit(tag(9))
        assertEquals(listOf(9), shown)
    }

    @Test
    fun theLineIsTheNumberAndNothingElse() {
        assertEquals("number shown n=7", TuneReport.NumberShown(7).line())
    }
}
