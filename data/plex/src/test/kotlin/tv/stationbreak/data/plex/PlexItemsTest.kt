// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.data.net.NumericIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Doc-derived fixtures (ADR-0036 section 10), shaped like the Plex API reference's metadata, with invented values. */
class PlexItemsTest {
    private fun page(vararg items: String): String {
        val body = items.joinToString(",")
        return """{"MediaContainer":{"size":${items.size},"Metadata":[$body]}}"""
    }

    private fun items(text: String) = PlexItems.window(text)?.entries?.mapNotNull(PlexItems::mediaItem)

    private fun series(text: String) = PlexItems.window(text)?.entries?.mapNotNull(PlexItems::seriesInfo)

    private fun one(item: String): MediaItem = items(page(item))!!.single()

    private val movie =
        """{"ratingKey":"101","type":"movie","title":"Lantern","year":1999,"duration":6000000,"addedAt":1600000000,
        "originallyAvailableAt":"1999-03-31","contentRating":"gb/15","studio":"Acme Pictures","unknownKey":{"a":1},
        "Genre":[{"tag":"Drama"},{"tag":"Thriller"}],"Label":[{"tag":"holiday"}],
        "Guid":[{"id":"imdb://tt0133093"},{"id":"tmdb://603"},{"id":"tvdb://169"}]}"""

    private val episode =
        """{"ratingKey":"202","type":"episode","title":"Pilot","index":3,"parentIndex":2,"parentRatingKey":"150",
        "grandparentRatingKey":"100","grandparentTitle":"Harbor","contentRating":"TV-G","duration":1500000}"""

    @Test
    fun aMovieMapsEveryField() {
        val item = one(movie)

        assertEquals(NumericIds.fromWire("101"), item.id)
        assertEquals("Lantern", item.name)
        assertEquals(ItemKind.Movie, item.kind)
        assertEquals(100.minutes, item.runtime)
        assertEquals(1999, item.productionYear)
        assertEquals("1999-03-31", item.premiereDate)
        assertEquals(Instant.fromEpochSeconds(1_600_000_000), item.dateCreated)
        assertEquals("gb/15", item.officialRating)
        assertEquals(listOf("Drama", "Thriller"), item.genres)
        assertEquals(listOf("holiday"), item.tags)
        assertEquals(listOf("Acme Pictures"), item.studios)
        assertEquals(mapOf("imdb" to "tt0133093", "tmdb" to "603", "tvdb" to "169"), item.providerIds)
    }

    @Test
    fun anEpisodeCarriesItsSeriesSeasonAndNumbers() {
        val item = one(episode)

        assertEquals(ItemKind.Episode, item.kind)
        assertEquals(NumericIds.fromWire("100"), item.seriesId)
        assertEquals(NumericIds.fromWire("150"), item.seasonId)
        assertEquals("Harbor", item.seriesName)
        assertEquals(2, item.seasonNumber)
        assertEquals(3, item.episodeNumber)
        assertEquals("TV-G", item.officialRating)
    }

    @Test
    fun aSeasonsIndexIsItsSeasonNumberAndItsParentIsTheShow() {
        val item = one("""{"ratingKey":"150","type":"season","index":2,"parentRatingKey":"100"}""")

        assertEquals(NumericIds.fromWire("100"), item.seriesId)
        assertEquals(2, item.seasonNumber)
        assertNull(item.episodeNumber)
        assertNull(item.seasonId)
    }

    @Test
    fun aListItemWithoutGuidOrLabelHasNoTagsOrIds() {
        val item = one("""{"ratingKey":"7","type":"movie","contentRating":"PG","Genre":[{"tag":"Comedy"}]}""")

        assertEquals(emptyList(), item.tags)
        assertEquals(emptyMap(), item.providerIds)
        assertEquals(listOf("Comedy"), item.genres)
    }

    @Test
    fun aShowsRatingIsItsOwnContentRatingUnchanged() {
        val show = """{"ratingKey":"100","type":"show","title":"Harbor","contentRating":"Not Rated"}"""
        val shows = series(page(show))!!

        assertEquals("Not Rated", shows.single().officialRating)
        assertEquals(NumericIds.fromWire("100"), shows.single().id)
    }

    @Test
    fun everyFieldMissingStillMapsAnItemWithAKey() {
        val item = one("""{"ratingKey":"9"}""")

        assertEquals(NumericIds.fromWire("9"), item.id)
        assertEquals("", item.name)
        assertEquals(ItemKind.Other, item.kind)
        assertNull(item.runtime)
        assertNull(item.officialRating)
        assertNull(item.dateCreated)
        assertNull(item.premiereDate)
        assertNull(item.productionYear)
        assertEquals(emptyList(), item.studios)
    }

    @Test
    fun aWrongTypedFieldIsAbsentAndNeverFailsThePage() {
        val bad =
            """{"ratingKey":"5","type":3,"title":["x"],"duration":"soon","year":{"a":1},"addedAt":true,
            "originallyAvailableAt":12,"contentRating":7,"studio":[1],"Genre":"Drama","Label":[1,null,{"tag":2}],
            "Guid":[{"id":9},"tmdb://1",{"id":"nonsense"}],"index":"x","parentIndex":[]}"""
        val items = items(page(bad, movie))!!

        assertEquals(2, items.size)
        assertEquals("", items[0].name)
        assertNull(items[0].officialRating)
        assertEquals(emptyMap(), items[0].providerIds)
        assertEquals("Lantern", items[1].name)
    }

    @Test
    fun aNumberBeyondIntRangeIsAbsentNotWrapped() {
        val big = """{"ratingKey":"7","type":"episode","year":4294967297,"index":4294967297,"parentIndex":-1}"""
        val item = items(page(big))!!.single()

        assertNull(item.productionYear)
        assertNull(item.episodeNumber)
        assertEquals(-1, item.seasonNumber)
    }

    @Test
    fun aBooleanOrNestedRatingKeyIsNoIdButAStringOrNumberIs() {
        val keys = arrayOf("true", "[1]", "{\"a\":1}", "7", "\"8\"")
        val items = items(page(*keys.map { """{"ratingKey":$it,"type":"movie"}""" }.toTypedArray()))!!

        assertEquals(listOf("7", "8"), items.map { NumericIds.toWire(it.id) })
    }

    @Test
    fun anItemWithoutAUsableKeyIsDroppedAndTheRestOfThePageStays() {
        val bad = arrayOf("""{"title":"no key"}""", """{"ratingKey":"a b"}""", """{"ratingKey":[1]}""")
        val items = items(page(*bad, movie))!!

        assertEquals(listOf(NumericIds.fromWire("101")), items.map { it.id })
    }

    @Test
    fun aNumericRatingKeyIsRead() {
        assertEquals(NumericIds.fromWire("12"), one("""{"ratingKey":12}""").id)
    }

    @Test
    fun anAnswerThatIsNotAPlexObjectIsNullAndAnEmptyContainerIsEmpty() {
        assertNull(items("not json"))
        assertNull(items("[1]"))
        assertNull(items("{}"))
        assertEquals(emptyList(), items("""{"MediaContainer":{"size":0}}"""))
    }

    @Test
    fun hostileTextDoesNotFailTheItem() {
        val control = String(Character.toChars(0x202E)) + String(Character.toChars(0x200B))
        val huge = "x".repeat(2_000_000)
        val item =
            one(
                """{"ratingKey":"1","title":"$huge","studio":"Lan${control}tern","contentRating":"$huge",
                "Genre":[{"tag":"$huge"}],"Guid":[{"id":"tmdb://$huge"},{"id":"imdb://tt1;x=y"},{"id":"TMDB://5"}]}""",
            )

        assertEquals(listOf("Lantern"), item.studios)
        assertEquals(mapOf("tmdb" to "5"), item.providerIds)
        // Like Jellyfin and Emby, title and rating are stored as sent; the transport caps the answer's size.
        assertEquals(huge, item.name)
        assertEquals(huge, item.officialRating)
        assertEquals(emptyList(), item.genres)
    }

    @Test
    fun anOutOfRangeDateOrYearIsAbsent() {
        val json = """{"ratingKey":"1","addedAt":99999999999999,"originallyAvailableAt":"2020-13-45","duration":-5}"""
        val item = one(json)

        assertNull(item.dateCreated)
        assertNull(item.premiereDate)
        assertNull(item.runtime)
    }
}
