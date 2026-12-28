// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.domain.watched.WatchedSetting
import tv.stationbreak.core.model.ChannelId

/** No channel has a choice and none can be given (a screen with no lineup behind it). */
internal object NoWatchedSetting : WatchedSetting {
    override fun watchedChoices(account: LibraryAccount): Flow<WatchedChoices> = flowOf(WatchedChoices.NONE)

    override suspend fun setWatchedPolicy(
        account: LibraryAccount,
        id: ChannelId,
        policy: WatchedPolicy,
    ): Boolean = false
}
