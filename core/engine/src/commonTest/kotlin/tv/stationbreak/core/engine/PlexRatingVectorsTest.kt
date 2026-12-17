// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * ADR-0036 section 6 (#1497): Plex's `contentRating` is passed on unchanged as the official rating, so these are the
 * strings a Plex item carries, with the tier the rating map gives them. It is the one map every adapter uses (Jellyfin
 * and Emby send the same strings), so a Plex title never lands in a lower band than the same text from them. Unrated,
 * blank and unknown fail upward to Adult. `data:plex` may not depend on the engine, so the vectors live here.
 */
class PlexRatingVectorsTest {
    private val vectors: List<Pair<String?, RatingTier>> =
        listOf(
            "PG" to RatingTier.Family,
            "TV-14" to RatingTier.Teen,
            "TV-G" to RatingTier.Family,
            "gb/15" to RatingTier.Adult,
            "za/15" to RatingTier.Adult,
            "" to RatingTier.Adult,
            "   " to RatingTier.Adult,
            null to RatingTier.Adult,
            "Not Rated" to RatingTier.Adult,
            "Passed" to RatingTier.Adult,
            "Approved" to RatingTier.Adult,
        )

    @Test
    fun plexContentRatingsLandInTheTiersOfTheRatingMap() {
        for ((rating, tier) in vectors) {
            assertEquals(tier, RatingTier.of(movie(idOf(1), rating = rating), null), "rating: $rating")
        }
    }

    @Test
    fun aLowercaseCountryPrefixIsReadAsTheUppercaseOne() {
        for (code in listOf("gb/15" to "GB/15", "gb/PG" to "GB/PG")) {
            assertNotNull(RatingMap.levelOf(code.second), code.second)
            assertEquals(RatingMap.levelOf(code.second), RatingMap.levelOf(code.first), code.first)
        }
    }

    @Test
    fun aCountryWithNoTableHasNoLevelInEitherSpelling() {
        assertNull(RatingMap.levelOf("ZA/15"))
        assertNull(RatingMap.levelOf("za/15"))
    }
}
