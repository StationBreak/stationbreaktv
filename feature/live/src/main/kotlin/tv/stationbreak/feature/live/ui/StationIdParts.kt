// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BandColors
import tv.stationbreak.core.ui.BroadcastColors
import tv.stationbreak.core.ui.guideFigures
import tv.stationbreak.core.ui.guideText

// The 280 by 2 dp rule in the band's colour: it wipes out from the centre, or fades in when motion is reduced.
@Composable
internal fun BandRule(
    band: StationIdBand,
    progress: () -> Float,
    reduced: Boolean,
    traveler: () -> Float = { NO_TRAVELER },
) {
    Box(
        Modifier
            .width(ID_RULE_WIDTH)
            .height(2.dp)
            .graphicsLayer {
                val p = progress()
                if (reduced) alpha = p else scaleX = FastOutSlowInEasing.transform(p)
            }.background(band.color())
            .drawWithContent {
                drawContent()
                val at = traveler()
                if (at >= 0f) {
                    val tail = TRAVELER_DP.dp.toPx()
                    val x = (size.width + tail) * at - tail
                    clipRect {
                        drawRect(
                            Brush.horizontalGradient(listOf(Color.Transparent, BroadcastColors.Cream), x, x + tail),
                            topLeft = Offset(x, 0f),
                            size = Size(tail, size.height),
                        )
                    }
                }
            },
    )
}

// The channel's mark, or its initials when it has no logo, in the same box so the layout never jumps; it comes in with
// the frame's mark progress, growing from a little under full size unless motion is reduced.
@Composable
internal fun IdMark(
    id: StationId,
    frame: () -> IdFrame,
    reduced: Boolean,
) {
    ChannelMarkBox(
        id.markKey,
        id.channelName,
        Modifier.size(MARK_WIDTH, MARK_HEIGHT).staged(from = if (reduced) 1f else MARK_FROM_SCALE) { frame().mark },
    )
}

@Composable
internal fun Title(
    text: String,
    sp: Int = TITLE_SP,
) {
    Text(
        text,
        style = guideText(sp.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
        textAlign = TextAlign.Center,
        maxLines = 2,
    )
}

private const val MARK_FROM_SCALE = 0.96f
private const val TRAVELER_DP = 60
private const val DOT_ALPHA_LOW = 0.75f
private const val DOT_SCALE_LOW = 0.94f
private const val DOT_SCALE_HIGH = 1.06f
private val MARK_WIDTH = 120.dp
private val MARK_HEIGHT = 67.dp

internal fun timeStyle(): TextStyle = guideFigures(TIME_SP.sp, FontWeight.Medium).copy(color = BroadcastColors.Ground)

@Composable
internal fun Dot(
    on: Boolean,
    pulse: () -> Float = { 1f },
) {
    Box(
        Modifier
            .size(DOT_SIZE)
            .graphicsLayer {
                val p = pulse()
                alpha = DOT_ALPHA_LOW + (1f - DOT_ALPHA_LOW) * p
                val scale = DOT_SCALE_LOW + (DOT_SCALE_HIGH - DOT_SCALE_LOW) * p
                scaleX = scale
                scaleY = scale
            }.background(if (on) BroadcastColors.Accent else Color.Transparent, CircleShape),
    )
}

// A part that comes in: its opacity follows [progress], rising [rise] dp into place and growing from [from] to full.
internal fun Modifier.staged(
    rise: Float = 0f,
    from: Float = 1f,
    progress: () -> Float,
): Modifier =
    graphicsLayer {
        val p = progress()
        alpha = p
        translationY = (1f - p) * rise * density
        val scale = from + (1f - from) * p
        scaleX = scale
        scaleY = scale
    }

internal fun StationIdBand.color(): Color =
    when (this) {
        StationIdBand.Tots -> BandColors.Dark.tots
        StationIdBand.Kids -> BandColors.Dark.kids
        StationIdBand.Teens -> BandColors.Dark.teens
        StationIdBand.Adults -> BandColors.Dark.adults
    }
