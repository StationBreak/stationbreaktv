// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("TooManyFunctions") // One wording function for each row.

package tv.stationbreak.feature.guide.ui

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.kids.KidsCap
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.DefaultVersion
import tv.stationbreak.core.ui.ScreenFit
import tv.stationbreak.core.ui.SlateBackdrop
import tv.stationbreak.core.ui.VersionCap
import tv.stationbreak.feature.guide.R

// The Settings sheet's choice rows: the values each steps through, and the words each value shows. A step through
// them is SettingsChoiceStep.kt's.

/** A choice row's value as drawn: its words, and where it stands ([index]) among the row's [count] values. */
internal data class ChoiceShown(
    @param:StringRes val value: Int,
    val index: Int,
    val count: Int,
)

// Each choice row's values, in the order Left and Right step through them.
internal val THEMES = GuideTheme.entries
internal val FITS = ScreenFit.entries
internal val BACKDROPS = SlateBackdrop.entries
internal val CHANGES = ChannelChangeStyle.entries
internal val LEVELLINGS = listOf(false, true)
internal val FOUR_BY_THREES = listOf(false, true)
internal val CRTS = listOf(false, true)
internal val CORNER_LOGOS = listOf(false, true)
internal val VERSIONS = DefaultVersion.entries
internal val VERSION_CAPS = VersionCap.entries
internal val CRASH_REPORTS = listOf(false, true)

/** What [row] shows on its right for [values], or null for a row that is not a choice. */
@Suppress("CyclomaticComplexMethod") // One branch for each row, exhaustive so a new row cannot go unworded.
internal fun choiceShown(
    row: SettingsRow,
    values: SettingsValues,
): ChoiceShown? =
    when (row) {
        SettingsRow.Appearance -> shown(THEMES, values.theme, ::themeWords)
        SettingsRow.ScreenFit -> shown(FITS, values.fit, ::fitWords)
        SettingsRow.Backdrop -> shown(BACKDROPS, values.backdrop, ::backdropWords)
        SettingsRow.FourByThree -> shown(FOUR_BY_THREES, values.fourByThree, ::fourByThreeWords)
        SettingsRow.Crt -> shown(CRTS, values.crt, ::crtWords)
        SettingsRow.CornerLogo -> shown(CORNER_LOGOS, values.cornerLogo, ::logoWords)
        SettingsRow.Filler -> null
        SettingsRow.ChannelChange -> shown(CHANGES, values.channelChange, ::channelChangeWords)
        SettingsRow.VolumeLevelling -> shown(LEVELLINGS, values.levelling, ::levellingWords)
        SettingsRow.VersionMode -> shown(VERSIONS, values.defaultVersion, ::defaultVersionWords)
        SettingsRow.VersionLimit -> shown(VERSION_CAPS, values.versionCap, ::versionCapWords)
        SettingsRow.DefaultVersion -> null
        SettingsRow.CrashReports -> shown(CRASH_REPORTS, values.crashReports, ::crashReportsWords)
        SettingsRow.KidsMode -> if (values.kidsKnown) shown(CRASH_REPORTS, values.kidsOn, ::kidsModeWords) else null
        SettingsRow.KidsCap, SettingsRow.ChangePin, SettingsRow.Hours, SettingsRow.Pro -> null
        SettingsRow.RemovePin, SettingsRow.TurnOffFamily -> null
        SettingsRow.Libraries, SettingsRow.SyncNow, SettingsRow.SignOut, SettingsRow.UserGuide -> null
        SettingsRow.TuneTimings -> null
        SettingsRow.Changes -> null
    }

private fun <T> shown(
    all: List<T>,
    value: T,
    words: (T) -> Int,
): ChoiceShown = ChoiceShown(words(value), all.indexOf(value), all.size)

@StringRes
private fun themeWords(theme: GuideTheme): Int =
    when (theme) {
        GuideTheme.Dark -> R.string.guide_theme_dark
        GuideTheme.Light -> R.string.guide_theme_light
    }

@StringRes
private fun fitWords(fit: ScreenFit): Int =
    when (fit) {
        ScreenFit.Safe -> R.string.guide_fit_safe
        ScreenFit.Edge -> R.string.guide_fit_edge
    }

@StringRes
private fun backdropWords(backdrop: SlateBackdrop): Int =
    when (backdrop) {
        SlateBackdrop.JadeGlow -> R.string.guide_backdrop_jade_glow
        SlateBackdrop.Starburst -> R.string.guide_backdrop_starburst
    }

@StringRes
private fun channelChangeWords(style: ChannelChangeStyle): Int =
    when (style) {
        ChannelChangeStyle.Stan -> R.string.guide_channel_change_card
        ChannelChangeStyle.Snow -> R.string.guide_channel_change_static
    }

@StringRes
private fun fourByThreeWords(on: Boolean): Int = if (on) R.string.guide_4x3_on else R.string.guide_4x3_off

@StringRes
private fun crtWords(on: Boolean): Int = if (on) R.string.guide_crt_on else R.string.guide_crt_off

@StringRes
private fun logoWords(on: Boolean): Int = if (on) R.string.guide_logo_on else R.string.guide_logo_off

@StringRes
internal fun fillerWords(choice: FillerChoice): Int =
    when (choice) {
        FillerChoice.Off -> {
            R.string.guide_filler_off
        }

        is FillerChoice.AfterEvery -> {
            when (choice.content) {
                FillerContent.StationIds -> R.string.guide_filler_station_ids
                FillerContent.Videos -> R.string.guide_filler_videos
                FillerContent.Both -> R.string.guide_filler_both
            }
        }
    }

@StringRes
private fun levellingWords(on: Boolean): Int = if (on) R.string.guide_levelling_on else R.string.guide_levelling_off

@StringRes
private fun defaultVersionWords(version: DefaultVersion): Int =
    when (version) {
        DefaultVersion.Fastest -> R.string.guide_default_version_fastest
        DefaultVersion.Highest -> R.string.guide_default_version_highest
        DefaultVersion.Lowest -> R.string.guide_default_version_lowest
    }

@StringRes
private fun versionCapWords(cap: VersionCap): Int =
    when (cap) {
        VersionCap.None -> R.string.guide_version_limit_none
        VersionCap.UpTo1080p -> R.string.guide_version_limit_1080p
        VersionCap.UpTo720p -> R.string.guide_version_limit_720p
    }

/** The Default version row's one-line summary of the submenu's choices. */
@StringRes
internal fun versionSummary(values: SettingsValues): Int =
    when (values.defaultVersion) {
        DefaultVersion.Fastest -> {
            when (values.versionCap) {
                VersionCap.None -> R.string.guide_version_summary_fastest
                VersionCap.UpTo1080p -> R.string.guide_version_summary_fastest_1080p
                VersionCap.UpTo720p -> R.string.guide_version_summary_fastest_720p
            }
        }

        DefaultVersion.Highest -> {
            when (values.versionCap) {
                VersionCap.None -> R.string.guide_version_summary_highest
                VersionCap.UpTo1080p -> R.string.guide_version_summary_highest_1080p
                VersionCap.UpTo720p -> R.string.guide_version_summary_highest_720p
            }
        }

        DefaultVersion.Lowest -> {
            when (values.versionCap) {
                VersionCap.None -> R.string.guide_version_summary_lowest
                VersionCap.UpTo1080p -> R.string.guide_version_summary_lowest_1080p
                VersionCap.UpTo720p -> R.string.guide_version_summary_lowest_720p
            }
        }
    }

@StringRes
private fun crashReportsWords(on: Boolean): Int =
    when {
        on -> R.string.guide_crash_reports_on
        else -> R.string.guide_crash_reports_off
    }

@StringRes
private fun kidsModeWords(on: Boolean): Int = if (on) R.string.guide_kids_on else R.string.guide_kids_off

/** The word for a Family Mode cap. */
@StringRes
internal fun kidsCapWords(cap: KidsCap): Int =
    when (cap) {
        KidsCap.Kids -> R.string.guide_kids_cap_kids
        KidsCap.Family -> R.string.guide_kids_cap_family
        KidsCap.Teen -> R.string.guide_kids_cap_teen
    }

/** Whether [row] is an On/Off switch for a screen reader, and which way it stands, or null when it is neither. */
internal fun toggledState(
    row: SettingsRow,
    values: SettingsValues,
): ToggleableState? =
    when (row) {
        SettingsRow.FourByThree -> ToggleableState(values.fourByThree)
        SettingsRow.Crt -> ToggleableState(values.crt)
        SettingsRow.CornerLogo -> ToggleableState(values.cornerLogo)
        SettingsRow.VolumeLevelling -> ToggleableState(values.levelling)
        SettingsRow.CrashReports -> ToggleableState(values.crashReports)
        SettingsRow.KidsMode -> values.kidsOn.takeIf { values.kidsKnown }?.let { ToggleableState(it) }
        else -> null
    }

/**
 * What a row is to a screen reader besides its label: [value] as its state, or [locked]'s note on a row Kids Mode has
 * switched off. A choice has no role; an On/Off one is a switch; a link, an action and a locked row are buttons.
 */
internal fun SemanticsPropertyReceiver.rowSaid(
    row: SettingsRow,
    values: SettingsValues,
    value: String?,
    locked: String?,
) {
    (locked ?: value)?.let { stateDescription = it }
    val toggled = toggledState(row, values).takeIf { locked == null }
    if (locked != null) disabled()
    if (toggled != null) {
        role = Role.Switch
        toggleableState = toggled
    } else if (locked != null || choiceShown(row, values) == null || value == null) {
        role = Role.Button
    }
}
