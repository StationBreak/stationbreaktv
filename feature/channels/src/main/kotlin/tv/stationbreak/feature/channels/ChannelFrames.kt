// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import kotlinx.coroutines.flow.StateFlow
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.FourByThreeChannelStore

/** The channels the viewer shows in a 4:3 window on this TV (#92): what the channels screen reads and changes. */
internal interface ChannelFrames {
    /** The ids of the marked channels. */
    val marked: StateFlow<Set<String>>

    /** Marks [id], or clears it if it is marked. */
    fun toggle(id: ChannelId)
}

/** [ChannelFrames] kept in the viewer's preference file. */
internal class StoredFrames(
    private val store: FourByThreeChannelStore,
) : ChannelFrames {
    override val marked: StateFlow<Set<String>> get() = store.channels

    override fun toggle(id: ChannelId) = store.toggle(id.value, "channelsPanel")
}
