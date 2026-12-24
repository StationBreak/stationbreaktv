// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.PIN_LENGTH
import tv.stationbreak.core.ui.R
import java.time.ZoneId

// The words of the Lineup changes screen (#991): a row's name and what was done to it, the hints and a screen reader.

/** The title's name, or neutral words for one the library no longer has. */
@Composable
internal fun changeName(row: ChangeRow): String = row.name ?: stringResource(R.string.changes_gone)

/** What was done to the title, and what it is when that is not a single film or show: "Hidden · Whole series". */
@Composable
internal fun changeCaption(row: ChangeRow): String {
    val what =
        when (row.what) {
            ChangeWhat.Hidden -> stringResource(R.string.changes_hidden)
            ChangeWhat.HiddenMarkedExplicit -> stringResource(R.string.changes_hidden_explicit)
            ChangeWhat.Explicit -> stringResource(R.string.changes_explicit)
            ChangeWhat.Moved -> stringResource(R.string.chip_button_moved, bandWord(row.band))
        }
    val kind =
        when (row.title) {
            ChangeTitleKind.Series -> stringResource(R.string.changes_series)
            ChangeTitleKind.Episode -> episodeWord(row.seriesName)
            ChangeTitleKind.Movie, ChangeTitleKind.Gone -> null
        }
    return listOfNotNull(what, kind).joinToString(" · ")
}

/** Where the title is now, as up to two lines (#1627): carried by, then next airing; none for a gone title. */
@Composable
internal fun changeWhere(row: ChangeRow): List<String> {
    val context = LocalContext.current
    val copy = remember(context) { WhereCopy.from(context.resources) }
    return ChangesWhere.lines(row, copy, ZoneId.systemDefault(), DateFormat.is24HourFormat(context))
}

@Composable
private fun bandWord(band: ChipBand?): String = band?.let { stringResource(bandName(it)) }.orEmpty()

@Composable
private fun episodeWord(seriesName: String?): String =
    seriesName?.let { stringResource(R.string.changes_episode_of, it) } ?: stringResource(R.string.changes_episode)

@Composable
internal fun changesNoticeText(notice: ChangesNotice): String =
    when (notice) {
        ChangesNotice.Undone -> stringResource(R.string.changes_notice_undone)
        ChangesNotice.Rebuilt -> stringResource(R.string.changes_notice_rebuilt)
        ChangesNotice.RebuildFailed -> stringResource(R.string.changes_notice_rebuild_failed)
        is ChangesNotice.Said -> noticeText(notice.notice)
    }

@Composable
internal fun changesHints(sheet: ChangesSheet): List<KeyHintPair> {
    val ok = stringResource(R.string.hint_key_ok)
    val back = stringResource(R.string.hint_key_back)
    val close = KeyHintPair(back, stringResource(R.string.hint_close))
    val step = sheet.step
    return when {
        step is ChangesStep.Pin -> {
            listOf(
                KeyHintPair(ok, stringResource(R.string.chip_hint_type), round = true),
                KeyHintPair(back, stringResource(R.string.chip_hint_cancel)),
            )
        }

        // On the rebuild action OK rebuilds, and only while something waits to be rebuilt.
        onRebuild(step) -> {
            val act = KeyHintPair(ok, stringResource(R.string.changes_rebuild_hint_key), round = true)
            if (sheet.rebuild == RebuildState.Pending) listOf(act, close) else listOf(close)
        }

        step is ChangesStep.Rows -> {
            listOf(KeyHintPair(ok, stringResource(R.string.changes_undo), round = true), close)
        }

        else -> {
            listOf(close)
        }
    }
}

/** One row as a screen reader says it: the name, what was done, "Undo" and its place among the rows. */
@Composable
internal fun changeSpoken(
    row: ChangeRow,
    index: Int,
    count: Int,
): String =
    spokenSentences(
        listOf(changeName(row), changeCaption(row)) +
            changeWhere(row) +
            listOf(stringResource(R.string.changes_undo), stringResource(R.string.chip_row_position, index + 1, count)),
    )

@Composable
private fun emptySpoken(state: RebuildState): String {
    val empty = stringResource(R.string.changes_empty)
    return spokenSentences(listOf(empty, rebuildSpoken(state)))
}

@Composable
private fun rowsSpoken(
    sheet: ChangesSheet,
    step: ChangesStep.Rows,
): String? {
    val rows = sheet.list?.rows.orEmpty()
    return if (step.focus == REBUILD) {
        rebuildSpoken(sheet.rebuild)
    } else {
        rows.getOrNull(step.focus)?.let { changeSpoken(it, step.focus, rows.size) }
    }
}

// What a screen reader says of the whole screen: its title, the notice, then where the viewer is.
@Composable
internal fun changesSpoken(sheet: ChangesSheet): String {
    val title = stringResource(R.string.changes_title)
    val notice = sheet.notice?.let { changesNoticeText(it) }
    val here =
        when (val step = sheet.step) {
            ChangesStep.Loading -> stringResource(R.string.chip_loading)
            ChangesStep.Nothing -> stringResource(R.string.changes_nothing)
            ChangesStep.Empty -> emptySpoken(sheet.rebuild)
            is ChangesStep.Rows -> rowsSpoken(sheet, step)
            is ChangesStep.Pin -> stringResource(R.string.chip_pin_entered, step.digits.length, PIN_LENGTH)
        }
    val prompt = (sheet.step as? ChangesStep.Pin)?.let { stringResource(R.string.chip_pin_prompt) }
    return spokenSentences(listOfNotNull(title, notice, prompt, here))
}
