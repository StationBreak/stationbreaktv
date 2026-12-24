// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.rememberCrtStore
import tv.stationbreak.core.ui.rememberFourByThreeChannelStore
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

/** The CRT look is a Pro look (#92): drawn only when the viewer chose it and Pro is unlocked. */
internal fun crtShown(
    chosen: Boolean,
    pro: Boolean,
): Boolean = chosen && pro

/**
 * The 4:3 frame is a Pro look (#92): used only when Pro is unlocked, and then when the viewer chose it for the whole
 * TV ([chosen]) or for the playing channel ([channelChosen]); otherwise [PictureFrame.Full].
 */
internal fun pictureFrameOf(
    chosen: Boolean,
    channelChosen: Boolean,
    pro: Boolean,
): PictureFrame = if ((chosen || channelChosen) && pro) PictureFrame.FourByThree else PictureFrame.Full

// The viewer's CRT choice, made in the guide's Settings; off without Pro, whatever was chosen.
@Composable
internal fun rememberCrt(unlocked: StateFlow<Boolean>): Boolean {
    val crt by rememberCrtStore().enabled.collectAsStateWithLifecycle()
    val pro by unlocked.collectAsStateWithLifecycle()
    return crtShown(crt, pro)
}

// The viewer's 4:3 choice, made in the guide's Settings for the TV or on the channels screen for one channel; the full
// frame without Pro, whatever was chosen.
@Composable
internal fun rememberPictureFrame(
    unlocked: StateFlow<Boolean>,
    playing: StateFlow<ChannelId?>,
): PictureFrame {
    val fourByThree by rememberFourByThreeStore().enabled.collectAsStateWithLifecycle()
    val marked by rememberFourByThreeChannelStore().channels.collectAsStateWithLifecycle()
    val channel by playing.collectAsStateWithLifecycle()
    val pro by unlocked.collectAsStateWithLifecycle()
    return pictureFrameOf(fourByThree, channel?.value?.let { it in marked } == true, pro)
}
