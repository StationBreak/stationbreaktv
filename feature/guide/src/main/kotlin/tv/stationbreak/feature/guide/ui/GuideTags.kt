// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import tv.stationbreak.core.model.ChannelId

/** Test tags for the guide screen, public so `app`'s instrumented tests can find its parts. */
@Suppress("TooManyFunctions") // A tag for each part the tests look for: a list, not logic.
object GuideTags {
    /** The whole guide, while it is open. */
    const val SCREEN = "guide:screen"
    const val GRID = "guide:grid"
    const val CLOCK = "guide:clock"
    const val PANEL = "guide:panel"

    /** The first visit's note, in the panel's place until the first key (#94), and its body line. */
    const val FIRST_VISIT = "guide:firstVisit"
    const val FIRST_VISIT_BODY = "guide:firstVisit:body"
    const val PANEL_CHANNEL = "guide:panel:channel"

    /** The station bug (Stan's head and "Station Break" in Ranchers) at the start of the panel's top line. */
    const val STATION_BUG = "guide:stationBug"
    const val PANEL_TITLE = "guide:panel:title"

    /** The logo that stands for the title when the item has one in time (#723); [PANEL_TITLE] is then its box. */
    const val PANEL_LOGO = "guide:panel:logo"

    /** The row of outlined tags under the meta line, and each tag in it by its index. */
    const val PANEL_TAGS = "guide:panel:tags"
    const val PANEL_TAG = "guide:panel:tag:"
    const val PANEL_EPISODE = "guide:panel:episode"
    const val PANEL_META = "guide:panel:meta"
    const val PANEL_TIME = "guide:panel:time"
    const val PANEL_PROGRESS = "guide:panel:progress"
    const val PANEL_OVERVIEW = "guide:panel:overview"

    /** The details panel's channel variant, while the focus is on the channel column (#631), and its name line. */
    const val CHANNEL_PANEL = "guide:channelPanel"
    const val CHANNEL_PANEL_NAME = "guide:channelPanel:name"

    /** The channel box's tag line, its tags (the row, and each tag by its index) and its On now / Next line (#777). */
    const val CHANNEL_PANEL_TAG_LINE = "guide:channelPanel:tagLine"
    const val CHANNEL_PANEL_TAGS = "guide:channelPanel:tags"
    const val CHANNEL_PANEL_TAG = "guide:channelPanel:tag:"
    const val CHANNEL_PANEL_ON_NOW = "guide:channelPanel:onNow"
    const val CHANNEL_PANEL_ON_NOW_TITLE = "guide:channelPanel:onNow:title"
    const val CHANNEL_PANEL_ON_NOW_LEFT = "guide:channelPanel:onNow:left"
    const val CHANNEL_PANEL_ON_NOW_NEXT = "guide:channelPanel:onNow:next"

    /** The channel box's holdings (#757): the hours line, the list's label ("Home to:", "Mostly:") and the list. */
    const val CHANNEL_PANEL_HOURS = "guide:channelPanel:hours"
    const val CHANNEL_PANEL_LIST_LABEL = "guide:channelPanel:listLabel"
    const val CHANNEL_PANEL_LIST = "guide:channelPanel:list"
    const val NOW_LINE = "guide:nowLine"
    const val HINT = "guide:hint"
    const val FOOTER_CLOCK = "guide:footer:clock"
    const val FOOTER_MARK = "guide:footer:mark"
    const val TUBE = "guide:tube"
    const val DIAL = "guide:dial"
    const val LOADING = "guide:loading"
    const val EMPTY = "guide:empty"

    /** The line where the grid goes when none of this TV's libraries is available (spec 26). */
    const val NO_LIBRARIES = "guide:noLibraries"

    /** The menu sheet (#756): the dimmed screen-wide scrim and the sheet on it; present only while it is open. */
    const val MENU_SCRIM = "guide:menuScrim"
    const val MENU_SHEET = "guide:menuSheet"

    /** The programme dialog (SPEC Q21), its channel mark, and row [i] of its list. */
    const val PROGRAMME_DIALOG = "guide:programme"
    const val PROGRAMME_MARK = "guide:programme:mark"

    fun programmeRow(i: Int) = "guide:programme:row:$i"

    /** The channel mark in the About row of the menu sheet. */
    const val MENU_ABOUT_MARK = "guide:menu:aboutMark"

    /** The line at the foot of the menu sheet that says what Back does there. */
    const val MENU_HINT = "guide:menuHint"

    /** The About row of the menu sheet (#803): the focused channel's properties; absent with no grid. */
    const val ABOUT_BUTTON = "guide:aboutButton"
    const val TITLE_BUTTON = "guide:titleButton"

    /** The Channels row of the menu sheet. */
    const val CHANNELS_BUTTON = "guide:channelsButton"
    const val ON_DEMAND_BUTTON = "guide:onDemandButton"
    const val PRO_CHIP = "guide:proChip"

    /** The Settings row of the menu sheet: opens the Settings sheet in its place. */
    const val SETTINGS_BUTTON = "guide:settingsButton"

    /** The moved-channel note (#1107): its sheet, title, reason, list, OK and hint row. */
    const val MOVED_NOTE = "guide:movedNote"
    const val MOVED_TITLE = "guide:movedNote:title"
    const val MOVED_REASON = "guide:movedNote:reason"
    const val MOVED_LIST = "guide:movedNote:list"
    const val MOVED_OK = "guide:movedNote:ok"
    const val MOVED_HINT = "guide:movedNote:hint"

    /** The prefixes of the moved-channel note's row, name and numbers; the row's index (by new number) follows. */
    const val MOVED_ROW = "guide:movedNote:row:"
    const val MOVED_NAME = "guide:movedNote:name:"
    const val MOVED_NUMBERS = "guide:movedNote:numbers:"

    /** The Settings sheet (its scrim and sheet), its title, and its hint row. */
    const val SETTINGS_SHEET = "guide:settings"
    const val SETTINGS_TITLE = "guide:settings:title"
    const val SETTINGS_HINT = "guide:settings:hint"

    /** The help well above the Settings sheet's hint row: the focused row's explainer, or its locked note (#1105). */
    const val SETTINGS_HELP = "guide:settings:help"

    /** The Settings sheet's choice rows: Appearance, Screen fit, 4:3 picture frame, channel change, volume (#498). */
    const val SETTINGS_APPEARANCE = "guide:settings:appearance"
    const val SETTINGS_SCREEN_FIT = "guide:settings:screenFit"
    const val SETTINGS_BACKDROP = "guide:settings:backdrop"
    const val SETTINGS_FOUR_BY_THREE = "guide:settings:fourByThree"
    const val SETTINGS_CRT = "guide:settings:crt"
    const val SETTINGS_CORNER_LOGO = "guide:settings:cornerLogo"
    const val SETTINGS_FILLER = "guide:settings:filler"

    /** The Filler between shows screens (#1884): the sheet, a mode or library radio row, and the library entry row. */
    const val FILLER_SHEET = "guide:filler:sheet"
    const val FILLER_LIBRARY_ENTRY = "guide:filler:libraryEntry"
    const val FILLER_POSITION = "guide:filler:position"

    const val FILLER_RADIO = "guide:filler:radio"

    const val REFRESH_FAILED = "guide:refreshFailed"
    const val SETTINGS_CHANNEL_CHANGE = "guide:settings:channelChange"
    const val SETTINGS_LEVELLING = "guide:settings:levelling"
    const val SETTINGS_DEFAULT_VERSION = "guide:settings:defaultVersion"
    const val SETTINGS_VERSION_MODE = "guide:settings:versionMode"
    const val SETTINGS_VERSION_LIMIT = "guide:settings:versionLimit"

    /** The Kids Mode row (#789) and the Change PIN row of the Settings sheet. */
    const val SETTINGS_KIDS_MODE = "guide:settings:kidsMode"

    /** The Cap row of the Settings sheet (#1151): Tots, Kids or Teens under Family Mode. */
    const val SETTINGS_KIDS_CAP = "guide:settings:kidsCap"
    const val SETTINGS_CHANGE_PIN = "guide:settings:changePin"
    const val SETTINGS_REMOVE_PIN = "guide:settings:removePin"
    const val SETTINGS_TURN_OFF_FAMILY = "guide:settings:turnOffFamily"

    /** The question before Remove PIN or Turn off Family Mode (#1296): its sheet, title, text, hint and a choice. */
    const val FAMILY_QUESTION = "guide:familyQuestion"
    const val FAMILY_QUESTION_TITLE = "guide:familyQuestion:title"
    const val FAMILY_QUESTION_TEXT = "guide:familyQuestion:text"
    const val FAMILY_QUESTION_HINT = "guide:familyQuestion:hint"

    /** The Lineup changes row (#991) of the Settings sheet. */
    const val SETTINGS_CHANGES = "guide:settings:changes"

    /** The Tune timings row (#553) of the Settings sheet. */
    const val SETTINGS_TUNE_TIMINGS = "guide:settings:tuneTimings"

    /** The Hours of operation row (#789, Pro) of the Settings sheet. */
    const val SETTINGS_HOURS = "guide:settings:hours"

    /** The Pro row (#99): the purchase screen, or Support StationBreak in a build with no store. */
    const val SETTINGS_PRO = "guide:settings:pro"

    /** The line under a Settings row that Kids Mode has switched off, and the one in the menu sheet. */
    internal fun settingsLocked(row: SettingsRow): String = settingsRow(row) + ":locked"

    const val MENU_LOCKED = "guide:menuLocked"

    /** The Kids Mode PIN pad over the Settings sheet: its sheet, title, prompt, dots, notice and hint row. */
    const val KIDS_PIN = "guide:kidsPin"
    const val KIDS_PIN_TITLE = "guide:kidsPin:title"

    /** The line under a cap pad's title saying which channels the cap being set keeps. */
    const val KIDS_PIN_CAP_LINE = "guide:kidsPin:capLine"
    const val KIDS_PIN_PROMPT = "guide:kidsPin:prompt"
    const val KIDS_PIN_DOTS = "guide:kidsPin:dots"
    const val KIDS_PIN_NOTICE = "guide:kidsPin:notice"
    const val KIDS_PIN_HINT = "guide:kidsPin:hint"

    /** The reset of a forgotten PIN: its sheet, title, steps, code, status line and hint row. */
    const val KIDS_RESET = "guide:kidsReset"
    const val KIDS_RESET_TITLE = "guide:kidsReset:title"
    const val KIDS_RESET_STEPS = "guide:kidsReset:steps"
    const val KIDS_RESET_CODE = "guide:kidsReset:code"
    const val KIDS_RESET_STATUS = "guide:kidsReset:status"
    const val KIDS_RESET_HINT = "guide:kidsReset:hint"

    /** The Libraries row of the Settings sheet: OK shows Settings, Libraries (spec 26). */
    const val SETTINGS_LIBRARIES = "guide:settings:libraries"

    /** The Update library row of the Settings sheet: OK updates the library now (spec 26). */
    const val SETTINGS_SYNC_NOW = "guide:settings:syncNow"

    /** The line under Update library: updating, when it last updated, or why it failed. */
    const val SETTINGS_SYNC_STATUS = "guide:settings:syncStatus"

    /** The Sign out row of the Settings sheet: OK asks whether to sign out of this TV (#336). */
    const val SETTINGS_SIGN_OUT = "guide:settings:signOut"

    /** The Send crash reports row of the Settings sheet (#96); there only in a build with an endpoint. */
    const val SETTINGS_CRASH_REPORTS = "guide:settings:crashReports"

    /** The User guide row of the Settings sheet (#1105): OK shows the QR screen. */
    const val SETTINGS_USER_GUIDE = "guide:settings:userGuide"

    /** The user guide screen (#1105): its sheet, title, the QR picture, the address as text, and the hint row. */
    const val USER_GUIDE = "guide:userGuide"
    const val USER_GUIDE_TITLE = "guide:userGuide:title"
    const val USER_GUIDE_QR = "guide:userGuide:qr"
    const val USER_GUIDE_URL = "guide:userGuide:url"
    const val USER_GUIDE_HINT = "guide:userGuide:hint"

    /** The tag of the Settings sheet's [row]. */
    @Suppress("CyclomaticComplexMethod") // One branch for each row, exhaustive so a new row cannot go unworded.
    internal fun settingsRow(row: SettingsRow): String =
        when (row) {
            SettingsRow.Appearance -> SETTINGS_APPEARANCE

            SettingsRow.ScreenFit -> SETTINGS_SCREEN_FIT

            SettingsRow.Backdrop -> SETTINGS_BACKDROP

            SettingsRow.FourByThree -> SETTINGS_FOUR_BY_THREE

            SettingsRow.Crt -> SETTINGS_CRT

            SettingsRow.CornerLogo -> SETTINGS_CORNER_LOGO

            SettingsRow.Filler -> SETTINGS_FILLER

            SettingsRow.ChannelChange, SettingsRow.VolumeLevelling, SettingsRow.DefaultVersion,
            SettingsRow.VersionMode, SettingsRow.VersionLimit,
            -> playbackRowTag(row)

            SettingsRow.KidsMode, SettingsRow.KidsCap, SettingsRow.ChangePin, SettingsRow.RemovePin,
            SettingsRow.TurnOffFamily,
            -> familyRowTag(row)

            SettingsRow.Hours -> SETTINGS_HOURS

            SettingsRow.Pro -> SETTINGS_PRO

            SettingsRow.Libraries -> SETTINGS_LIBRARIES

            SettingsRow.SyncNow -> SETTINGS_SYNC_NOW

            SettingsRow.Changes -> SETTINGS_CHANGES

            SettingsRow.SignOut -> SETTINGS_SIGN_OUT

            SettingsRow.CrashReports -> SETTINGS_CRASH_REPORTS

            SettingsRow.UserGuide -> SETTINGS_USER_GUIDE

            SettingsRow.TuneTimings -> SETTINGS_TUNE_TIMINGS
        }

    /** The value a choice [row] shows on its right. */
    internal fun settingsValue(row: SettingsRow): String = settingsRow(row) + ":value"

    /** The hub's row for the Settings sheet's [group]. */
    internal fun settingsCategory(group: SettingsGroup): String = "guide:settings:category:${group.name.lowercase()}"

    /** The hub's Library and Account rows, as the app's navigation test names them. */
    const val SETTINGS_CATEGORY_LIBRARY = "guide:settings:category:library"
    const val SETTINGS_CATEGORY_ACCOUNT = "guide:settings:category:account"

    /** The breadcrumb over a category's title. */
    const val SETTINGS_BREADCRUMB = "guide:settings:breadcrumb"

    /** The Exit row of the menu sheet. */
    const val EXIT_BUTTON = "guide:exitButton"

    /** The cell of [channel] that starts at [startMs]. */
    fun cell(
        channel: ChannelId,
        startMs: Long,
    ) = "guide:cell:${channel.value}:$startMs"

    /** The "•••" a cell too short for a title writes. */
    fun cellDots(
        channel: ChannelId,
        startMs: Long,
    ) = "guide:cellDots:${channel.value}:$startMs"

    /** The text written in that cell, when it has room for any. */
    fun cellText(
        channel: ChannelId,
        startMs: Long,
    ) = "guide:cellText:${channel.value}:$startMs"

    /** The second line ("S1 E19") of that cell, for an episode whose cell has room for it. */
    fun cellSecondLine(
        channel: ChannelId,
        startMs: Long,
    ) = "guide:cellSecondLine:${channel.value}:$startMs"

    /** The one label over the run of short programmes of [channel] that starts at [startMs]. */
    fun runLabel(
        channel: ChannelId,
        startMs: Long,
    ) = "guide:runLabel:${channel.value}:$startMs"

    /** That label's title. */
    fun runLabelTitle(
        channel: ChannelId,
        startMs: Long,
    ) = "guide:runLabelTitle:${channel.value}:$startMs"

    /** That label's count (" · 12"). */
    fun runLabelCount(
        channel: ChannelId,
        startMs: Long,
    ) = "guide:runLabelCount:${channel.value}:$startMs"

    /** The channel mark in the plate of [channel]. */
    fun channelMark(channel: ChannelId) = "guide:channelMark:${channel.value}"
}

// The Family Mode section's own rows, apart so that settingsRow stays under the complexity limit.
private fun familyRowTag(row: SettingsRow): String =
    when (row) {
        SettingsRow.KidsMode -> GuideTags.SETTINGS_KIDS_MODE
        SettingsRow.KidsCap -> GuideTags.SETTINGS_KIDS_CAP
        SettingsRow.RemovePin -> GuideTags.SETTINGS_REMOVE_PIN
        SettingsRow.TurnOffFamily -> GuideTags.SETTINGS_TURN_OFF_FAMILY
        else -> GuideTags.SETTINGS_CHANGE_PIN
    }

// The Playback section's own rows, apart so that settingsRow stays under the complexity limit.
private fun playbackRowTag(row: SettingsRow): String =
    when (row) {
        SettingsRow.ChannelChange -> GuideTags.SETTINGS_CHANNEL_CHANGE
        SettingsRow.VolumeLevelling -> GuideTags.SETTINGS_LEVELLING
        SettingsRow.VersionMode -> GuideTags.SETTINGS_VERSION_MODE
        SettingsRow.VersionLimit -> GuideTags.SETTINGS_VERSION_LIMIT
        else -> GuideTags.SETTINGS_DEFAULT_VERSION
    }
