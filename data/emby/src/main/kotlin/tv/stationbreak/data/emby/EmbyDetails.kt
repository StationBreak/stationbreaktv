// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.MediaSummary
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserItemState
import tv.stationbreak.data.net.ServerText
import kotlin.math.roundToInt
import kotlin.time.Duration

/**
 * The details, watched-state and logo calls, as embydemo (Emby 4.11.0.24) answered them on 2026-12-16:
 *
 * - `GET /emby/Users/{id}/Items/{item}?Fields=Overview,Genres,MediaSources` is the whole item: overview, genres, year,
 *   runtime, rating, scores, `ImageTags`, the sources with their tracks and a `UserData` object. A missing
 *   `PremiereDate` in `Fields` is not a trap here: the year is `ProductionYear`, which comes with every item.
 * - There is no `UserData` route (it answers 404), so [userData] reads the item's own `UserData`.
 * - `POST /emby/Users/{id}/PlayedItems/{item}` marks it played (200, answering the new `UserData`).
 * - `GET /emby/Items/{item}/Images/Logo?tag=&maxHeight=` answers the PNG with the header token alone, and 404 for an
 *   item with no logo. A logo is the item's own, else the nearest parent's (`ParentLogoItemId`, as Jellyfin does).
 *
 * The DTOs and the mapper are COPIED from data:jellyfin (#43, dedupe later); the text cleaning is data:net's
 * [ServerText]. Everything here is untrusted server input: the scores, tracks and image tags are read as JSON values so
 * an odd one drops its own detail; a wrong type in the plain fields (year, genres, runtime) fails the answer.
 */
internal class EmbyDetails(
    private val calls: EmbyAuthorizedCall,
) {
    suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ): ServerResult<ItemDetails> =
        item(session, itemId, listOf("Fields" to "Overview,Genres,MediaSources")).flatMap { text ->
            EmbyWire.parse(text, EmbyDetailsDto.serializer()).map { dto -> EmbyDetailsMapper.map(itemId, dto) }
        }

    suspend fun userData(
        session: Session,
        itemId: ItemId,
    ): ServerResult<UserItemState> =
        item(session, itemId, listOf("EnableImages" to "false")).flatMap { text ->
            EmbyWire.parse(text, EmbyDetailsDto.serializer()).map { dto ->
                val data = dto.userData
                UserItemState(data?.playbackPositionTicks?.let(::embyDuration) ?: Duration.ZERO, data?.played == true)
            }
        }

    suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ): ServerResult<Unit> {
        val user = embyUserSegment(session) ?: return notAnId()
        return calls.send(session, EmbyEndpoint.post("Users", user, "PlayedItems", itemId.value)).map { }
    }

    suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ): ServerResult<ByteArray> {
        val query = listOf("tag" to logo.tag, "maxHeight" to maxHeight.coerceIn(1, MAX_LOGO_HEIGHT).toString())
        return calls.sendImage(session, EmbyEndpoint.get("Items", logo.owner.value, "Images", "Logo", query = query))
    }

    private suspend fun item(
        session: Session,
        itemId: ItemId,
        query: List<Pair<String, String>>,
    ): ServerResult<String> {
        val user = embyUserSegment(session) ?: return notAnId()
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", itemId.value, query = query))
    }

    private fun notAnId(): ServerResult<Nothing> = ServerResult.Failure(MediaServerError.NotAMediaServer())

    private companion object {
        /** The tallest logo a caller may ask the server for, so a bad value cannot ask for a huge image. */
        const val MAX_LOGO_HEIGHT = 1024
    }
}

/** Turns the details answer into [ItemDetails]: scores, tracks and image tags are checked, an odd one is dropped. */
internal object EmbyDetailsMapper {
    fun map(
        itemId: ItemId,
        dto: EmbyDetailsDto,
    ): ItemDetails =
        ItemDetails(
            id = itemId,
            overview = ServerText.overview(dto.overview),
            year = dto.productionYear,
            genres = ServerText.genres(dto.genres),
            runtime = dto.runTimeTicks?.let(::embyDuration),
            officialRating = ServerText.rating(dto.officialRating),
            criticRating = number(dto.criticRating, CRITIC_MAX)?.roundToInt(),
            communityRating = number(dto.communityRating, COMMUNITY_MAX),
            logo = logo(itemId, dto),
            media = media(dto),
        )

    /** [element] as a number from 0 to [max], or null: a score outside that, or not a number, is not shown. */
    private fun number(
        element: JsonElement?,
        max: Double,
    ): Double? = (element as? JsonPrimitive)?.doubleOrNull?.takeIf { it in 0.0..max }

    // The item's own logo, else the nearest parent's (an episode has its series'). A blank or unsafe id or tag is none.
    private fun logo(
        itemId: ItemId,
        dto: EmbyDetailsDto,
    ): ItemLogo? {
        val own = (dto.imageTags as? JsonObject)?.get("Logo")?.let { it as? JsonPrimitive }?.takeIf { it.isString }
        return runCatching {
            when {
                own != null -> {
                    ItemLogo(itemId, safeTag(own.content))
                }

                dto.parentLogoItemId != null && dto.parentLogoImageTag != null -> {
                    ItemLogo(ItemId(dto.parentLogoItemId), safeTag(dto.parentLogoImageTag))
                }

                else -> {
                    null
                }
            }
        }.getOrNull()
    }

    // The tag travels as a query value: a short run of the characters a tag is made of, or no logo.
    private fun safeTag(tag: String): String = tag.also { require(TAG.matches(it)) { "Not an image tag" } }

    // The first media source's tracks: the first picture, the audio the player would pick, and any subtitles.
    private fun media(dto: EmbyDetailsDto): MediaSummary? {
        val streams = dto.mediaSources?.firstOrNull()?.mediaStreams ?: return null
        val video = streams.firstOrNull { it.type.equals("Video", ignoreCase = true) }
        val audio = streams.filter { it.type.equals("Audio", ignoreCase = true) }
        val picked = audio.firstOrNull { isDefault(it) } ?: audio.firstOrNull()
        return MediaSummary(
            videoWidth = whole(video?.width),
            videoHeight = whole(video?.height),
            audioChannels = whole(picked?.channels),
            hasSubtitles = streams.any { it.type.equals("Subtitle", ignoreCase = true) },
        )
    }

    private fun isDefault(stream: EmbyDetailsStreamDto) = (stream.isDefault as? JsonPrimitive)?.booleanOrNull == true

    private fun whole(element: JsonElement?): Int? = (element as? JsonPrimitive)?.intOrNull?.takeIf { it > 0 }

    private const val CRITIC_MAX = 100.0
    private const val COMMUNITY_MAX = 10.0

    private val TAG = Regex("[A-Za-z0-9_-]{1,64}")
}

/** The part of an item the details panel and the watched state read; every other field is ignored. */
@Serializable
@Suppress("LongParameterList") // One property per wire field.
internal class EmbyDetailsDto(
    @SerialName("Overview") val overview: String? = null,
    @SerialName("ProductionYear") val productionYear: Int? = null,
    @SerialName("Genres") val genres: List<String>? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("OfficialRating") val officialRating: String? = null,
    @SerialName("CriticRating") val criticRating: JsonElement? = null,
    @SerialName("CommunityRating") val communityRating: JsonElement? = null,
    // A dictionary of image kind to tag; only "Logo" is read.
    @SerialName("ImageTags") val imageTags: JsonElement? = null,
    // On an episode, the logo of the series (the nearest parent that has one).
    @SerialName("ParentLogoItemId") val parentLogoItemId: String? = null,
    @SerialName("ParentLogoImageTag") val parentLogoImageTag: String? = null,
    @SerialName("MediaSources") val mediaSources: List<EmbyDetailsSourceDto>? = null,
    @SerialName("UserData") val userData: EmbyUserDataDto? = null,
)

@Serializable
internal class EmbyDetailsSourceDto(
    @SerialName("MediaStreams") val mediaStreams: List<EmbyDetailsStreamDto>? = null,
)

/** One track: its kind, and the numbers the tags use, each read as a JSON value so one odd value can't fail all. */
@Serializable
internal class EmbyDetailsStreamDto(
    @SerialName("Type") val type: String? = null,
    @SerialName("Width") val width: JsonElement? = null,
    @SerialName("Height") val height: JsonElement? = null,
    @SerialName("Channels") val channels: JsonElement? = null,
    @SerialName("IsDefault") val isDefault: JsonElement? = null,
)

@Serializable
internal class EmbyUserDataDto(
    @SerialName("PlaybackPositionTicks") val playbackPositionTicks: Long = 0,
    @SerialName("Played") val played: Boolean = false,
)
