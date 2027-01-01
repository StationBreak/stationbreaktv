// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import androidx.compose.ui.graphics.ImageBitmap
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.ui.chip.ChipSubject

/**
 * How many channel rows the guide shows at once; [GuideState.Ready.firstVisibleRow] is the row at the top of the
 * window, which keeps the focused row in the middle slot. Five 40 dp rows (1 dp apart) share a 204 dp band, which
 * with the clock strip and the hint row fits the 5% safe area of a 960 x 540 dp screen under the details panel and
 * the picture corner (#657). The screen draws exactly this many.
 */
internal const val GUIDE_VISIBLE_ROWS = 5

/** How many rows the window shows of [count]: all of them when there are fewer than [GUIDE_VISIBLE_ROWS]. */
internal fun rowsShown(count: Int): Int = minOf(count, GUIDE_VISIBLE_ROWS)

/**
 * The row at [slot] (0 until [GUIDE_VISIBLE_ROWS]) of the window that starts at [first]. The window wraps like a slot
 * reel: after the last row comes the first again, so the focused row stays in the middle slot with no blank ones. A
 * lineup of fewer rows than the window does not wrap (its rows would repeat), and [first] is 0.
 */
internal fun windowRow(
    first: Int,
    slot: Int,
    count: Int,
): Int = if (count >= GUIDE_VISIBLE_ROWS) (first + slot).mod(count) else first + slot

/** What the guide's grid shows. The focus travels with it in a [GuideSnapshot]; the panel and the overlay are apart. */
internal sealed interface GuideState {
    /** The guide is not open. */
    data object Closed : GuideState

    /** Open, and waiting for the first days of the schedule to be built. */
    data object Loading : GuideState

    /** Open, and there is nothing to show: nobody signed in, or no channel has anything on. */
    data object Empty : GuideState

    /**
     * The grid. [viewportStartMs] is the left edge of the visible time range, [firstVisibleRow] the first row shown
     * and [nowMs] the time of the "now" line; all in the same units as [GuideModel] (milliseconds since 1970).
     */
    data class Ready(
        val model: GuideModel,
        val viewportStartMs: Long,
        val firstVisibleRow: Int,
        val nowMs: Long,
    ) : GuideState
}

/**
 * What the grid draws, as one value: the [state] and the [focus] in it, replaced together so they always belong to the
 * same moment. A [focus] always resolves with `indexOf` in the model of a [GuideState.Ready] [state] (the ViewModel
 * checks it as it publishes); it is null when the guide is not showing a grid, or no row has a cell.
 *
 * [menu] is non-null while the menu sheet is open (#756) and names the entry in it that has the focus; null while the
 * focus is on the grid. The [focus] and [onChannel] then keep where the focus was, which closing the sheet returns to,
 * but no cell is drawn focused.
 *
 * [onChannel] is true while the focus is on the channel column (#631): reached by Left from a row's earliest cell, it
 * names the [focus]'s row, whose channel cell is drawn outlined and whose cell is not drawn focused. Right returns to
 * that cell. Under an open [menu] it is kept, but the channel cell is not drawn outlined.
 *
 * [menuByBack] says how the open [menu] sheet was opened: by Back (true), where Back again leaves live TV as Back from
 * the menu row always did, or by the Menu key (false), where Back closes it. False while there is no sheet.
 *
 * [noLibraries] is true while the stored library selection is gone (spec 26): no grid is shown then, the focus is on
 * the menu row and no programme is shown. The one place the guide reads that from: a screen draws from this flag only.
 * [filling] is true while the account's first library sync runs: an empty guide says it is loading then (#1699).
 */
internal data class GuideSnapshot(
    val state: GuideState,
    val focus: GuideFocus?,
    val menu: GuideMenuEntry? = null,
    val onChannel: Boolean = false,
    val noLibraries: Boolean = false,
    val menuByBack: Boolean = false,
    val filling: Boolean = false,
) {
    companion object {
        /** The guide closed: nothing shown, nothing focused. */
        val Closed = GuideSnapshot(GuideState.Closed, null)
    }
}

/** The entries of the menu sheet (#756), top to bottom. */
internal enum class GuideMenuEntry {
    /** Opens the On Demand browse (#1920), or the Pro screen without Pro. In the sheet only while offered. */
    OnDemand,

    /**
     * "About <channel name>": opens the properties sheet of the channel the focus was on, as OK on the channel column
     * does. In the sheet only while there is a grid and a focused row ([aboutRow]); the sheet never opens on it.
     */
    About,

    /**
     * "Hide or move <title>": opens the hide and age-gate chip (#991) for the focused program. In the sheet only while
     * the focus is on a program of the grid ([titleCell]); the sheet never opens on it.
     */
    Title,

    /** Opens channel management. */
    Channels,

    /** Opens the guide's Dark and Light choice. Channels and Exit are unchanged. */
    Settings,

    /** Leaves live TV, as Back does from the menu row. */
    Exit,
    ;

    /** Whether this entry opens something that edits the lineup, which Kids Mode (#789) keeps shut. */
    val editsLineup: Boolean get() = this == About || this == Title || this == Channels
}

/**
 * A [cell] on its channel and what the server says about its item: what the details panel shows for the focused cell.
 * [loading] is true while the details are on their way; if they never come, [item] stays null and [loading] goes
 * false. [logo] is the item's logo once it is in hand in time to replace the text title (the viewer is never shown a
 * swap later than that), else null.
 */
internal data class CellDetails(
    val cell: GuideCell,
    val channelNumber: Int,
    val channelName: String,
    val item: ItemDetails?,
    val loading: Boolean,
    val logo: ImageBitmap? = null,
    /** The cell's channel, so the panel can say when it is the one playing; null where nothing needs it. */
    val channel: ChannelId? = null,
)

/** One-off things the guide asks of its screen. */
internal sealed interface GuideEvent {
    /** Select on the cell on air now: close the guide and tune [channel]. */
    data class Tune(
        val channel: ChannelId,
    ) : GuideEvent

    /** OK on a later or aired program, or Hold OK on the one on air (SPEC Q21): the guide asks what to do. */
    data class OpenProgramme(
        val request: ProgrammeRequest,
    ) : GuideEvent

    /** Select on the Channels entry: the guide shows channel management over itself. */
    data object OpenChannels : GuideEvent

    /** Select on the Settings entry: the guide shows its Dark and Light choice. */
    data object OpenSettings : GuideEvent

    /** The menu's On Demand row (#1920): the browse for a Pro viewer, else the Pro screen. */
    data object OpenOnDemand : GuideEvent

    /** Select on the Exit entry: leave live TV, the way Back from the menu row does. */
    data object Exit : GuideEvent

    /** Select on the channel column (#631): the guide shows the properties sheet of [channel] over itself. */
    data class OpenChannelProperties(
        val channel: ChannelId,
    ) : GuideEvent

    /** Select on the Title entry (#991): the guide shows the chip for [subject] over itself. */
    data class OpenTitleChip(
        val subject: ChipSubject,
    ) : GuideEvent
}
