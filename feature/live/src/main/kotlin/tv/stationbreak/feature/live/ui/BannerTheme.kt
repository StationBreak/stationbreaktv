// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.jadeRim
import tv.stationbreak.core.ui.mark.ChannelMark
import tv.stationbreak.core.ui.mark.LocalMarkCache
import tv.stationbreak.core.ui.mark.MarkCaches
import tv.stationbreak.core.ui.mark.MarkVariant
import tv.stationbreak.core.ui.mark.markInitialsOf
import tv.stationbreak.core.ui.setLook

/** The chrome's corner radius (SPEC §4.5 `bannerRadius`): 11 dp, on the banner, the flip bar, the strip and buttons. */
internal val ChromeRadius = 11.dp
internal val ChromeShape = RoundedCornerShape(ChromeRadius)
private val ChromeRim = 1.25.dp

private const val SURFACE_ALPHA = 0.92f

/**
 * The live chrome over video always uses the set's night tokens, whatever the guide's own theme is: it sits over a
 * picture, where light chrome glares (SPEC §4.5). The guide's role names are laid over [SetColors.Night].
 */
@Composable
internal fun ChromeTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalSetColors provides SetColors.Night,
        LocalGuideColors provides NightLook,
        content = content,
    )
}

private val NightLook = setLook(SetColors.Night, GuideColors.Dark)

/** The banner's surface: `panel` at 92%, a 2.5 px jadeite rim and an 11 dp radius, with its content inside the rim. */
internal fun Modifier.chromeSurface(
    colors: GuideColors,
    fill: Color = colors.card,
    alpha: Float = SURFACE_ALPHA,
): Modifier =
    this
        .clip(ChromeShape)
        .background(fill.copy(alpha = alpha))
        .jadeRim(ChromeRim, ChromeRadius)

/**
 * The channel's mark: its logo if it has one (found by [recipeKey], decoded off the main thread by the process-wide
 * cache the guide shares), else its initials.
 */
@Composable
internal fun ChannelMarkBox(
    recipeKey: String?,
    channelName: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val cache = remember(context, density) { MarkCaches.get(context, density) }
    LaunchedEffect(cache, recipeKey) { recipeKey?.let { cache.request(listOf(it), MarkVariant.Colour) } }
    val initials = remember(channelName) { markInitialsOf(channelName) }
    CompositionLocalProvider(LocalMarkCache provides cache) {
        Box(Modifier.testTag(LiveTags.BANNER_MARK)) { ChannelMark(recipeKey, initials, modifier) }
    }
}
