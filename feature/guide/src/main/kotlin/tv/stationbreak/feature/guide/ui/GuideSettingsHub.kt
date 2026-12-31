// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.scrollIntoViewWhen
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.guide.R

// The Settings sheet's hub (#1816): a row for each category, with a line saying how it is set.

/**
 * The sheet's title: "Settings" on the hub; inside a category or the submenu the category's name, under a teletype
 * breadcrumb that says where Back goes.
 */
@Composable
internal fun SheetHeading(
    row: SettingsRow,
    onHub: Boolean,
) {
    val name = stringResource(row.backTitle)
    SetSheetHeader(
        title = stringResource(if (onHub) R.string.guide_settings_button else row.group.title),
        breadcrumb = if (onHub) null else name.uppercase(LocalConfiguration.current.locales[0]),
        breadcrumbModifier = Modifier.testTag(GuideTags.SETTINGS_BREADCRUMB),
        titleModifier = Modifier.testTag(GuideTags.SETTINGS_TITLE),
    )
}

/** The hub's rows, with the D-pad on [focused]. */
@Composable
internal fun CategoryLines(
    values: SettingsValues,
    focused: SettingsGroup,
) {
    hubCategories(values).forEachIndexed { i, group ->
        CategoryLine(group, categorySummary(group, values), focused = group == focused, index = i)
    }
}

/** One hub row, one node for a screen reader: a button with the category's [summary] as its state. */
@Composable
private fun CategoryLine(
    group: SettingsGroup,
    summary: String,
    focused: Boolean,
    index: Int,
) {
    val colors = LocalSetColors.current
    val title = stringResource(group.title)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SettingsRowHeight)
            .scrollIntoViewWhen(focused)
            .setRowFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding)
            .testTag(GuideTags.settingsCategory(group))
            .clearAndSetSemantics {
                contentDescription = title
                stateDescription = summary
                role = Role.Button
                selected = focused
                collectionItemInfo = CollectionItemInfo(index, 1, 0, 1)
            },
        horizontalArrangement = Arrangement.spacedBy(SheetMeasures.RowTextPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = setUi(TypeScale.Min, setRowWeight(focused)),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary,
                style = setUi(TypeScale.Min, FontWeight.Medium),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(R.string.guide_settings_chevron),
            style = guideText(SheetMeasures.TitleSize, FontWeight.Medium),
            color = if (focused) colors.focusAmber else colors.textSecondary,
            maxLines = 1,
        )
    }
}

/** The line under a category on the hub: how its rows are set, or what it holds. */
@Composable
internal fun categorySummary(
    group: SettingsGroup,
    values: SettingsValues,
): String {
    val parts = summaryParts(group, values).map { stringResource(it) }
    return parts.joinToString(stringResource(R.string.guide_summary_separator))
}

// The words of [group]'s summary, in order.
internal fun summaryParts(
    group: SettingsGroup,
    values: SettingsValues,
): List<Int> =
    when (group) {
        SettingsGroup.Picture -> pictureSummary(values)
        SettingsGroup.Playback -> playbackSummary(values)
        SettingsGroup.Kids -> familySummary(values)
        SettingsGroup.Library -> listOf(R.string.guide_summary_library)
        SettingsGroup.Account -> accountSummary(values)
        SettingsGroup.Help -> listOf(helpSummary(values))
        SettingsGroup.Versions -> emptyList()
    }

private fun pictureSummary(values: SettingsValues): List<Int> {
    val look =
        listOfNotNull(
            choiceShown(SettingsRow.Appearance, values)?.value,
            choiceShown(SettingsRow.ScreenFit, values)?.value,
        )
    if (!values.pro) return look
    val frame = if (values.fourByThree) R.string.guide_summary_4x3_on else R.string.guide_summary_4x3_off
    val crt = if (values.crt) R.string.guide_summary_crt_on else R.string.guide_summary_crt_off
    return look + frame + crt
}

private fun playbackSummary(values: SettingsValues): List<Int> =
    listOfNotNull(
        choiceShown(SettingsRow.ChannelChange, values)?.value,
        if (values.levelling) R.string.guide_summary_volume_on else R.string.guide_summary_volume_off,
        versionSummary(values),
    )

// Family Mode: its state, then the cap while it is on.
private fun familySummary(values: SettingsValues): List<Int> =
    when {
        !values.kidsKnown -> listOf(R.string.guide_kids_unknown)
        values.kidsOn -> listOf(R.string.guide_kids_on, kidsCapWords(values.kidsCap))
        else -> listOf(R.string.guide_kids_off)
    }

private fun helpSummary(values: SettingsValues): Int =
    if (values.crashReportsAvailable) R.string.guide_summary_help_reports else R.string.guide_summary_help

private fun accountSummary(values: SettingsValues): List<Int> =
    listOfNotNull(
        SettingsRow.Pro.takeIf { it.isShown(values) }?.labelFor(values),
        SettingsRow.SignOut.label,
    )
