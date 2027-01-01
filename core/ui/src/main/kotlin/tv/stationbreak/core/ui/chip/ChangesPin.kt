// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalPanelColors
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.PinDots
import tv.stationbreak.core.ui.PinPad
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.SheetLook
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.guideProse
import tv.stationbreak.core.ui.setUi

/** The Family Mode PIN step, as the chip's sheet and the Lineup changes screen both draw it: the prompt, dots, pad. */
@Composable
internal fun PinStep(
    digits: String,
    key: PadKey,
    look: SheetLook = SheetLook.Legacy,
) {
    val set = look == SheetLook.Set
    Text(
        text = stringResource(R.string.chip_pin_prompt),
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        style =
            if (set) {
                setUi(SheetMeasures.BodySize, FontWeight.Medium)
            } else {
                guideProse(SheetMeasures.BodySize, FontWeight.Medium)
            },
        color = if (set) LocalSetColors.current.textPrimary else LocalPanelColors.current.text,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    PinDots(digits.length, Modifier.testTag(ChipTags.PIN_DOTS), look)
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    PinPad(
        focus = key,
        withForgot = false,
        label = { pad -> pad.digit?.toString() ?: stringResource(R.string.chip_pin_delete) },
        tagOf = { pad -> ChipTags.pinKey(pad.name) },
        look = look,
    )
}
