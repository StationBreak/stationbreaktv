// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.lineup.BandNeeded
import tv.stationbreak.core.domain.lineup.ChannelKind
import tv.stationbreak.core.domain.lineup.ChannelProperties
import tv.stationbreak.core.domain.lineup.HiddenReason
import tv.stationbreak.core.domain.lineup.LineupAccess
import tv.stationbreak.core.domain.lineup.ShelfReason
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.feature.channels.builder.BuilderMode

/** The three lists of the channel screen: switched on, known but not on, and switched off by the viewer. */
internal enum class ChannelGroup { On, Shelf, Off }

/** One row of the channel screen. */
internal data class ChannelRow(
    val id: ChannelId,
    val number: Int?,
    val name: String,
    val group: ChannelGroup,
    val kind: ChannelKind,
    val kid: Boolean,
    val optIn: Boolean,
    /** Why an On channel has nothing to air today; null for the others and for a channel that has something. */
    val reason: HiddenReason?,
    /** When an On channel with [reason] `EmptyToday` starts (the day start it was switched on for); null otherwise. */
    val startsAtMs: Long? = null,
    /** Why a shelved channel is not on, or why one on today leaves at the next day start; null for the others. */
    val shelfReason: ShelfReason? = null,
    /** When an On channel the planner dropped leaves (next day start); the note says so, not [shelfReason]. */
    val leavesAtMs: Long? = null,
    /** The viewer chose this number, so "Default number" shows. */
    val hasOverride: Boolean,
    /** The viewer just switched this channel on and its day is still being built (#776): it has no reason yet. */
    val gettingReady: Boolean = false,
    /** The catalog key of the channel's logo; null for a channel with none, which shows its initials. */
    val markKey: String? = null,
    /** The viewer made this channel, so the free tier may change it; a retired starter is Custom and is not (#805). */
    val viewerMade: Boolean = kind == ChannelKind.Custom,
    /** The viewer chose to show this channel in a 4:3 window on this TV (#92). */
    val fourByThree: Boolean = false,
    /** The viewer's own filler choice for this channel (#1821); null: it follows the default. */
    val filler: FillerChoice? = null,
    /** What the viewer chose for titles they have played on this channel (#95). */
    val watched: WatchedPolicy = WatchedPolicy.Include,
)

/**
 * What a free viewer reached for that is part of Pro (#99, #1071): the note says it, and offers the purchase screen
 * where the store is available.
 */
internal enum class ProNeed {
    /** Switching a built-in channel on or off, numbering it, or putting its number back. */
    Reshape,

    /** Resetting the planner's lineup. */
    Reset,

    /** Another custom channel, with the free allowance used up. */
    CustomLimit,

    /** Copying the adult built-in channel (#984): a copy is adult content, which free does not make. */
    AdultCopy,

    /** Showing a channel in a 4:3 window (#92): a Pro look. */
    FourByThree,

    /** Filler between a channel's shows (#1821): part of Pro. */
    Filler,
}

/** The small dialog open over the list, about one channel (a [ChannelsPanel.NeedsPro] one may be about none). */
internal sealed interface ChannelsPanel {
    val id: ChannelId?

    data class Actions(
        override val id: ChannelId,
    ) : ChannelsPanel

    /** The channel's filler list (#1884): five radio rows over the actions panel's (or the sheet's) Filler row. */
    data class FillerPick(
        override val id: ChannelId,
    ) : ChannelsPanel

    /** The channel's watched list (#95): three radio rows over the actions panel's (or the sheet's) Watched row. */
    data class WatchedPick(
        override val id: ChannelId,
    ) : ChannelsPanel

    data class ConfirmOptIn(
        override val id: ChannelId,
    ) : ChannelsPanel

    data class Number(
        override val id: ChannelId,
        val start: Int,
    ) : ChannelsPanel

    data class Swap(
        override val id: ChannelId,
        val number: Int,
        val holderName: String,
        val toDefault: Boolean,
    ) : ChannelsPanel

    /**
     * The viewer is not Pro and chose something that is: See Pro (only where the store is available) opens the
     * purchase screen, OK closes this.
     */
    data class NeedsPro(
        val need: ProNeed,
        override val id: ChannelId? = null,
    ) : ChannelsPanel

    /**
     * "Forget this account's channels" asks first: everything the TV holds of the account's channels would be lost, so
     * the question starts on Cancel. It is about no channel.
     */
    data object ConfirmForget : ChannelsPanel {
        override val id: ChannelId? = null
    }
}

/** A line the screen shows after something did not happen. */
internal enum class ChannelsMessage {
    KidsBand,

    /** The number is below the lowest band the channel may use (#1097): Family, Teen or Adult numbers and up. */
    NeedsFamily,
    NeedsTeen,
    NeedsGeneral,
    LastOn,
    NoNumber,
    NotEditable,

    /** A press that waited for the lineup to be known gave up: it did not become known in time. */
    NotReady,
    NotChosenYet,
    SaveFailed,
    Failed,
    LibrariesUnavailable,

    /** The account's channels were forgotten: the next library update chooses new ones. */
    Forgotten,

    /** The account's channels could not all be removed; some may be gone. */
    ForgetFailed,

    /** A free viewer asked for a number a built-in channel holds: it is not swapped, so the number is just taken. */
    NumberTaken,

    /** The same for Default number: there is no number to pick again, so the note does not ask for one. */
    DefaultNumberTaken,
}

/** The one of [family], [teen] and [general] this need names (#1097): the list's and the builder's lines use it. */
internal fun <T> BandNeeded.pick(
    family: T,
    teen: T,
    general: T,
): T =
    when (this) {
        BandNeeded.Family -> family
        BandNeeded.Teen -> teen
        BandNeeded.General -> general
    }

/** The line for a number below the lowest band [needs] a channel may use (#1097). */
internal fun belowBandMessage(needs: BandNeeded): ChannelsMessage =
    needs.pick(ChannelsMessage.NeedsFamily, ChannelsMessage.NeedsTeen, ChannelsMessage.NeedsGeneral)

/** Where the focus is, by identity, so it follows a row that moves group. */
internal sealed interface ChannelsFocus {
    data class Row(
        val id: ChannelId,
    ) : ChannelsFocus

    /** The "Use my collections" switch row at the top of the list. */
    data object Household : ChannelsFocus

    /** The New channel row above the first group. */
    data object New : ChannelsFocus

    data object Reset : ChannelsFocus

    /** "Forget this account's channels", the last line, after Reset. */
    data object Forget : ChannelsFocus
}

/** A panel, the reset question or the properties sheet is open over the list: the keys are theirs. */
internal val ChannelsUi.dialogOpen: Boolean get() = dialogShown(panel, confirmingReset, about)

/** The same question on the model, for code that has no [ChannelsUi] yet. */
internal val ChannelsModel.dialogOpen: Boolean get() = dialogShown(panel, confirmingReset, about)

private fun dialogShown(
    panel: ChannelsPanel?,
    confirmingReset: Boolean,
    about: ChannelId?,
): Boolean = panel != null || confirmingReset || about != null

/** What the channel screen draws. */
internal data class ChannelsUi(
    /** On, then Shelf, then Off; in number order inside each, numberless last. */
    val rows: List<ChannelRow>,
    val focus: ChannelsFocus?,
    /** Editable shows changes; Loading shows the list without actions; ReadOnly shows channels_not_editable. */
    val access: LineupAccess,
    /** While a reset runs. */
    val choosing: Boolean,
    val panel: ChannelsPanel?,
    val message: ChannelsMessage?,
    val confirmingReset: Boolean,
    /** Which choice of the open panel (or of the reset question) is focused; see [choicesOf]. */
    val choice: Int = 0,
    /** The number picker's digits while its panel is open. */
    val picker: PickerState? = null,
    /** The first read of why channels have nothing to air has landed (until then Watch is not offered). */
    val reasonsRead: Boolean = false,
    /** The channel builder is showing over the list, opened for this; the screen's keys are the builder's. */
    val builder: BuilderMode? = null,
    /** A New, Copy or Edit press is waiting for the lineup to be known (whether it can be changed). */
    val gettingReady: Boolean = false,
    /** The lineup's "Use my collections" flag: on until the lineup says otherwise. */
    val useMyCollections: Boolean = true,
    /** When a change of that flag starts to apply (the next day start, epoch ms); null until the lineup says. */
    val changesStartAtMs: Long? = null,
    /** The channel whose properties sheet is open over the list; a panel can open over the sheet. */
    val about: ChannelId? = null,
    /** What [about] reads; null while it is being read, which the sheet shows as loading. */
    val properties: ChannelProperties? = null,
    /** The first list of channels has arrived, so a channel missing from [rows] is not just late. */
    val listed: Boolean = false,
    /** Pro is unlocked (#793): when it is not, the choices that reshape the planner's lineup are not offered. */
    val isPro: Boolean = false,
    /** Another custom channel may be made now (#793): when it may not, New and Copy give the limit note. */
    val canAddCustom: Boolean = true,
    /** The channel holding the number an open Swap panel offers to take (#804). */
    val holder: ChannelId? = null,
    /** The purchase screen shows over the list (#99); the keys are the slot's, and Back from it comes back here. */
    val seeingPro: Boolean = false,
    /** The store is available (#99): the Pro note offers the way to buy; off (#1071), it only explains. */
    val proOffered: Boolean = false,
    /** The filler set for all channels, which a channel that follows it airs (#1884). */
    val fillerDefault: FillerChoice = FillerChoice.Off,
    /** A library is chosen for the filler videos (#1884). */
    val fillerLibraryChosen: Boolean = false,
    /** The server's name for the chosen library, once read (#1884). */
    val fillerLibraryName: String? = null,
    /** The channels whose own rules put filler on the air, which a channel following the default airs instead. */
    val rulesFiller: Set<ChannelId> = emptySet(),
) {
    companion object {
        val Empty =
            ChannelsUi(
                rows = emptyList(),
                focus = null,
                access = LineupAccess.Loading,
                choosing = false,
                panel = null,
                message = null,
                confirmingReset = false,
            )
    }
}
