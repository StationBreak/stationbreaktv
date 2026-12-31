// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography

private fun TextStyle.asBody(): TextStyle =
    copy(fontFamily = GuideType.Proportional, fontSize = maxOf(fontSize.value, TypeScale.LegacyMin.value).sp)

private fun TextStyle.asHeadline(): TextStyle = copy(fontFamily = GuideType.Headline, fontWeight = FontWeight.Normal)

/**
 * tv-material's type scale in the app's faces (see [TypeScale]), so a screen that does not pick a family still reads as
 * StationBreak. Sizes are tv-material's, raised to [TypeScale.LegacyMin] where it is smaller, except `headlineLarge`:
 * the screen title. The guide and live set their own sizes through `guideText`.
 */
val StationBreakTypography: Typography =
    Typography().let {
        Typography(
            displayLarge = it.displayLarge.asHeadline(),
            displayMedium = it.displayMedium.asHeadline(),
            displaySmall = it.displaySmall.asHeadline(),
            headlineLarge = it.headlineLarge.asHeadline().copy(fontSize = TypeScale.Screen),
            headlineMedium = it.headlineMedium.asHeadline(),
            headlineSmall = it.headlineSmall.asHeadline(),
            titleLarge = it.titleLarge.asBody(),
            titleMedium = it.titleMedium.asBody(),
            titleSmall = it.titleSmall.asBody(),
            bodyLarge = it.bodyLarge.asBody(),
            bodyMedium = it.bodyMedium.asBody(),
            bodySmall = it.bodySmall.asBody(),
            labelLarge = it.labelLarge.asBody(),
            labelMedium = it.labelMedium.asBody(),
            labelSmall = it.labelSmall.asBody(),
        )
    }

/** Reading text on a full screen (onboarding's messages, buttons and fields): the 10-foot body size. */
val Typography.screenBody: TextStyle get() = bodyLarge.copy(fontSize = TypeScale.Large)

/** Supporting text under [screenBody]. */
val Typography.screenDetail: TextStyle get() = bodyLarge.copy(fontSize = TypeScale.Body)
