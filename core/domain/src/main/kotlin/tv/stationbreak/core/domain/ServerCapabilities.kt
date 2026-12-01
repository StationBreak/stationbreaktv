// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

/** What a [MediaServer] supports beyond the common core. [quickConnect]: it can sign in by Quick Connect. */
data class ServerCapabilities(
    val quickConnect: Boolean,
)
