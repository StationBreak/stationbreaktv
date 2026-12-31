// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.guideText

/**
 * What the guide itself (its panels, grid and channel column) is painted from: the colours of "The set"
 * ([SetColors]) laid into [GuideColors]' roles, so the guide's code keeps its role names while it moves over. Sheets,
 * menus and overlays that [ProvideGuideColors][tv.stationbreak.core.ui.ProvideGuideColors] also serves read
 * the legacy palette, and keep the look they have until their own redesign PR. Goes when the guide reads [SetColors]
 * directly.
 */
internal val LocalGuideLook = staticCompositionLocalOf { GuideTheme.Dark.look }

/** Plus Jakarta Sans for the guide's UI text. Under [TypeScale.Min] it weighs at least 500 (SPEC §2.2). */
internal fun uiText(
    size: TextUnit,
    weight: FontWeight,
): TextStyle =
    guideText(size, if (size < TypeScale.Min) maxOf(weight, FontWeight.Medium) else weight)
        .copy(fontFamily = SetType.Ui)

/** [uiText] with tabular figures, for clocks, times and numbers (SPEC §2.2). */
internal fun figureText(
    size: TextUnit,
    weight: FontWeight,
): TextStyle = uiText(size, weight).copy(fontFeatureSettings = SetType.TABULAR)

/** Jost for titles. */
internal fun titleText(
    size: TextUnit,
    weight: FontWeight,
): TextStyle = guideText(size, weight).copy(fontFamily = SetType.Jost)
