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

/** What Select on a channel's watched row gives next: air played titles, skip them, prefer unwatched ones. */
internal fun WatchedPolicy.nextWatched(): WatchedPolicy =
    when (this) {
        WatchedPolicy.Include -> WatchedPolicy.Skip
        WatchedPolicy.Skip -> WatchedPolicy.PreferUnwatched
        WatchedPolicy.PreferUnwatched -> WatchedPolicy.Include
    }

internal val WATCHED_CHOICES = setOf(Choice.WatchedInclude, Choice.WatchedSkip, Choice.WatchedPrefer)
