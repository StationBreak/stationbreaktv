// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** Where the parts of a slate sit, in dp (SPEC 3.9: design px at 1920 x 1080, half again). */
object SlateLayout {
    val TubeX = 40.dp
    val TubeY = 23.dp
    val SignOffTop = 485.dp
    val SignOffHeight = 31.dp
    val WordmarkHeight = 30.dp

    /** The slate tube's opening, in dp: what a card drawn without the tube (the guide's filler) is laid out at. */
    val OpeningSize: DpSize =
        TubeKind.Slate.let { tube ->
            val width = (tube.openingWidth / TubeKind.PX_PER_DP).dp
            val height = (tube.openingHeight / TubeKind.PX_PER_DP).dp
            DpSize(width, height)
        }

    private val openingRightPx: Float = TubeKind.Slate.let { it.openingX + it.openingWidth }

    /** How far a slate's text stops short of the opening's right edge, so it never reaches the bezel. */
    val TextInset = 24.dp

    /** Where a slate's text column must end: [TextInset] inside the tube opening's right edge, in screen dp. */
    val TextRight: Dp = TubeX + (openingRightPx / TubeKind.PX_PER_DP).dp - TextInset

    /**
     * The sides of the sign-off row on a [screen] (SPEC Q16): in line with the tube, but never outside the [fit]'s safe
     * inset, so the inset is the larger of [TubeX] and the fit's. Edge gives 40 dp (flush with the tube's sides), Safe
     * its 48. Only the row's sides are returned; its top and height are [SignOffTop] and [SignOffHeight].
     */
    fun signOffSpan(
        screen: DpSize,
        fit: ScreenFit,
    ): DpRect {
        val inset = maxOf(TubeX, ScreenLayout.safeArea(screen, fit).left)
        return DpRect(inset, SignOffTop, screen.width - inset, SignOffTop + SignOffHeight)
    }

    const val TUBE_TAG = "slate-tube"
    const val SIGN_OFF_TAG = "slate-sign-off"
    const val CLOCK_TAG = "slate-clock"
}

/** The whole screen's size while inside a [SlateScaffold], for content that is laid out in screen coordinates. */
val LocalSlateScreen = compositionLocalOf { DpSize(SCREEN_WIDTH_DP.dp, SCREEN_HEIGHT_DP.dp) }

private const val SCREEN_WIDTH_DP = 960
private const val SCREEN_HEIGHT_DP = 540

/**
 * Lays this out over the whole screen, not just the tube's opening: its top-left corner is the screen's. For content
 * placed in screen (or 1920 x 1080 stage) coordinates, which the opening's clip then crops to the tube.
 */
@Composable
fun Modifier.slateScreen(): Modifier {
    val kind = TubeKind.Slate
    val screen = LocalSlateScreen.current
    val x = SlateLayout.TubeX + (kind.boundsX / TubeKind.PX_PER_DP).dp
    val y = SlateLayout.TubeY + (kind.boundsY / TubeKind.PX_PER_DP).dp
    return wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(screen).offset(-x, -y)
}
