// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.KeyHintRow
import tv.stationbreak.core.ui.LocalPanelColors
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.SettingsSheet
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.scrollEdgeFade
import tv.stationbreak.core.ui.teletype
import tv.stationbreak.feature.guide.R
import tv.stationbreak.core.ui.R as UiR

private val RowGap = 2.dp
private val SectionGap = 8.dp
private const val CRUMB_SP = 10

/**
 * The Filler between shows screens (#1884), in the Settings sheet's place with its chrome: a breadcrumb and title, the
 * rows (radio rows, the one chosen filled, the one under the D-pad in the drawn ring), the help well and the hint row.
 * On [FillerScreen.Modes] the four modes, and under a hairline the library row while the mode airs videos; on
 * [FillerScreen.Libraries] a scrollable list of none and each server library, with the place of the row under the
 * D-pad at the top right. The sheet's root is the one live region, saying the row under the D-pad.
 */
@Composable
internal fun GuideFillerSheet(
    screen: FillerScreen,
    values: SettingsValues,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val shown = fillerShown(screen, values)
    val spoken = fillerSpoken(shown)
    SettingsSheet(
        SetSheet.Width,
        modifier
            .testTag(GuideTags.FILLER_SHEET)
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        FillerHeading(screen, values)
        Spacer(Modifier.height(RowGap))
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .scrollEdgeFade(scroll)
                .verticalScroll(scroll)
                .semantics { collectionInfo = CollectionInfo(shown.count, 1) },
            verticalArrangement = Arrangement.spacedBy(RowGap),
        ) {
            when (screen) {
                is FillerScreen.Modes -> ModeLines(screen, values)
                is FillerScreen.Libraries -> LibraryLines(screen, values)
            }
        }
        Spacer(Modifier.height(SectionGap))
        shown.help?.let { HelpWell(it) }
        Spacer(Modifier.height(SectionGap))
        FillerHint(shown)
    }
}

// What the row under the D-pad is, for the help well, the screen reader and the hint row.
private class FillerShown(
    val label: String,
    val state: String,
    val count: Int,
    val help: SettingsHelp?,
    @param:StringRes val ok: Int,
    @param:StringRes val back: Int,
)

@Composable
private fun fillerShown(
    screen: FillerScreen,
    values: SettingsValues,
): FillerShown {
    val libraries = values.fillerLibrary
    val modes = fillerOptions(values.filler)
    val noLibrary = libraries.chosen == null
    return when {
        screen is FillerScreen.Libraries -> {
            val pick = libraries.options.let { it[screen.at.coerceIn(0, it.lastIndex)] }
            val chosen = pick == LibraryPick(libraries.chosen)
            FillerShown(
                label = libraryName(pick, libraries),
                state = radioState(chosen, libraries.options.indexOf(pick), libraries.options.size),
                count = libraries.options.size,
                help = null,
                ok = R.string.guide_hint_choose,
                back = R.string.guide_settings_filler,
            )
        }

        screen.at < modes.size -> {
            val mode = modes[screen.at]
            FillerShown(
                label = stringResource(fillerWords(mode)),
                state = radioState(mode == values.filler, screen.at, modes.size),
                count = modes.size + if (values.filler.airsVideos) 1 else 0,
                help = SettingsHelp(modeHelp(mode, noLibrary)),
                ok = R.string.guide_hint_choose,
                back = R.string.guide_settings_group_playback,
            )
        }

        else -> {
            FillerShown(
                label = stringResource(R.string.guide_settings_filler_library),
                state = libraryEntryWords(libraries),
                count = modes.size + 1,
                help = SettingsHelp(R.string.guide_help_filler_library),
                ok = R.string.guide_hint_open,
                back = R.string.guide_settings_group_playback,
            )
        }
    }
}

@StringRes
private fun modeHelp(
    mode: FillerChoice,
    noLibrary: Boolean,
): Int =
    when ((mode as? FillerChoice.AfterEvery)?.content) {
        null -> {
            R.string.guide_help_filler_mode_off
        }

        FillerContent.StationIds -> {
            R.string.guide_help_filler_mode_station_ids
        }

        FillerContent.Videos -> {
            if (noLibrary) R.string.guide_help_filler_mode_videos_none else R.string.guide_help_filler_mode_videos
        }

        FillerContent.Both -> {
            R.string.guide_help_filler_mode_both
        }
    }

@Composable
private fun radioState(
    chosen: Boolean,
    at: Int,
    count: Int,
): String =
    stringResource(
        R.string.guide_filler_radio_state,
        stringResource(if (chosen) R.string.guide_filler_radio_selected else R.string.guide_filler_radio_not_selected),
        at + 1,
        count,
    )

@Composable
private fun fillerSpoken(shown: FillerShown): String {
    val help = shown.help?.let { helpText(it) }
    return if (help != null) {
        stringResource(R.string.guide_settings_spoken_help, shown.label, shown.state, help)
    } else {
        stringResource(R.string.guide_settings_spoken, shown.label, shown.state)
    }
}

@Composable
private fun FillerHeading(
    screen: FillerScreen,
    values: SettingsValues,
) {
    val colors = LocalPanelColors.current
    val locale = LocalConfiguration.current.locales[0]
    val onLibraries = screen is FillerScreen.Libraries
    val crumbWords = if (onLibraries) R.string.guide_settings_filler else R.string.guide_settings_group_playback
    val titleWords = if (onLibraries) R.string.guide_settings_filler_library else R.string.guide_settings_filler
    val crumb = stringResource(crumbWords)
    val title = stringResource(titleWords)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = SheetMeasures.RowTextPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = crumb.uppercase(locale),
            modifier =
                Modifier
                    .weight(1f)
                    .testTag(GuideTags.SETTINGS_BREADCRUMB)
                    .clearAndSetSemantics { contentDescription = crumb },
            style = teletype(CRUMB_SP.sp),
            color = colors.flag,
            maxLines = 1,
        )
        if (screen is FillerScreen.Libraries) {
            Text(
                text = stringResource(R.string.guide_filler_position, screen.at + 1, values.fillerLibrary.options.size),
                modifier = Modifier.testTag(GuideTags.FILLER_POSITION).semantics { hideFromAccessibility() },
                style = teletype(CRUMB_SP.sp),
                color = colors.flag,
                maxLines = 1,
            )
        }
    }
    Text(
        text = title,
        modifier =
            Modifier
                .padding(horizontal = SheetMeasures.RowTextPadding)
                .testTag(GuideTags.SETTINGS_TITLE)
                .semantics { heading() },
        style = guideText(SheetMeasures.TitleSize, FontWeight.Bold),
        color = colors.text,
        maxLines = 1,
    )
}

@Composable
private fun FillerHint(shown: FillerShown) {
    val ok = stringResource(UiR.string.hint_key_ok)
    val back = stringResource(UiR.string.hint_key_back)
    val pairs =
        listOf(
            KeyHintPair(ok, stringResource(shown.ok), round = true),
            KeyHintPair(back, stringResource(shown.back)),
        )
    KeyHintRow(pairs, Modifier.padding(start = SheetMeasures.RowTextPadding).testTag(GuideTags.SETTINGS_HINT))
}
