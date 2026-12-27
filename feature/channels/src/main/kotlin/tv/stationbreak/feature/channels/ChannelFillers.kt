// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.FillerSetting
import tv.stationbreak.core.model.ChannelId

/** The filler each channel was given by the viewer (#1821): what the channels screen reads and changes. */
internal interface ChannelFillers {
    /**
     * The choices of [account]: those of the channels that have one of their own (a channel not in them follows the
     * default), the default for all, and the library the videos come from.
     */
    fun choices(account: LibraryAccount): Flow<FillerChoices>

    /** Gives [id] [choice], or takes its own choice away for null. True when it was stored. */
    suspend fun set(
        account: LibraryAccount,
        id: ChannelId,
        choice: FillerChoice?,
    ): Boolean
}

/** [ChannelFillers] on the lineup's per-account choices. */
internal class LineupFillers(
    private val setting: FillerSetting,
) : ChannelFillers {
    override fun choices(account: LibraryAccount): Flow<FillerChoices> = setting.fillerChoices(account)

    override suspend fun set(
        account: LibraryAccount,
        id: ChannelId,
        choice: FillerChoice?,
    ): Boolean = setting.setChannelFiller(account, id, choice)
}

/** No channel has a choice and none can be given (a screen with no lineup behind it). */
internal object NoFillers : ChannelFillers {
    override fun choices(account: LibraryAccount): Flow<FillerChoices> = flowOf(FillerChoices.NONE)

    override suspend fun set(
        account: LibraryAccount,
        id: ChannelId,
        choice: FillerChoice?,
    ): Boolean = false
}

/**
 * What a row of the filler list gives the channel (#1884): null takes its own choice away (it follows the default),
 * and a content keeps the count of the choice the channel has now.
 */
internal fun Choice.fillerOption(current: FillerChoice?): FillerChoice? {
    val every = (current as? FillerChoice.AfterEvery)?.every ?: 1
    return when (this) {
        Choice.FillerOff -> FillerChoice.Off
        Choice.FillerStationIds -> FillerChoice.AfterEvery(every, FillerContent.StationIds)
        Choice.FillerVideos -> FillerChoice.AfterEvery(every, FillerContent.Videos)
        Choice.FillerBoth -> FillerChoice.AfterEvery(every, FillerContent.Both)
        else -> null
    }
}
