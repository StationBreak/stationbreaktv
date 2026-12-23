// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

/** The guide Menu row that opens the title chip (#1626) says what it does, not "Change" (shipped strings). */
class GuideMenuTitleLabelTest {
    private val label: String =
        checkNotNull(
            Regex("""<string name="guide_menu_title">([^<]*)</string>""")
                .find(File("src/main/res/values/strings.xml").readText())
                ?.groupValues
                ?.get(1),
        )

    @Test
    fun theRowNamesTheActionAndTheTitle() {
        assertEquals("Hide or move %1\$s", label)
    }

    @Test
    fun theRowDoesNotUseTheWordChange() {
        assertFalse(label.contains("Change"))
    }
}
