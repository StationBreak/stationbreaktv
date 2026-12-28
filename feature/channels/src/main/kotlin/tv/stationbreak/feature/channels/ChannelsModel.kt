// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.lineup.ChannelProperties
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.HiddenReason
import tv.stationbreak.core.domain.lineup.LineupAccess
import tv.stationbreak.core.domain.lineup.ResetResult
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.feature.channels.builder.BuilderMode

/** What one visit to the screen knows beyond what [ChannelsUi] shows. */
internal data class ChannelsModel(
    val generation: Int = 0,
    val account: LibraryAccount? = null,
    val channels: List<ChannelSummary> = emptyList(),
    val reasons: Map<ChannelId, HiddenReason?> = emptyMap(),
    /** The channels the viewer switched on whose day is still being built (#776). */
    val gettingReady: Set<ChannelId> = emptySet(),
    /** The first read of [reasons] has landed, or failed. */
    val reasonsRead: Boolean = false,
    /** The channels the viewer shows in a 4:3 window, as the store holds them (#92). */
    val fourByThree: Set<String> = emptySet(),
    /** The channels' own filler choices (#1821); a channel not in it follows the default. */
    val fillers: Map<ChannelId, FillerChoice> = emptyMap(),
    /** The filler set for all channels, and whether a library is chosen for its videos (#1884). */
    val fillerDefault: FillerChoice = FillerChoice.Off,
    val fillerLibraryChosen: Boolean = false,
    /** The viewer's watched policy per channel (#95). */
    val watched: WatchedChoices = WatchedChoices.NONE,
    /** The server's name for that library, once read; and the channels whose own rules put filler on the air. */
    val fillerLibraryName: String? = null,
    val rulesFiller: Set<ChannelId> = emptySet(),
    /** [channels] and [reasons] as rows, made only when one of them changes. */
    val rows: List<ChannelRow> = emptyList(),
    val access: LineupAccess = LineupAccess.Loading,
    val useMyCollections: Boolean = true,
    val changesStartAtMs: Long? = null,
    /** The entitlement and the custom-channel cap, as last seen (#793). */
    val isPro: Boolean = false,
    /** The store is available, so Pro is on offer (#99). */
    val proOffered: Boolean = false,
    /** Null until the cap's flow has emitted: a new channel is not opened on a guess (#805). */
    val canAddCustom: Boolean? = null,
    /** The value the viewer last asked "Use my collections" to take, until the change that sends it is done. */
    val householdWant: Boolean? = null,
    val focus: ChannelsFocus? = null,
    /** The channel to focus when the list first arrives. */
    val wantFocus: ChannelId? = null,
    val panel: ChannelsPanel? = null,
    /** The channel that holds the number a [ChannelsPanel.Swap] offers to take. */
    val holder: ChannelId? = null,
    val message: ChannelsMessage? = null,
    val confirmingReset: Boolean = false,
    val choice: Int = 0,
    val picker: PickerState? = null,
    val choosing: Boolean = false,
    val reset: ResetResult? = null,
    /** Lists that arrived while a reset ran: one of them is the lineup the reset made. */
    val listsDuringReset: Int = 0,
    /** A reset chose channels and the list it made has not arrived yet. */
    val awaitingList: Boolean = false,
    /** A change is out, so a second press sends nothing. */
    val pending: Boolean = false,
    val current: ChannelId? = null,
    val currentNumber: Int? = null,
    /** The builder is showing; the focus stays where it left from, so Back lands there. */
    val builder: BuilderMode? = null,
    /** A channel the builder just made, to focus when its row arrives. */
    val pendingFocus: ChannelId? = null,
    /** The first list of this visit has arrived: a wanted channel not in it no longer holds the focus back. */
    val listed: Boolean = false,
    /** The builder was asked for while the lineup's access was still loading: opened once it is known. */
    val wantBuilder: BuilderMode? = null,
    /** The channel whose properties sheet is open, and what was read for it (null while being read). */
    val about: ChannelId? = null,
    val properties: ChannelProperties? = null,
    /** The purchase screen shows over the list (#99). */
    val seeingPro: Boolean = false,
) {
    /** Whether [want] can be decided: the access is known and, for a new channel, so is the cap (#805). */
    fun settledFor(want: BuilderMode): Boolean =
        access != LineupAccess.Loading &&
            (access != LineupAccess.Editable || want is BuilderMode.Edit || canAddCustom != null)
}
