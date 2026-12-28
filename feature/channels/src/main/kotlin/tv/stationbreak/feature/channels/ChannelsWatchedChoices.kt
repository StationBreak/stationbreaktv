// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import tv.stationbreak.core.domain.watched.WatchedPolicy

/** The watched entry that says [policy] is what a channel is on now. */
internal fun watchedChoiceOf(policy: WatchedPolicy): Choice =
    when (policy) {
        WatchedPolicy.Include -> Choice.WatchedInclude
        WatchedPolicy.Skip -> Choice.WatchedSkip
        WatchedPolicy.PreferUnwatched -> Choice.WatchedPrefer
    }

/** The setting a radio row of the watched list gives a channel; null for any other choice. */
internal fun Choice.watchedPolicy(): WatchedPolicy? =
    when (this) {
        Choice.WatchedInclude -> WatchedPolicy.Include
        Choice.WatchedSkip -> WatchedPolicy.Skip
        Choice.WatchedPrefer -> WatchedPolicy.PreferUnwatched
        else -> null
    }

/** The watched list's radio rows (#95), in the order they are listed. */
internal val WATCHED_OPTIONS = listOf(Choice.WatchedInclude, Choice.WatchedSkip, Choice.WatchedPrefer)

internal val WATCHED_CHOICES = setOf(Choice.Watched) + WATCHED_OPTIONS

/** Where the focus starts in the watched list: on the entry [row] is on now. */
internal fun watchedStart(row: ChannelRow?): Int =
    WATCHED_OPTIONS.indexOf(watchedChoiceOf(row?.watched ?: WatchedPolicy.Include)).coerceAtLeast(0)
