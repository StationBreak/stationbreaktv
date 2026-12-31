// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import java.util.Date

/**
 * The full-screen slate (SPEC 3.9): the chassis, the large slate [TubeFrame] at `x 80, y 46` px with the viewer's
 * [backdrop] filling its opening, and [content] on top of the backdrop. [signOff] adds the sign-off row under the tube
 * (the splash and the launch check leave it out). [day] picks the day or night tokens; the tube glass stays dark.
 */
@Suppress("LongParameterList") // A scaffold's switches, each defaulted, as Material's Scaffold has.
@Composable
fun SlateScaffold(
    modifier: Modifier = Modifier,
    day: Boolean = false,
    backdrop: SlateBackdrop = SlateBackdrop.JadeGlow,
    signOff: Boolean = true,
    nowMs: () -> Long = System::currentTimeMillis,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = if (day) SetColors.Day else SetColors.Night
    ProvideSetColors(colors) {
        BoxWithConstraints(modifier.fillMaxSize().background(colors.chassis)) {
            CompositionLocalProvider(LocalSlateScreen provides DpSize(maxWidth, maxHeight)) {
                TubeFrame(
                    TubeKind.Slate,
                    day,
                    Modifier.offset(SlateLayout.TubeX, SlateLayout.TubeY).testTag(SlateLayout.TUBE_TAG),
                ) {
                    Image(
                        painter = painterResource(backdrop.image(day)),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    content()
                }
                if (signOff) {
                    val safe = ScreenLayout.safeArea(DpSize(maxWidth, maxHeight), LocalScreenFit.current)
                    SignOffRow(
                        day = day,
                        nowMs = nowMs,
                        modifier =
                            Modifier
                                .offset(safe.left, SlateLayout.SignOffTop)
                                .width(safe.right - safe.left)
                                .height(SlateLayout.SignOffHeight),
                    )
                }
            }
        }
    }
}

/** The saved backdrop, for the slate to draw: Jade glow until the viewer picks another. */
@Composable
fun rememberSlateBackdrop(): SlateBackdrop = rememberSlateBackdropStore().backdrop.collectAsState().value

/** Under the slate tube (SPEC 3.2): the horizontal wordmark on the left, the clock on the right. */
@Composable
fun SignOffRow(
    day: Boolean,
    modifier: Modifier = Modifier,
    nowMs: () -> Long = System::currentTimeMillis,
) {
    Box(modifier.testTag(SlateLayout.SIGN_OFF_TAG)) {
        Image(
            painter = painterResource(wordmarkHorizontal(day)),
            contentDescription = null,
            modifier = Modifier.height(SlateLayout.WordmarkHeight).align(Alignment.CenterStart),
        )
        SlateClock(nowMs, Modifier.align(Alignment.CenterEnd))
    }
}

@DrawableRes
private fun wordmarkHorizontal(day: Boolean): Int =
    if (day) R.drawable.wordmark_horizontal_on_cream_s4b else R.drawable.wordmark_horizontal_on_ink_s4b

private val CLOCK_STYLE =
    TextStyle(
        fontFamily = SetType.Ui,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        fontFeatureSettings = SetType.TABULAR,
        color = Color.Unspecified,
    )

/** The time in the device's own format, redrawn on each minute. */
@Composable
private fun SlateClock(
    nowMs: () -> Long,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    val now by produceState(nowMs()) {
        while (true) {
            value = nowMs()
            delay(MINUTE_MS - value % MINUTE_MS)
        }
    }
    Text(
        text = format.format(Date(now)),
        style = CLOCK_STYLE,
        color = LocalSetColors.current.textPrimary,
        modifier = modifier.testTag(SlateLayout.CLOCK_TAG),
    )
}

private const val MINUTE_MS = 60_000L
