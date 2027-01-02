// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.ResumePoint
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserItemState
import tv.stationbreak.data.net.ItemDetailsDto
import tv.stationbreak.data.net.ItemDetailsMapper
import tv.stationbreak.data.net.NumericIds
import tv.stationbreak.data.net.ResumeItemsDto
import tv.stationbreak.data.net.ResumeMapper
import tv.stationbreak.data.net.ticksToDuration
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
 * The details DTOs and mapper are shared with data:jellyfin ([ItemDetailsMapper], #1515). Everything here is
 * untrusted server input: the scores, tracks and image tags are read as JSON values so an odd one drops its own
 * detail; a wrong type in the plain fields (year, genres, runtime) fails the answer. [userData] reads only the item's
 * `UserData`, so nothing else in the item can fail it.
 */
internal class EmbyDetails(
    private val calls: EmbyAuthorizedCall,
) {
    suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ): ServerResult<ItemDetails> =
        item(session, itemId, listOf("Fields" to "Overview,Genres,MediaSources")).flatMap { text ->
            EmbyWire.parse(text, ItemDetailsDto.serializer()).map { dto ->
                ItemDetailsMapper.map(itemId, dto, ::ticksToDuration)
            }
        }

    suspend fun userData(
        session: Session,
        itemId: ItemId,
    ): ServerResult<UserItemState> =
        item(session, itemId, listOf("EnableImages" to "false")).flatMap { text ->
            EmbyWire.parse(text, EmbyUserDataItemDto.serializer()).map { dto ->
                val data = dto.userData
                val position = data?.playbackPositionTicks?.let(::ticksToDuration) ?: Duration.ZERO
                UserItemState(position, data?.played == true)
            }
        }

    suspend fun resumePoints(
        session: Session,
        limit: Int,
    ): ServerResult<List<ResumePoint>> {
        val user = embyUserSegment(session) ?: return notAnId()
        // Episodes collapse to their series, so the page is asked for more than [limit] to still fill it.
        val query =
            listOf(
                "Limit" to (limit * RESUME_OVERFETCH).toString(),
                "MediaTypes" to "Video",
                "IncludeItemTypes" to "Movie,Episode",
                "EnableTotalRecordCount" to "false",
                "EnableImages" to "false",
            )
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", "Resume", query = query)).flatMap { text ->
            EmbyWire.parse(text, ResumeItemsDto.serializer()).map {
                ResumeMapper.map(it, limit, NumericIds::fromWire)
            }
        }
    }

    suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ): ServerResult<Unit> {
        val user = embyUserSegment(session) ?: return notAnId()
        return calls.send(session, EmbyEndpoint.post("Users", user, "PlayedItems", NumericIds.toWire(itemId))).map { }
    }

    suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ): ServerResult<ByteArray> {
        val query = listOf("tag" to logo.tag, "maxHeight" to maxHeight.coerceIn(1, MAX_LOGO_HEIGHT).toString())
        val endpoint = EmbyEndpoint.get("Items", NumericIds.toWire(logo.owner), "Images", "Logo", query = query)
        return calls.sendImage(session, endpoint)
    }

    /** The first of the item's Primary, Thumb and Backdrop images the server has, scaled to at most [maxHeight]. */
    suspend fun poster(
        session: Session,
        itemId: ItemId,
        maxHeight: Int,
    ): ServerResult<ByteArray> {
        val query = listOf("maxHeight" to maxHeight.coerceIn(1, MAX_LOGO_HEIGHT).toString())
        var answer: ServerResult<ByteArray> = ServerResult.Failure(MediaServerError.NotFound())
        for (kind in POSTER_KINDS) {
            val endpoint = EmbyEndpoint.get("Items", NumericIds.toWire(itemId), "Images", kind, query = query)
            answer = calls.sendImage(session, endpoint)
            if (answer.errorOrNull() !is MediaServerError.NotFound) break
        }
        return answer
    }

    private suspend fun item(
        session: Session,
        itemId: ItemId,
        query: List<Pair<String, String>>,
    ): ServerResult<String> {
        val user = embyUserSegment(session) ?: return notAnId()
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", NumericIds.toWire(itemId), query = query))
    }

    private fun notAnId(): ServerResult<Nothing> = ServerResult.Failure(MediaServerError.NotAMediaServer())

    private companion object {
        /** The tallest logo a caller may ask the server for, so a bad value cannot ask for a huge image. */
        const val MAX_LOGO_HEIGHT = 1024

        /** How many times the wanted count a resume call asks for, because an episode collapses into its series. */
        const val RESUME_OVERFETCH = 3

        /** The image kinds a poster is taken from, in order: the first the server has one of. */
        val POSTER_KINDS = listOf("Primary", "Thumb", "Backdrop")
    }
}

/** Only the item's own watched state; the rest of the item can't fail a user-data read. */
@Serializable
internal class EmbyUserDataItemDto(
    @SerialName("UserData") val userData: EmbyUserDataDto? = null,
)

@Serializable
internal class EmbyUserDataDto(
    @SerialName("PlaybackPositionTicks") val playbackPositionTicks: Long = 0,
    @SerialName("Played") val played: Boolean = false,
)
