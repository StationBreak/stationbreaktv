// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model

import kotlin.test.Test
import kotlin.test.assertFalse

/** Spec 26: an item or a series that is logged by mistake prints no title, id or provider id. */
class MediaItemToStringTest {
    @Test
    fun anItemPrintsNoTitleIdOrProviderId() {
        val item =
            MediaItem(
                ItemId("SyntheticItemId"),
                "Synthetic Title",
                ItemKind.Episode,
                null,
                ItemId("SyntheticParent"),
                seriesId = ItemId("SyntheticSeriesId"),
                seriesName = "Synthetic Series",
                providerIds = mapOf("imdb" to "tt0000001"),
            )

        val text = item.toString()

        for (secret in listOf("Synthetic", "tt0000001", "imdb")) assertFalse(text.contains(secret), text)
    }

    @Test
    fun aSeriesPrintsNoNameIdOrProviderId() {
        val series =
            SeriesInfo(
                ItemId("SyntheticSeriesId"),
                "Synthetic Name",
                "TV-PG",
                listOf("Synthetic Genre"),
                listOf("Synthetic Tag"),
                listOf("Synthetic Studio"),
                mapOf("tvdb" to "70001"),
            )

        val text = series.toString()

        for (secret in listOf("Synthetic", "70001", "tvdb", "TV-PG")) assertFalse(text.contains(secret), text)
    }
}
