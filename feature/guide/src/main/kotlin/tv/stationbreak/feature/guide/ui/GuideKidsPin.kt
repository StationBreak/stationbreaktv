// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.KeyHintRow
import tv.stationbreak.core.ui.LocalPanelColors
import tv.stationbreak.core.ui.PIN_LENGTH
import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.PinDots
import tv.stationbreak.core.ui.PinPad
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.SettingsSheet
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.guideProse
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.feature.guide.R
import kotlin.math.ceil
import tv.stationbreak.core.ui.R as UiR

/** The test tag of a key of the PIN pad. */
internal fun kidsPinKeyTag(key: PadKey): String = "guide:kidsPin:key:${key.name.lowercase()}"

private val KeyGap = 4.dp
private val SectionGap = 12.dp
private val NoticeHeight = 40.dp
private const val MILLIS_PER_MINUTE = 60_000.0
private const val MILLIS_PER_SECOND = 1_000.0

/**
 * The Kids Mode PIN pad (#789), over the Settings sheet in its place as the sign-out question is: a [LeftSheet] with
 * its
 * title (set, turn off, change), what it asks for now, a dot for each digit of the PIN (filled once typed: never the
 * digit itself), what the last answer said, the pad, and the hint row. The key under the D-pad has the guide family's
 * drawn ring; the focus is [entry]'s, not Compose's.
 *
 * A screen reader hears the sheet's root, one live region: what is asked (while no digit is typed), the key under the
 * D-pad and how many digits are typed, never which. The notice is a live region of its own, so a wrong PIN is said
 * once.
 */
@Composable
internal fun GuideKidsPin(
    entry: PinEntry,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPanelColors.current
    val title = stringResource(pinTitle(entry.purpose))
    val prompt = stringResource(pinPrompt(entry.stage))
    val keyName = pinKeyName(entry.focus)
    val entered = stringResource(R.string.guide_pin_entered, entry.digits.length, PIN_LENGTH)
    val capLine = entry.cap?.takeIf { entry.purpose == PinPurpose.Cap }?.let { stringResource(kidsCapChannels(it)) }
    // The cap line ends in its own full stop, so it joins the prompt with a space.
    val ask = listOfNotNull(capLine, prompt).joinToString(" ").takeIf { entry.digits.isEmpty() }
    val spoken = listOfNotNull(ask, keyName, entered).joinToString(". ")
    SettingsSheet(
        SetSheet.Width,
        modifier
            .testTag(GuideTags.KIDS_PIN)
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
        scrim = false,
    ) {
        Text(
            text = title,
            modifier =
                Modifier
                    .padding(horizontal = SheetMeasures.RowTextPadding)
                    .testTag(GuideTags.KIDS_PIN_TITLE)
                    .semantics { heading() },
            style = guideText(SheetMeasures.TitleSize, FontWeight.Bold),
            color = colors.text,
            maxLines = 1,
        )
        capLine?.let { CapLine(it) }
        Spacer(Modifier.height(SectionGap))
        Text(
            text = prompt,
            modifier = Modifier.fillMaxWidth().testTag(GuideTags.KIDS_PIN_PROMPT).clearAndSetSemantics {},
            style = guideProse(SheetMeasures.BodySize, FontWeight.Medium),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(SectionGap))
        PinDots(entry.digits.length, Modifier.testTag(GuideTags.KIDS_PIN_DOTS))
        Notice(entry.notice)
        PinPad(
            focus = entry.focus,
            withForgot = entry.forgettable,
            label = { pinKeyName(it) },
            tagOf = ::kidsPinKeyTag,
        )
        Spacer(Modifier.weight(1f))
        KeyHintRow(
            pinHint(),
            Modifier.padding(start = SheetMeasures.RowTextPadding).testTag(GuideTags.KIDS_PIN_HINT),
        )
    }
}

// What the last answer said, in a room of its own so the pad does not move when it comes and goes.
@Composable
private fun Notice(notice: PinNotice?) {
    val text = notice?.let { noticeText(it) }
    Box(Modifier.fillMaxWidth().heightIn(min = NoticeHeight).padding(vertical = KeyGap), Alignment.Center) {
        if (text != null) {
            Text(
                text = text,
                modifier =
                    Modifier
                        .testTag(GuideTags.KIDS_PIN_NOTICE)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                style = guideProse(SheetMeasures.CaptionSize, FontWeight.Normal),
                color = LocalPanelColors.current.text,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun noticeText(notice: PinNotice): String {
    val resources = LocalContext.current.resources
    return when (notice) {
        PinNotice.Mismatch -> {
            stringResource(R.string.guide_pin_mismatch)
        }

        is PinNotice.Wrong -> {
            resources.getQuantityString(R.plurals.guide_pin_wrong, notice.triesLeft, notice.triesLeft)
        }

        is PinNotice.LockedOut -> {
            if (notice.remainingMillis < MILLIS_PER_MINUTE) {
                val seconds = ceil(notice.remainingMillis / MILLIS_PER_SECOND).toInt().coerceAtLeast(1)
                resources.getQuantityString(R.plurals.guide_pin_locked_seconds, seconds, seconds)
            } else {
                val minutes = ceil(notice.remainingMillis / MILLIS_PER_MINUTE).toInt()
                resources.getQuantityString(R.plurals.guide_pin_locked, minutes, minutes)
            }
        }

        PinNotice.Failed -> {
            stringResource(R.string.guide_pin_failed)
        }

        PinNotice.HoursNotCleared -> {
            stringResource(R.string.guide_pin_hours_not_cleared)
        }
    }
}

@Composable
private fun pinKeyName(key: PadKey): String =
    key.digit?.toString()
        ?: stringResource(if (key == PadKey.Forgot) R.string.guide_pin_forgot else R.string.guide_pin_delete)

@StringRes
private fun pinTitle(purpose: PinPurpose): Int =
    when (purpose) {
        PinPurpose.Set -> R.string.guide_pin_title_set
        PinPurpose.TurnOff, PinPurpose.ExitKeep, PinPurpose.ExitClear -> R.string.guide_pin_title_turn_off
        PinPurpose.RemovePin -> R.string.guide_pin_title_remove
        PinPurpose.Change -> R.string.guide_pin_title_change
        PinPurpose.Cap -> R.string.guide_pin_title_cap
    }

@StringRes
private fun pinPrompt(stage: PinStage): Int =
    when (stage) {
        PinStage.Current -> R.string.guide_pin_prompt_current
        PinStage.New -> R.string.guide_pin_prompt_new
        PinStage.Confirm -> R.string.guide_pin_prompt_confirm
    }

// What the keys do on the pad: OK types the key under the D-pad, Back cancels.
@Composable
private fun pinHint(): List<KeyHintPair> =
    listOf(
        KeyHintPair(
            stringResource(UiR.string.hint_key_ok),
            stringResource(R.string.guide_hint_pin_type),
            round = true,
        ),
        KeyHintPair(stringResource(UiR.string.hint_key_back), stringResource(R.string.guide_hint_pin_cancel)),
    )
