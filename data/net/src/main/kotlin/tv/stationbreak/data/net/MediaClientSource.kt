// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import okhttp3.Call
import tv.stationbreak.core.model.Session

/**
 * What an adapter offers the player: an OkHttp call factory for its media requests (playlists, segments, subtitles)
 * that adds that adapter's credential itself. [currentSession] is asked for every request. The adapter must send no
 * credential to any server but the session's own, and none at all when it returns `null`.
 */
fun interface MediaClientSource {
    fun mediaCallFactory(currentSession: () -> Session?): Call.Factory
}
