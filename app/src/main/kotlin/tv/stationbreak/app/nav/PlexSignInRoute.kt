// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.nav

import kotlinx.serialization.Serializable

/** "Sign in with Plex", opened from the server screen. [firstRun] is the same flag as on [ServerRoute]. */
@Serializable
data class PlexSignInRoute(
    val firstRun: Boolean = false,
)
