// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.PIN_LENGTH
import tv.stationbreak.core.ui.R
import kotlin.math.ceil

// The words of the chip's sheet, for the rows, the hints and a screen reader.

private const val MILLIS_PER_MINUTE = 60_000.0
private const val MILLIS_PER_SECOND = 1_000.0

/** One row of the sheet: its [label] on the left, [trail] on the right (a chevron, or the Pro flag). */
internal data class RowText(
    val label: String,
    val trail: String? = null,
)

@Composable
internal fun doneText(action: ChipDo): String =
    when (action) {
        ChipDo.Hide -> stringResource(R.string.chip_done_hidden)
        ChipDo.Unhide -> stringResource(R.string.chip_done_unhidden)
        ChipDo.Restore -> stringResource(R.string.chip_done_restored)
        ChipDo.MarkExplicit -> stringResource(R.string.chip_done_explicit)
        is ChipDo.MoveTo -> stringResource(R.string.chip_done_moved, stringResource(bandName(action.band)))
    }

/** When [action] shows: what takes a title off a channel shows today, what puts one back shows the next day. */
internal fun doneNote(action: ChipDo): Int =
    when (action) {
        ChipDo.Hide -> R.string.chip_done_note_hide
        ChipDo.MarkExplicit, is ChipDo.MoveTo -> R.string.chip_done_note
        ChipDo.Unhide, ChipDo.Restore -> R.string.chip_done_note_back
    }

@Composable
internal fun noticeText(notice: ChipNotice): String {
    val resources = LocalContext.current.resources
    return when (notice) {
        ChipNotice.Refused -> {
            stringResource(R.string.chip_notice_refused)
        }

        ChipNotice.Unavailable -> {
            stringResource(R.string.chip_notice_unavailable)
        }

        ChipNotice.ProRequired -> {
            stringResource(R.string.chip_notice_pro)
        }

        is ChipNotice.PinWrong -> {
            resources.getQuantityString(R.plurals.chip_pin_wrong, notice.triesLeft, notice.triesLeft)
        }

        is ChipNotice.PinLocked -> {
            if (notice.remainingMillis < MILLIS_PER_MINUTE) {
                val seconds = ceil(notice.remainingMillis / MILLIS_PER_SECOND).toInt().coerceAtLeast(1)
                resources.getQuantityString(R.plurals.chip_pin_locked_seconds, seconds, seconds)
            } else {
                val minutes = ceil(notice.remainingMillis / MILLIS_PER_MINUTE).toInt()
                resources.getQuantityString(R.plurals.chip_pin_locked, minutes, minutes)
            }
        }
    }
}

// The line under the title: which of an episode or its series is being changed, and what has been done to it.
@Composable
internal fun sheetLine(sheet: ChipSheet): String? {
    val step = sheet.step
    return when {
        sheet.offer == null -> null
        step is ChipStep.Scopes -> stringResource(R.string.chip_scope_prompt)
        step is ChipStep.Bands -> stringResource(R.string.chip_bands_prompt)
        step is ChipStep.Menu || step is ChipStep.Done -> scopeAndState(sheet)
        else -> null
    }
}

@Composable
private fun scopeAndState(sheet: ChipSheet): String? {
    val scope =
        if (sheet.offer
                ?.scopes
                .orEmpty()
                .size > 1
        ) {
            stringResource(scopeName(sheet.scope))
        } else {
            null
        }
    val state = chipMarkText(sheet.menu?.let { ChipMark(it.state, it.placedOn) })
    return listOfNotNull(scope, state).joinToString(" · ").ifEmpty { null }
}

private fun scopeName(scope: ChipScope): Int {
    val series = scope == ChipScope.Series
    return if (series) R.string.chip_scope_series else R.string.chip_scope_item
}

@Composable
internal fun scopeLabels(sheet: ChipSheet): List<RowText> =
    sheet.offer
        ?.scopes
        .orEmpty()
        .map { RowText(stringResource(scopeName(it))) }

@Composable
internal fun menuLabels(sheet: ChipSheet): List<RowText> {
    val pro = stringResource(R.string.chip_row_pro)
    val chevron = stringResource(R.string.chip_row_chevron)
    return sheet.menu?.rows.orEmpty().map { row ->
        when (row) {
            ChipRow.Hide -> RowText(stringResource(R.string.chip_row_hide))
            ChipRow.Unhide -> RowText(stringResource(R.string.chip_row_unhide))
            ChipRow.Restore -> RowText(stringResource(R.string.chip_row_restore))
            ChipRow.MoveToBand -> RowText(stringResource(R.string.chip_row_move), chevron)
            ChipRow.MarkExplicit -> RowText(stringResource(R.string.chip_row_explicit))
            ChipRow.MoveToBandPro -> RowText(stringResource(R.string.chip_row_move), pro)
            ChipRow.MarkExplicitPro -> RowText(stringResource(R.string.chip_row_explicit), pro)
        }
    }
}

@Composable
internal fun bandLabels(sheet: ChipSheet): List<RowText> =
    sheet.menu
        ?.bands
        .orEmpty()
        .map { RowText(stringResource(bandName(it))) }

@Composable
internal fun hints(step: ChipStep): List<KeyHintPair> {
    val ok = stringResource(R.string.hint_key_ok)
    val back = stringResource(R.string.hint_key_back)
    return when (step) {
        is ChipStep.Pin -> {
            listOf(
                KeyHintPair(ok, stringResource(R.string.chip_hint_type), round = true),
                KeyHintPair(back, stringResource(R.string.chip_hint_cancel)),
            )
        }

        is ChipStep.Bands -> {
            listOf(
                KeyHintPair(ok, stringResource(R.string.hint_choose), round = true),
                KeyHintPair(back, stringResource(R.string.chip_hint_cancel)),
            )
        }

        else -> {
            listOf(
                KeyHintPair(ok, stringResource(R.string.hint_choose), round = true),
                KeyHintPair(back, stringResource(R.string.hint_close)),
            )
        }
    }
}

// What a screen reader says of the whole sheet: the title, where the viewer is, the row under the D-pad and the notice.
@Composable
internal fun spokenSheet(
    sheet: ChipSheet,
    subject: ChipSubject,
): String {
    val title = sheet.headingName(subject) ?: stringResource(R.string.chip_title_fallback)
    val line = sheetLine(sheet)
    val rows =
        when (val step = sheet.step) {
            is ChipStep.Scopes -> scopeLabels(sheet).getOrNull(step.focus)?.label
            is ChipStep.Menu -> menuLabels(sheet).getOrNull(step.focus)?.label
            is ChipStep.Bands -> bandLabels(sheet).getOrNull(step.focus)?.label
            is ChipStep.Pin -> stringResource(R.string.chip_pin_prompt)
            is ChipStep.Done -> doneText(step.action)
            ChipStep.Loading -> stringResource(R.string.chip_loading)
            ChipStep.Nothing -> stringResource(R.string.chip_nothing)
        }
    val pin = sheet.step as? ChipStep.Pin
    val entered = pin?.let { stringResource(R.string.chip_pin_entered, it.digits.length, PIN_LENGTH) }
    val padKey = pin?.key?.let { key -> key.digit?.toString() ?: stringResource(R.string.chip_pin_delete) }
    val notice = sheet.notice?.let { noticeText(it) }
    return listOfNotNull(title, line, notice, rows.takeIf { padKey == null }, padKey, entered).joinToString(". ")
}
