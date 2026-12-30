// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.playback.SubtitleChoice

/** What the viewer asks of the live channel (spec 15, F1.4). The screen sends these; [LiveChannel.run] follows them. */
sealed interface LiveCommand {
    /**
     * Move the channel number one step; the stop is what tunes. One per key-down, auto-repeat included: a [repeat] (a
     * key held down) steps only at the held-key rate (`LiveTimings.flipRepeatDelay` and `flipRepeatEvery`, #430),
     * paced by [atMs], the key event's time (`KeyEvent.getEventTime`, uptime), or the clock when there is none. While
     * the key is down nothing is tuned: the commit waits for [FlipReleased] (#430).
     */
    data class Flip(
        val direction: FlipDirection,
        val repeat: Boolean = false,
        val atMs: Long? = null,
    ) : LiveCommand

    /**
     * The Up or Down key of the last [Flip] came up: the channel is tuned at the later of the last down or repeat plus
     * the settle, and now (R55). A release that never arrives is covered by
     * `LiveTimings.flipReleaseFallback` after the last down or repeat.
     */
    data object FlipReleased : LiveCommand

    /** The Menu key: back to the channel before this one, at once. Pressed again, it toggles back. */
    data object Previous : LiveCommand

    /**
     * Select on a program on now in the guide (spec 17): tune [channel] at once, through the same commit as a flip, so
     * Menu, the look-ahead and reporting follow as they do for one. A newer press than any still waiting.
     * [fromChannels]: it was Watch on the channels screen, which the tune line says.
     */
    data class Tune(
        val channel: ChannelId,
        val fromChannels: Boolean = false,
    ) : LiveCommand

    /**
     * Select with no banner, or the Info key with none: shows the actions banner (Info, Last) for the program on, and
     * keeps it up while it is pressed again. Does nothing unless the picture plays.
     */
    data object ShowBanner : LiveCommand

    /** Opens the program info overlay when a banner shows; with none, shows the actions banner like [ShowBanner]. */
    data object ShowInfo : LiveCommand

    /** Back: closes the info overlay (the actions banner comes back), else the actions banner; else nothing. */
    data object DismissOverlay : LiveCommand

    /** The guide opened: a program info overlay, open or still asked for ahead of it, is closed under it (#422). */
    data object CloseInfo : LiveCommand

    /** Opens the [kind] picker over the actions banner's chips (the chip, or the remote's Captions / Audio key). */
    data class OpenPicker(
        val kind: PickerKind,
    ) : LiveCommand

    /** The viewer chose a row of an open picker: the picker closes and the choice is made (design doc B2.7). */
    data class Choose(
        val selection: TrackSelection,
    ) : LiveCommand

    /** Play/Pause: pauses a playing picture, plays a paused one (spec 20). */
    data object PlayPause : LiveCommand

    /** Play (a remote with separate keys): plays a paused picture. */
    data object Play : LiveCommand

    /** Pause (a remote with separate keys): pauses a playing picture. */
    data object Pause : LiveCommand

    /**
     * Left or right: step the picture back or ahead (spec 20). A [repeat] is a key held down, paced by [atMs], the key
     * event's time, or the clock when there is none, as for [Flip].
     */
    data class Seek(
        val direction: SeekDirection,
        val repeat: Boolean = false,
        val atMs: Long? = null,
    ) : LiveCommand

    /** The Left or Right key of the last [Seek] came up. */
    data object SeekReleased : LiveCommand

    /** Back to live from behind (spec 20). */
    data object GoLive : LiveCommand

    /**
     * Start over (#1922): one press seeks the item on back to its start, the block's in-point, as Back steps do when
     * pressed until they stop there. The viewer is then behind live as after a rewind by hand. Nothing on a play that
     * cannot seek. Free: no Pro gate.
     */
    data object StartOver : LiveCommand
}

/**
 * What the viewer picked in a picker: the audio track by its server [Audio.index], what to do about subtitles, or
 * another [Version] of the item by the server's id for it.
 */
sealed interface TrackSelection {
    data class Audio(
        val index: Int,
    ) : TrackSelection

    /** [SubtitleChoice.Default] hands the decision back to the server (and forgets the viewer's subtitle choice). */
    data class Subtitles(
        val choice: SubtitleChoice,
    ) : TrackSelection

    /** Another version of the item (#630). Its tracks are chosen again by the carried preferences, not kept. */
    data class Version(
        val source: MediaSourceId,
    ) : TrackSelection
}
