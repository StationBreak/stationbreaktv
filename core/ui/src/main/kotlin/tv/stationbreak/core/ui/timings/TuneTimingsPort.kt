// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

// The Tune timings screen's screen side (#553): plain types that mirror live TV's flip record by name, as the chip's
// do, and the port the app fills from the live channel. core:ui knows no live, playback or domain type. Only numbers
// and fixed names cross it: never a title, an item or channel name, an address, a user or a token.

/** How a channel change ended. [Other] is a name this build does not know, so a newer label never breaks the list. */
enum class FlipOutcome { Playing, Slate, StandIn, Failed, Superseded, Abandoned, Other }

/** How the picture reached the TV: as stored, repackaged by the server, or converted by it. */
enum class FlipRoute { Direct, Stream, Transcode }

/** Why a first try was followed by a second one. */
enum class FlipRetry { SeekMiss, LoadFailed }

/**
 * One channel change. The times run from the viewer's last key press; null is a time that is not known (a change that
 * never reached a picture has none), and never a negative number.
 */
data class FlipTiming(
    val firstFrameMs: Long?,
    val playingMs: Long?,
    val outcome: FlipOutcome,
    val route: FlipRoute?,
    val retry: FlipRetry?,
)

/** What the Tune timings screen reads: the recent changes of the live channel now running. */
fun interface TuneTimingsPort {
    /** The recent changes, the oldest first as the log keeps them; empty before the first one. */
    fun recent(): List<FlipTiming>

    companion object {
        /** A port with nothing behind it: an empty list. For a test's host. */
        val None: TuneTimingsPort = TuneTimingsPort { emptyList() }
    }
}
