// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import tv.stationbreak.core.model.GENRES_MAX
import tv.stationbreak.core.model.TAGS_MAX
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NameBudgetMappingTest {
    private val manyGenres = (1..1000).map { "genre$it" }
    private val manyTags = (1..1000).map { "tag$it" }
    private val hugeTag = "t".repeat(10_000)

    @Test
    fun anItemFromAHostileServerMapsToAtMostTheCaps() {
        val item = toMediaItem(ItemDto(id = "i1", genres = manyGenres, tags = listOf(hugeTag) + manyTags))
        assertEquals(manyGenres.take(GENRES_MAX), item.genres)
        assertEquals(manyTags.take(TAGS_MAX), item.tags)
        assertTrue(item.tags.none { it.length > 256 })
    }

    @Test
    fun aSeriesFromAHostileServerMapsToAtMostTheCaps() {
        val series = toSeriesInfo(SeriesDto(id = "s1", genres = manyGenres, tags = listOf(hugeTag) + manyTags))
        assertEquals(manyGenres.take(GENRES_MAX), series.genres)
        assertEquals(manyTags.take(TAGS_MAX), series.tags)
    }

    @Test
    fun aRealisticItemMapsUnchanged() {
        val tags = (1..44).map { "Tag $it" } + "anime"
        val genres = listOf("Animation", "Comedy", "Family")
        assertEquals(tags, toMediaItem(ItemDto(id = "i1", genres = genres, tags = tags)).tags)
        assertEquals(genres, toMediaItem(ItemDto(id = "i1", genres = genres, tags = tags)).genres)
        assertEquals(tags, toSeriesInfo(SeriesDto(id = "s1", genres = genres, tags = tags)).tags)
        assertEquals(genres, toSeriesInfo(SeriesDto(id = "s1", genres = genres, tags = tags)).genres)
    }
}
