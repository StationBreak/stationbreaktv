// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ResumePoint

/**
 * Turns the resume listing of Jellyfin and Emby (`Items/Resume`, the same fields) into [ResumePoint]s. An episode
 * counts for its series, so a show shows once, at the episode watched last; an item with no position or with no id to
 * name a title by is left out. The answer is untrusted: only the fields read here can fail it.
 */
object ResumeMapper {
    fun map(
        page: ResumeItemsDto,
        limit: Int,
        toId: (String) -> ItemId,
    ): List<ResumePoint> =
        page.items
            .mapNotNull { item ->
                val title = (if (item.type == EPISODE) item.seriesId else item.id)?.let(toId)
                val position = item.userData?.let { ticksToDuration(it.playbackPositionTicks) }
                val runtime = item.runTimeTicks?.let(::ticksToDuration)
                if (title == null || position == null) null else ResumePoint(title, position, runtime)
            }.distinctBy { it.title }
            .take(limit)

    private const val EPISODE = "Episode"
}

@Serializable
class ResumeItemsDto(
    @SerialName("Items") val items: List<ResumeItemDto> = emptyList(),
)

@Serializable
class ResumeItemDto(
    @SerialName("Id") val id: String,
    @SerialName("Type") val type: String = "",
    @SerialName("SeriesId") val seriesId: String? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("UserData") val userData: ResumeUserDataDto? = null,
)

@Serializable
class ResumeUserDataDto(
    @SerialName("PlaybackPositionTicks") val playbackPositionTicks: Long = 0,
)
