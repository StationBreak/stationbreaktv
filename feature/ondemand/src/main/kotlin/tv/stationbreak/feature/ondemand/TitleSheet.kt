// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.UserItemState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** What the server says the viewer has done with a title. */
internal enum class WatchKind { Unwatched, InProgress, Watched }

/**
 * A title's watch state (SPEC Q22): [position] into it when [kind] is in progress, and [minutesLeft] when the runtime
 * is known; [fraction] of it gone, 0 to 1, for the progress bar.
 */
internal data class WatchStatus(
    val kind: WatchKind,
    val position: Duration = Duration.ZERO,
    val minutesLeft: Int? = null,
    val fraction: Float = 0f,
)

/** A resume point this close to either end counts as not started or finished (SPEC Q22). */
private val EDGE = 2.minutes

/**
 * The state of a title of [runtime] from the server's [state]: played, or within [EDGE] of the end, is watched; under
 * [EDGE] in, or nothing known, is unwatched; anything between is in progress.
 */
internal fun watchStatus(
    state: UserItemState?,
    runtime: Duration?,
): WatchStatus {
    val position = state?.position ?: Duration.ZERO
    val finished = runtime != null && runtime > Duration.ZERO && position >= runtime - EDGE
    return when {
        state == null -> {
            WatchStatus(WatchKind.Unwatched)
        }

        state.played || finished -> {
            WatchStatus(WatchKind.Watched)
        }

        position < EDGE -> {
            WatchStatus(WatchKind.Unwatched)
        }

        runtime == null || runtime <= Duration.ZERO -> {
            WatchStatus(WatchKind.InProgress, position)
        }

        else -> {
            val left = (runtime - position).inWholeSeconds
            WatchStatus(
                WatchKind.InProgress,
                position,
                ((left + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt(),
                (position / runtime).toFloat().coerceIn(0f, 1f),
            )
        }
    }
}

private const val SECONDS_PER_MINUTE = 60L

/**
 * The sheet a card opens (SPEC Q22): [card]'s title with what the server told of it ([details], null when it could not
 * say) and the viewer's [status]. [channel] is the channel row it was opened from, or the first that carries it
 * when opened from Recently added (null for none).
 */
internal data class TitleSheet(
    val card: OnDemandCard,
    val channel: OnDemandRow.OfChannel?,
    val details: ItemDetails?,
    val status: WatchStatus,
)
