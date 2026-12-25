// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder

import tv.stationbreak.core.domain.TitleKind
import tv.stationbreak.core.domain.lineup.builder.ChannelDraft
import tv.stationbreak.core.domain.lineup.builder.DraftProblem
import tv.stationbreak.core.domain.lineup.builder.PreviewItem
import tv.stationbreak.core.domain.lineup.builder.SkippedPick
import tv.stationbreak.core.model.ChannelId

/** The three pages of building a channel. */
internal enum class BuilderStep { Sources, Play, Name }

/** The lists a source is picked from. */
internal enum class SourceKindTab { Libraries, Collections, Tags, Genres, Pick }

/** What the builder was opened for. */
internal sealed interface BuilderMode {
    data object New : BuilderMode

    /** A new channel started from the built-in channel [from]. */
    data class Copy(
        val from: ChannelId,
    ) : BuilderMode

    /** The custom channel [id], changed in place. */
    data class Edit(
        val id: ChannelId,
    ) : BuilderMode
}

internal enum class NarrowRowKind { Genres, Years, Runtime, Only, Rating, LeaveOut }

internal enum class PlayRowKind { Order, SeriesCap, FilmCap, Family, Cap, Filler, Kept }

/** The rows of the Name page; an edit's page ends in Done, a new channel's in Save and watch. */
internal enum class NameRowKind { Name, Number, Save, Done }

/** The rows of the edit sheet, in the order they are listed. */
internal enum class SheetRow {
    Name,
    Sources,
    NarrowDown,
    PlayOrder,
    SeriesCap,
    FilmCap,
    Family,
    Cap,
    Filler,
    Number,
    Kept,
    Preview,
    Save,
    Reshuffle,
    Delete,
}

/** Where the D-pad is, by identity (a value, as ChannelsFocus is). */
internal sealed interface BuilderFocus {
    data class Tab(
        val tab: SourceKindTab,
    ) : BuilderFocus

    data class Entry(
        val key: String,
    ) : BuilderFocus

    data object Narrow : BuilderFocus

    data class NarrowRow(
        val row: NarrowRowKind,
    ) : BuilderFocus

    data object Next : BuilderFocus

    data object Search : BuilderFocus

    data class PlayRow(
        val row: PlayRowKind,
    ) : BuilderFocus

    data class NameRow(
        val row: NameRowKind,
    ) : BuilderFocus

    data class Sheet(
        val row: SheetRow,
    ) : BuilderFocus

    /** Inside a confirm. */
    data class Choice(
        val index: Int,
    ) : BuilderFocus
}

/** One row of a picker; [title] is set for a title search's result, to tell two of the same name apart. */
internal data class PickerRow(
    val key: String,
    val label: String,
    val ticked: Boolean,
    val title: FoundTitle? = null,
)

/** What a found title is; [year] is null when the library has none. */
internal data class FoundTitle(
    val kind: TitleKind,
    val year: Int?,
)

/** What a picker shows: Loading, Empty (nothing synced), Unavailable (the read failed) or the entries and ticks. */
internal sealed interface PickerView {
    data object Loading : PickerView

    data object Empty : PickerView

    data object Unavailable : PickerView

    /** A title search that ran and matched nothing. */
    data object NoMatches : PickerView

    data class Entries(
        val rows: List<PickerRow>,
    ) : PickerView
}

/** The "Only include" rows' own state: the genres to tick and where the cursor is, and whether ticks leave out. */
internal data class NarrowView(
    val genres: PickerView,
    val genreCursor: Int,
    val leavingOut: Boolean,
)

internal sealed interface PreviewView {
    data object Working : PreviewView

    data class Ready(
        val next: List<PreviewItem>,
        val itemCount: Int,
        val minutes: Long,
        val skipped: List<SkippedPick>,
    ) : PreviewView

    data class NothingFits(
        val skipped: List<SkippedPick>,
    ) : PreviewView

    /** The preview could not be worked out; saving still works. */
    data object Unavailable : PreviewView
}

/** A question over the builder; its choices are the action, then the keep (focus [BuilderFocus.Choice]). */
internal sealed interface BuilderConfirm {
    data object Leave : BuilderConfirm

    data object KidsOff : BuilderConfirm

    data class Delete(
        val name: String,
    ) : BuilderConfirm

    /**
     * A Pro line ([message] is [BuilderMessage.NeedsPro] or [BuilderMessage.CustomLimit]) shown with a way on, only
     * where the store is available (#1146). Its choices are See Pro, then OK; it opens on See Pro, and Back is OK.
     */
    data class Pro(
        val message: BuilderMessage,
    ) : BuilderConfirm
}

/** A line the screen shows after something did not happen. An invalid draft is [BuilderUi.problem], not a message. */
internal enum class BuilderMessage {
    KidsBandFull,
    KidsBand,

    /** The band of a Kids or Teens channel (#1152): no number is free in it, or the number picked is outside it. */
    KidsTierBandFull,
    TeensTierBandFull,
    KidsTierBand,
    TeensTierBand,

    /** The number is below the lowest band the channel may use (#1097): Family, Teen or Adult numbers and up. */
    NeedsFamily,
    NeedsTeen,
    NeedsGeneral,
    NoFreeNumber,
    OutOfRange,
    LastOn,

    /** The number is held by another channel (the builder never trades): pick another. */
    NumberTaken,
    SaveFailed,
    Failed,
    NotEditable,
    NotCustomisable,

    /** The channel is not one the viewer built, so it can't be edited, deleted or reshuffled. */
    NotChangeable,

    /** The channel does not play in a shuffle, so a new seed would change nothing. */
    NotShuffle,
    NotFound,
    OpenFailed,

    /** Not a failure: a Reshuffle saved its new seed. */
    Reshuffled,

    /** Free holds a few custom channels and they are all made (#793). */
    CustomLimit,

    /** Part of Pro: a free viewer may not copy adult content (#984) or change a locked custom channel. */
    NeedsPro,
}

/** One-shot effects, collected by the destination (as the guide's event channel is). */
internal sealed interface BuilderEvent {
    data class Saved(
        val id: ChannelId,
        val andWatch: Boolean,
    ) : BuilderEvent

    data object Closed : BuilderEvent

    /** Select on See Pro (#1146): the host shows the purchase screen over the builder, which does not end. */
    data object SeePro : BuilderEvent
}

/** What the builder screens draw. */
@Suppress("LongParameterList") // The screens' state, one for one.
internal data class BuilderUi(
    val mode: BuilderMode,
    val step: BuilderStep,
    val draft: ChannelDraft,
    val tab: SourceKindTab,
    val entries: PickerView,
    val searchText: String,
    val focus: BuilderFocus?,
    val preview: PreviewView,
    /** The pool's size for the bar on the Sources page; null while it is worked out or cannot be. */
    val barCount: Int?,
    /**
     * The sheet's rows in order: caps hidden for In order, Kept while a kept setting is in force, Reshuffle only
     * for Shuffle with no unsaved changes.
     */
    val sheetRows: List<SheetRow>,
    val confirm: BuilderConfirm?,
    val message: BuilderMessage?,
    val saving: Boolean,
    val dirty: Boolean,
    val nextEnabled: Boolean,
    /** Opening found the channel (a failed open leaves this false, with a message). */
    val ready: Boolean = false,
    /** An edit shows the sheet; its rows open the pages and Back returns to it. */
    val onSheet: Boolean = false,
    /** A page opened from an edit's sheet: its one action is Done, back to the sheet; it never writes. */
    val donePage: Boolean = false,
    /** Why the draft cannot be saved yet, or null. */
    val problem: DraftProblem? = null,
    /** The narrow-down rows while they are open. */
    val narrow: NarrowView? = null,
    /** The name of the channel that holds the draft's number, when a new channel found it taken. */
    val numberHolder: String? = null,
    /** A new channel was made; the builder takes no more saves until it is opened again. */
    val saved: Boolean = false,
    /** The step the shown [problem] belongs to, so a Save refused on another page can say where to fix it. */
    val problemStep: BuilderStep? = null,
    /** The name the draft was opened with (blank for a new channel): what heads the sheet while the name is cleared. */
    val storedName: String = "",
)
