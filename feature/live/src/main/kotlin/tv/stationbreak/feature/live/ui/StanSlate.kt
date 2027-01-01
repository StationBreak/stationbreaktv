// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import tv.stationbreak.core.ui.slateScreen
import tv.stationbreak.core.ui.stan.StanScene
import tv.stationbreak.core.ui.stan.StanStageLayout
import tv.stationbreak.core.ui.stan.StanStageScope
import tv.stationbreak.core.ui.stan.rememberStanRenderer

/**
 * Stan's stage for [scene] with [copy] laid over it: on the slate's backdrop in screen coordinates (the tube crops him)
 * when [full], else filling the guide's corner. [copy] is given the count of lit standby blocks.
 */
@Composable
internal fun StanSlate(
    scene: StanScene,
    tag: String,
    full: Boolean,
    modifier: Modifier = Modifier,
    copy: @Composable StanStageScope.(State<Int?>) -> Unit,
) {
    val frame = rememberSceneFrame(scene)
    val renderer = LocalStanRenderer.current ?: rememberStanRenderer(StanInk)
    // Only a change of count reaches the art's layer: the tick does not.
    val lit = remember(frame) { derivedStateOf { frame.value.blocks } }
    val place = if (full) Modifier.slateScreen() else Modifier.fillMaxSize()
    Box(place.testTag(tag).then(modifier)) {
        StanStageLayout(
            frame,
            Modifier.fillMaxSize().graphicsLayer().testTag(LiveTags.STAN_STAGE),
            StanInk,
            renderer,
            withGround = !full,
        ) { copy(lit) }
    }
}
