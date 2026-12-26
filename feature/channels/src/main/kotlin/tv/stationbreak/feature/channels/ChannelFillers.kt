// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.lineup.FillerSetting
import tv.stationbreak.core.model.ChannelId

/** The filler each channel was given by the viewer (#1821): what the channels screen reads and changes. */
internal interface ChannelFillers {
    /** The choices of [account]'s channels that have one of their own; a channel not in it follows the default. */
    fun choices(account: LibraryAccount): Flow<Map<ChannelId, FillerChoice>>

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
    override fun choices(account: LibraryAccount): Flow<Map<ChannelId, FillerChoice>> {
        val all = setting.fillerChoices(account)
        return all.map { it.channels }
    }

    override suspend fun set(
        account: LibraryAccount,
        id: ChannelId,
        choice: FillerChoice?,
    ): Boolean = setting.setChannelFiller(account, id, choice)
}

/** No channel has a choice and none can be given (a screen with no lineup behind it). */
internal object NoFillers : ChannelFillers {
    override fun choices(account: LibraryAccount): Flow<Map<ChannelId, FillerChoice>> = flowOf(emptyMap())

    override suspend fun set(
        account: LibraryAccount,
        id: ChannelId,
        choice: FillerChoice?,
    ): Boolean = false
}

/** What Select on a channel's filler row gives next: follow the default, Off, then after every 1, 2 and 3 shows. */
internal fun FillerChoice?.nextFiller(): FillerChoice? =
    when (this) {
        null -> FillerChoice.Off
        FillerChoice.Off -> FillerChoice.AfterEvery(1)
        is FillerChoice.AfterEvery -> if (every < FillerChoice.MAX_EVERY) FillerChoice.AfterEvery(every + 1) else null
    }
