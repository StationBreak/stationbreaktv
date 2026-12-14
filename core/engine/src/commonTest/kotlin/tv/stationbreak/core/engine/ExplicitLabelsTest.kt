// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The Explicit check after a prefix and with a trailing parenthesis (`kid-hold-15`, #1143), and after a country code or
 * local name, in a list on `,` or `;`, and with a descriptor (`kid-hold-16`, #1391).
 */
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
    fun aLevelSevenLabelIsExplicitAfterAnyPrefix() {
        for (rating in listOf("SGP R21", "Singapur R21", "Cinema Board:X18", "Some Board R 18+", "USA:AU-R")) {
            assertTrue(RatingMap.isExplicit(rating), rating)
        }
    }

    @Test
    fun aCountryCodeOrLocalNameReadsItsLevelSevenLabels() {
        for (name in ExplicitLabels.COUNTRY_NAMES.keys) {
            val label = if (ExplicitLabels.COUNTRY_NAMES.getValue(name) == "AU") "R" else "19"
            for (separator in listOf(" ", ":", "-")) {
                assertTrue(RatingMap.isExplicit(name.lowercase() + separator + label), "[$name$separator$label]")
            }
        }
        for (rating in listOf("AUS M", "AUS MA15+", "THA 18", "USA R", "USA:R", "Thailande 15")) {
            assertFalse(RatingMap.isExplicit(rating), rating)
        }
    }

    // Every country whose table holds a level-7 label that is not level 7 on its own has its other names listed.
    @Test
    fun theCountriesWithACountryOnlyLevelSevenLabelHaveTheirNames() {
        assertEquals(setOf("AU", "TH"), ExplicitLabels.COUNTRY_NAMES.values.toSet())
        assertEquals(7, RatingMap.levelOf("AU-R"))
        assertEquals(7, RatingMap.levelOf("TH-19"))
        assertEquals(5, RatingMap.levelOf("R"), "bare R is the US R")
        assertEquals(6, RatingMap.levelOf("19"), "a bare age")
    }

    @Test
    fun aListOnACommaOrSemicolonIsExplicitWhenAnyPartIs() {
        for (rating in listOf("USA:NC-17, UK:R18", "PG-13, R18", "R18+, sex", "R18;x", "TV-MA; NC-17")) {
            assertTrue(RatingMap.isExplicit(rating), rating)
        }
        for (rating in listOf("PG-13, R", "TV-MA, sex", "PG; R")) assertFalse(RatingMap.isExplicit(rating), rating)
    }

    @Test
    fun aDescriptorAfterTheLabelIsDropped() {
        val ratings =
            listOf(
                "R18 (sex (strong))",
                "R18 [sex]",
                "R18 [sex] (a).",
                "R18.",
                "NC-17: sexual content",
                "NC-17:sex",
                "GB-R18: sex",
                "Japan R18+ [sex]",
                "(Japan) R18+",
                "(R18)",
                "[NC-17]",
                "R18 (sex))",
                "R18 (a) b)",
                "Japan R18+ (sex))",
                "R18 (sex, strong)",
                "R18 (sex; violence)",
                "NC-17 (strong sex, nudity)",
                "Japan R18+ (a, b)",
                "PG / GB-R18 (a, b)",
                "R18 (sex [x)",
                "R18 ([x)",
                "R18+ (strong sex scenes, nudity, high-impact violence, coarse language)",
                "NC-17: explicit sexual content, graphic nudity and strong language throughout",
            )
        for (rating in ratings) assertTrue(RatingMap.isExplicit(rating), rating)
        for (rating in listOf("PG-13 (strong (sex))", "R: violence", "R [sex]", "TV-MA.", "R (sex")) {
            assertFalse(RatingMap.isExplicit(rating), rating)
        }
    }

    // The cap is per part of a `/` list, as `kid-hold-15` read it: a long list still reads each short part in full.
    @Test
    fun aLongListOnASlashStillReadsEachPart() {
        val list = "GB-12A / AU-M / DE-FSK 12 / NL-16 / FR-12 / SE-15 / DK-15 / "
        for (last in listOf("R18 (sex)", "NC-17: sex", "PG-13, R18", "AUS R")) {
            assertTrue(RatingMap.isExplicit(list + last), "[$list$last]")
        }
        assertFalse(RatingMap.isExplicit(list + "R (sex)"))
    }

    @Test
    fun aMainstreamRatingWithALongDescriptorIsNotExplicit() {
        val long = " (strong violence, language throughout, some sexual content and brief graphic nudity)"
        val colon = "R: strong violence, language throughout and drug use"
        for (rating in listOf("R$long", "TV-MA$long", "PG-13$long", colon)) {
            assertFalse(RatingMap.isExplicit(rating), rating)
        }
    }

    // Server text is not length-capped: a long, deeply nested rating is not read past the strip cap, and returns.
    @Test
    fun aLongNestedRatingIsBounded() {
        assertFalse(RatingMap.isExplicit("R18" + " (".repeat(5_000) + ")".repeat(5_000)))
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
