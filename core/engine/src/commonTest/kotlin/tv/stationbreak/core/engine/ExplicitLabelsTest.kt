// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The Explicit check after a prefix and with a trailing parenthesis (`kid-hold-15`, #1143). */
class ExplicitLabelsTest {
    private val prefixes =
        listOf(
            "Japan",
            "japan",
            "USA",
            "England",
            "Cinema Board",
            "Some Board.",
            "XY",
            "Hong-Kong",
            "Japón",
            "USA (MPAA)",
        )
    private val separators = listOf(" ", ":", "-", "/", " : ", "  ")

    @Test
    fun everyExplicitLabelIsExplicitAfterAnyPrefixAndSeparator() {
        for (label in RatingMap.EXPLICIT) {
            for (prefix in prefixes) {
                for (separator in separators) {
                    assertTrue(RatingMap.isExplicit(prefix + separator + label), "[$prefix$separator$label]")
                }
            }
        }
    }

    @Test
    fun aTrailingParenthesisIsDroppedFirst() {
        val ratings = listOf("R18 (sex)", "r18 (SEX)", "NC-17 (sexual content)", "Japan R18+ (sex)", "USA:NC-17 (a)(b)")
        for (rating in ratings) assertTrue(RatingMap.isExplicit(rating), rating)
    }

    @Test
    fun aCountryNameAndASpaceReadsItsLevelSevenLabels() {
        for (rating in listOf("Singapore R21", "Australia R", "AU R", "Singapore  R21 (sex)")) {
            assertTrue(RatingMap.isExplicit(rating), rating)
        }
    }

    @Test
    fun aLabelThatIsNotAdultOnlyIsNotExplicit() {
        val controls =
            listOf(
                "Japan PG12",
                "Australia PG",
                "USA:PG-13",
                "USA PG-13",
                "England:15",
                "England 15",
                "R (violence)",
                "PG (sex)",
                "TV-MA (sex)",
                "Japan R15+",
                "Singapore M18",
                "(sex)",
                " ()",
                "Japan",
                "R",
                "NC",
                "17",
            )
        for (rating in controls) assertFalse(RatingMap.isExplicit(rating), rating)
    }

    @Test
    fun aRatingOverTheLengthCapIsNotReadHere() {
        assertFalse(RatingMap.isExplicit("Some Board ".repeat(10) + "R18"))
    }

    @Test
    fun theWiderReadingChangesNoLevel() {
        assertEquals(null, RatingMap.levelOf("Japan R18+"))
        assertEquals(null, RatingMap.levelOf("R18 (sex)"))
        assertEquals(null, RatingMap.levelOf("USA:NC-17"))
    }
}
