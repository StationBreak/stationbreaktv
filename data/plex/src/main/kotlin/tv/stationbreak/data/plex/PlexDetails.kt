// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.MediaSummary
import tv.stationbreak.data.net.ServerText
import kotlin.math.roundToInt

/**
 * The details and logo reads of the port over a [sender] bound to the chosen server (ADR-0036 section 5), with its
 * token. Fields are the documented `Metadata` ones: `summary`, `year`, `Genre`, `duration` (ms), `contentRating`,
 * `rating` (the critics' score, 0 to 10) and `audienceRating` (0 to 10), `Image` entries (type `clearLogo`) and the
 * first `Media` with its `Part` / `Stream` tracks (`streamType` 3 is a subtitle). Everything is untrusted server input:
 * text goes through [ServerText], a number outside its range is dropped, and a logo URL that is not exactly
 * `/library/metadata/{this item}/clearLogo/{digits}` is no logo. An odd value drops its own detail, never the answer.
 *
 * **Not verified on a real server:** these names are read from the docs, not from a recorded answer, and whether the
 * server scales an image (the documented photo transcoder) is unknown, so [logo] ignores its `maxHeight` and answers
 * the server's own image, which must fit in `MediaServer.MAX_LOGO_BYTES`.
 */
internal class PlexDetails(
    private val sender: PlexSender,
) {
    suspend fun itemDetails(
        token: AccessToken,
        itemId: ItemId,
    ): ServerResult<ItemDetails> =
        when (val answer = sender.send(PlexEndpoint.metadata(itemId), token)) {
            is ServerResult.Failure -> {
                answer
            }

            is ServerResult.Success -> {
                val window = PlexItems.window(answer.value)
                val entry = window?.entries?.firstOrNull()
                when {
                    window == null -> ServerResult.Failure(MediaServerError.ServerError())
                    entry == null -> ServerResult.Failure(MediaServerError.NotFound())
                    else -> ServerResult.Success(details(itemId, entry))
                }
            }
        }

    suspend fun logo(
        token: AccessToken,
        logo: ItemLogo,
    ): ServerResult<ByteArray> =
        if (TAG.matches(logo.tag)) {
            sender.sendImage(PlexEndpoint.logo(logo.owner, logo.tag), token)
        } else {
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        }

    /** The item's `thumb` (its poster), else its `art`: the first the server has, as the server sends it. */
    suspend fun poster(
        token: AccessToken,
        itemId: ItemId,
    ): ServerResult<ByteArray> {
        var answer: ServerResult<ByteArray> = ServerResult.Failure(MediaServerError.NotFound())
        for (kind in POSTER_KINDS) {
            answer = sender.sendImage(PlexEndpoint.image(itemId, kind), token)
            if (answer.errorOrNull() !is MediaServerError.NotFound) break
        }
        return answer
    }

    private fun details(
        itemId: ItemId,
        entry: JsonObject,
    ) = ItemDetails(
        id = itemId,
        overview = ServerText.overview(text(entry["summary"])),
        year = int(entry["year"])?.takeIf { it > 0 },
        genres = ServerText.genres(tags(entry["Genre"])),
        runtime = number(entry["duration"])?.let(::duration),
        officialRating = ServerText.rating(text(entry["contentRating"])),
        criticRating = score(entry["rating"], CRITIC_MAX)?.let { (it * CRITIC_SCALE).roundToInt() },
        communityRating = score(entry["audienceRating"], COMMUNITY_MAX),
        logo = logoOf(itemId, entry),
        media = mediaOf(entry),
    )

    // The score as a number from 0 to [max], or null: one outside that, or not a number, is not shown.
    private fun score(
        element: JsonElement?,
        max: Double,
    ): Double? = (element as? JsonPrimitive)?.doubleOrNull?.takeIf { it in 0.0..max }

    // The item's own `clearLogo` image. Its URL is rebuilt from the digits it names, never used as the server sent it.
    private fun logoOf(
        itemId: ItemId,
        entry: JsonObject,
    ): ItemLogo? {
        val images = (entry["Image"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        val url = images.firstOrNull { text(it["type"]) == "clearLogo" }?.let { text(it["url"]) }
        val (owner, tag) = url?.let(LOGO_URL::matchEntire)?.destructured ?: return null
        return if (owner == itemId.wire) ItemLogo(itemId, tag) else null
    }

    // The first media: its picture size and audio channels, and whether any of its tracks is a subtitle.
    private fun mediaOf(entry: JsonObject): MediaSummary? {
        val media = (entry["Media"] as? JsonArray)?.firstOrNull() as? JsonObject ?: return null
        val tracks =
            (media["Part"] as? JsonArray)
                .orEmpty()
                .flatMap { ((it as? JsonObject)?.get("Stream") as? JsonArray).orEmpty() }
                .mapNotNull { it as? JsonObject }
        return MediaSummary(
            videoWidth = positive(media["width"]),
            videoHeight = positive(media["height"]),
            audioChannels = positive(media["audioChannels"]),
            hasSubtitles = tracks.any { int(it["streamType"]) == SUBTITLE_STREAM },
        )
    }

    private fun positive(element: JsonElement?): Int? = int(element)?.takeIf { it > 0 }

    private companion object {
        const val CRITIC_MAX = 10.0
        const val CRITIC_SCALE = 10
        const val COMMUNITY_MAX = 10.0
        const val SUBTITLE_STREAM = 3
        val LOGO_URL = Regex("/library/metadata/(\\d{1,20})/clearLogo/(\\d{1,20})")
        val TAG = Regex("\\d{1,20}")

        /** The picture kinds a poster is taken from, in order: the poster (`thumb`), then the backdrop (`art`). */
        val POSTER_KINDS = listOf("thumb", "art")
    }
}
