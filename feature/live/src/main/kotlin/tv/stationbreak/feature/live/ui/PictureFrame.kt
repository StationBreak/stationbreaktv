// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import tv.stationbreak.core.ui.rememberCrtStore
import tv.stationbreak.core.ui.rememberFourByThreeStore

/**
 * The window the picture sits in on the screen (#92). [Full] is the whole box it is given, as the live screen has
 * always drawn it. [FourByThree] is a 4:3 window centred in that box, as on a tube set, with the picture fitted
 * inside it: a wider picture is letterboxed within the window, and a 4:3 one fills it. [shape] is the window's
 * width over its height, or null for the whole box.
 */
enum class PictureFrame(
    val shape: Float?,
) {
    Full(null),
    FourByThree(FOUR_BY_THREE),
}

private const val FOUR_BY_THREE = 4f / 3f

// The viewer's CRT choice (#92), made in the guide's Settings. A Pro look: off without Pro, whatever was chosen.
@Composable
internal fun rememberCrt(unlocked: StateFlow<Boolean>): Boolean {
    val crt by rememberCrtStore().enabled.collectAsStateWithLifecycle()
    val pro by unlocked.collectAsStateWithLifecycle()
    return crt && pro
}

// The viewer's 4:3 choice (#92), made in the guide's Settings.
@Composable
internal fun rememberPictureFrame(): PictureFrame {
    val fourByThree by rememberFourByThreeStore().enabled.collectAsStateWithLifecycle()
    return if (fourByThree) PictureFrame.FourByThree else PictureFrame.Full
}
