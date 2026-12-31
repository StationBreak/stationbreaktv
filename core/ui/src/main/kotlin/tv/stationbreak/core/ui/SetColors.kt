// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * The palette of "The set" redesign (docs/design/the-set-r8/SPEC.md §2.1), night or day. It sits beside the legacy
 * [GuideColors] and screens move over one at a time, so a screen never mixes this amber focus with the legacy one.
 * [focusAmber] is for focus only.
 */
@Suppress("LongParameterList") // One field per colour role in the spec's table.
class SetColors(
    val chassis: Color,
    val panel: Color,
    val panelRaised: Color,
    val seam: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    /** Episode codes in guide cells and later start times. */
    val textMuted72: Color,
    val focusAmber: Color,
    val focusFill: Color,
    val onAmber: Color,
    val coralPilot: Color,
    val statusAmber: Color,
    val jade: Color,
    val jadeProgress: Color,
    val jadeHighlight: Color,
    val logoBay: Color,
    val tubeGlass: Color,
    /** Setup screens are night only, so these two have the same value in [Day]. */
    val fieldFill: Color,
    val fieldBorder: Color,
    /** The settings panel's vertical gradient, top and bottom (SPEC §3.8). */
    val sheetTop: Color,
    val sheetBottom: Color,
) {
    companion object {
        val Night =
            SetColors(
                chassis = Color(0xFF091411),
                panel = Color(0xFF10221D),
                panelRaised = Color(0xFF152D27),
                seam = Color(0xFF21463C),
                textPrimary = Color(0xFFF4EFE4),
                textSecondary = Color(0xFFC8D5CF),
                textMuted72 = Color(0xFFF4EFE4).copy(alpha = MUTED_ALPHA),
                focusAmber = Color(0xFFFFB838),
                focusFill = Color(0xFFFFB838).copy(alpha = FOCUS_FILL_ALPHA_NIGHT),
                onAmber = Color(0xFF160D02),
                coralPilot = Color(0xFFE8642C),
                statusAmber = Color(0xFFFFB86A),
                jade = Color(0xFF1D9B7B),
                jadeProgress = Color(0xFF2BB592),
                jadeHighlight = Color(0xFF8DF3D8),
                logoBay = Color(0xFF07100E),
                tubeGlass = Color(0xFF040A08),
                fieldFill = Color(0xFF07100E),
                fieldBorder = Color(0xFF2E6A58),
                sheetTop = Color(0xFF122621),
                sheetBottom = Color(0xFF0D1D19),
            )

        val Day =
            SetColors(
                chassis = Color(0xFFD6E5DE),
                panel = Color(0xFFEBF4F0),
                panelRaised = Color(0xFFF4FAF7),
                seam = Color(0xFFB2CEC3),
                textPrimary = Color(0xFF0E1F1B),
                textSecondary = Color(0xFF234038),
                textMuted72 = Color(0xFF0E1F1B).copy(alpha = MUTED_ALPHA),
                focusAmber = Color(0xFFB86A00),
                focusFill = Color(0xFFB86A00).copy(alpha = FOCUS_FILL_ALPHA_DAY),
                onAmber = Color(0xFFFFFFFF),
                coralPilot = Color(0xFFD44D1A),
                statusAmber = Color(0xFFFFB86A),
                jade = Color(0xFF1D9B7B),
                jadeProgress = Color(0xFF17876B),
                jadeHighlight = Color(0xFF17876B),
                logoBay = Color(0xFF0E1D19),
                tubeGlass = Color(0xFF040A08),
                fieldFill = Color(0xFF07100E),
                fieldBorder = Color(0xFF2E6A58),
                sheetTop = Color(0xFFF4FAF7),
                sheetBottom = Color(0xFFEBF4F0),
            )
    }
}

private const val MUTED_ALPHA = 0.72f
private const val FOCUS_FILL_ALPHA_NIGHT = 0.18f
private const val FOCUS_FILL_ALPHA_DAY = 0.16f

/** Night unless a caller provides the viewer's choice. Never the system theme. */
val LocalSetColors = staticCompositionLocalOf { SetColors.Night }

@Composable
fun ProvideSetColors(
    colors: SetColors,
    content: @Composable () -> Unit,
) = CompositionLocalProvider(LocalSetColors provides colors, content = content)

/**
 * The jadeite rim gradient (key caps, time bar, settings header, dial rim, live chrome): 132°, five stops. The same
 * in night and day. Compose has no angle gradient, so this is the 132° line across a box of [width] × [height] px.
 */
fun jadeRimBrush(
    width: Float,
    height: Float,
): Brush {
    val angle = Math.toRadians(RIM_ANGLE_DEGREES)
    // CSS linear-gradient: the line passes through the centre, long enough that the corners take the end stops.
    val dx = Math.sin(angle).toFloat()
    val dy = -Math.cos(angle).toFloat()
    val half = (Math.abs(width * dx) + Math.abs(height * dy)) / 2f
    val cx = width / 2f
    val cy = height / 2f
    return Brush.linearGradient(
        colorStops = JADE_RIM_STOPS,
        start =
            Offset(cx - dx * half, cy - dy * half),
        end =
            Offset(cx + dx * half, cy + dy * half),
    )
}

private const val RIM_ANGLE_DEGREES = 132.0
internal val JADE_RIM_STOPS =
    arrayOf(
        0.00f to Color(0xFF8DF3D8),
        0.18f to Color(0xFF2BB592),
        0.54f to Color(0xFF17876B),
        0.88f to Color(0xFF0C5040),
        1.00f to Color(0xFF073128),
    )
