// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.LeftSheet
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetKeyHintRow
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.SheetLook
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.mark.ChannelMark
import tv.stationbreak.core.ui.mark.LocalMarkCache
import tv.stationbreak.core.ui.mark.markInitialsOf
import tv.stationbreak.core.ui.mark.variantForTint
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.guide.GuideMenuEntry
import tv.stationbreak.feature.guide.GuideRow
import tv.stationbreak.feature.guide.GuideSnapshot
import tv.stationbreak.feature.guide.R
import tv.stationbreak.feature.guide.aboutRow
import tv.stationbreak.feature.guide.titleCell
import tv.stationbreak.core.ui.R as UiR

// The menu rows are the Settings hub's (SPEC Q24): 46 dp, with a sub-line under the title.
private val MenuRowHeight = 46.dp
private val LogoBayWidth = 46.dp
private val LogoBayHeight = 26.dp
private val LogoBayRadius = 5.dp
private const val MARK_SCALE_X = 46f / 50f
private const val MARK_SCALE_Y = 26f / 28f

// A row Kids Mode has switched off is drawn dimmer, as in the Settings sheet.
private const val INERT_ALPHA = 0.55f

/**
 * The menu sheet over the guide, when it is open: not over the Settings sheet it opened ([settingsClosed] false),
 * which stands in its place. Whether it is open and what Back does in it are states of their own, so a move on the grid
 * recomposes nothing here; only the sheet opening or closing does.
 */
@Composable
internal fun GuideMenuSheetHost(
    shown: State<GuideSnapshot>,
    settingsClosed: Boolean,
    kidsOn: Boolean = false,
    onDemand: OnDemandEntry = OnDemandEntry.Hidden,
) {
    val open by remember(shown) { derivedStateOf { shown.value.menu != null } }
    val backLeaves by remember(shown) { derivedStateOf { shown.value.menuByBack || shown.value.noLibraries } }
    val menuOf: () -> GuideMenuEntry? = remember(shown) { { shown.value.menu } }
    val aboutOf: () -> GuideRow? = remember(shown) { { shown.value.aboutRow() } }
    val titleOf: () -> String? =
        remember(shown) {
            {
                shown.value
                    .titleCell()
                    ?.info
                    ?.title
            }
        }
    if (open && settingsClosed) {
        GuideMenuSheet(menuOf, backLeaves, aboutOf, titleOf, kidsOn = kidsOn, onDemand = onDemand)
    }
}

/**
 * The menu sheet (SPEC Q24): the Settings panel's look, a "Menu" header and the rows Channels, Settings and Exit (and
 * About and Hide or move while the focus is on a channel or a programme), each a Set row with a sub-line. The guide's
 * focus is its own (model-driven), so the rows take no Compose focus. [menuOf] says which row the guide's focus is on,
 * and [backLeaves] whether Back leaves live TV from the sheet or closes it; the sheet is only composed while the row is
 * not null. Each row is told to a screen reader as selected only while the focus is on it. With Kids Mode [kidsOn]
 * the rows that edit the lineup (About, Channels) are drawn inert, and under the rows a line says why while the focus
 * is on one of them (#789).
 */
@Suppress("LongParameterList") // The entries' readers, the back step, Kids Mode and On Demand.
@Composable
internal fun GuideMenuSheet(
    menuOf: () -> GuideMenuEntry?,
    backLeaves: Boolean,
    aboutOf: () -> GuideRow? = { null },
    titleOf: () -> String? = { null },
    kidsOn: Boolean = false,
    onDemand: OnDemandEntry = OnDemandEntry.Hidden,
) {
    val about by remember(aboutOf) { derivedStateOf(aboutOf) }
    val title by remember(titleOf) { derivedStateOf(titleOf) }
    val locked = stringResource(R.string.guide_kids_locked)
    val onLocked by remember(menuOf, kidsOn) {
        derivedStateOf { kidsOn && menuOf()?.editsLineup == true }
    }
    val what = stringResource(if (backLeaves) R.string.guide_hint_exit else UiR.string.hint_close)
    LeftSheet(
        SetSheet.Width,
        Modifier.testTag(GuideTags.MENU_SCRIM),
        sheetModifier = Modifier.testTag(GuideTags.MENU_SHEET),
        look = SheetLook.Set,
    ) {
        SetSheetHeader(stringResource(R.string.guide_menu_header))
        Spacer(Modifier.size(SheetMeasures.InnerPadding))
        MenuRows(menuOf, about, title, kidsOn, locked, onDemand)
        if (onLocked) {
            Text(
                text = locked,
                modifier =
                    Modifier
                        .padding(start = SheetMeasures.RowTextPadding, top = SheetMeasures.RowGap * 2)
                        .testTag(GuideTags.MENU_LOCKED),
                style = setUi(TypeScale.Min, FontWeight.Medium),
                color = LocalSetColors.current.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.weight(1f))
        MenuHint(what)
    }
}

/** The sheet's rows, in order; About and Hide or move only when there is a channel or a programme to act on. */
@Suppress("LongParameterList") // The entries' readers, Kids Mode and its line, and On Demand.
@Composable
private fun MenuRows(
    menuOf: () -> GuideMenuEntry?,
    about: GuideRow?,
    title: String?,
    kidsOn: Boolean,
    locked: String,
    onDemand: OnDemandEntry,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SheetMeasures.RowGap)) {
        // On Demand (#1920), first: there once it is offered, with a PRO chip for a viewer without Pro.
        if (onDemand != OnDemandEntry.Hidden) {
            MenuRow(
                stringResource(R.string.guide_menu_on_demand),
                stringResource(R.string.guide_menu_on_demand_sub),
                GuideTags.ON_DEMAND_BUTTON,
                trail = { if (onDemand == OnDemandEntry.WithPro) ProChip() },
            ) { menuOf() == GuideMenuEntry.OnDemand }
        }
        // The focused channel's own properties, first: there with a grid only.
        about?.let { row ->
            MenuRow(
                stringResource(R.string.guide_menu_about, row.name),
                stringResource(R.string.guide_menu_about_sub, row.number),
                GuideTags.ABOUT_BUTTON,
                locked.takeIf { kidsOn },
                trail = { LogoBay(row) },
            ) { menuOf() == GuideMenuEntry.About }
        }
        // The focused program's chip (#991): there only while the focus is on a program of the grid.
        title?.let { name ->
            MenuRow(
                stringResource(R.string.guide_menu_title, name),
                stringResource(R.string.guide_menu_title_sub),
                GuideTags.TITLE_BUTTON,
                locked.takeIf { kidsOn },
            ) { menuOf() == GuideMenuEntry.Title }
        }
        MenuRow(
            stringResource(R.string.guide_channels_button),
            stringResource(R.string.guide_menu_channels_sub),
            GuideTags.CHANNELS_BUTTON,
            locked.takeIf { kidsOn },
        ) { menuOf() == GuideMenuEntry.Channels }
        MenuRow(
            stringResource(R.string.guide_settings_button),
            stringResource(R.string.guide_menu_settings_sub),
            GuideTags.SETTINGS_BUTTON,
        ) { menuOf() == GuideMenuEntry.Settings }
        MenuRow(
            stringResource(R.string.guide_exit_button),
            stringResource(R.string.guide_menu_exit_sub),
            GuideTags.EXIT_BUTTON,
            chevron = false,
        ) { menuOf() == GuideMenuEntry.Exit }
    }
}

/** The footer: OK opens a row, Back does [what]. */
@Composable
private fun MenuHint(what: String) {
    val ok = stringResource(UiR.string.hint_key_ok)
    val open = stringResource(R.string.guide_hint_open)
    val back = stringResource(UiR.string.hint_key_back)
    SetKeyHintRow(
        listOf(KeyHintPair(ok, open, round = true), KeyHintPair(back, what)),
        Modifier.padding(start = SheetMeasures.RowTextPadding).testTag(GuideTags.MENU_HINT),
    )
}

/**
 * One row of the menu sheet: [title] over a [sub] line, a [trail] (a logo, a chip) and a chevron when it opens
 * something, in the Set row's box. The chevron is amber only while the row is focused.
 */
@Suppress("LongParameterList") // The row's texts and tag, its inert reason, its trail and the focus reader.
@Composable
private fun MenuRow(
    title: String,
    sub: String,
    tag: String,
    inertBecause: String? = null,
    chevron: Boolean = true,
    trail: @Composable () -> Unit = {},
    focusedOf: () -> Boolean,
) {
    val focused by remember(focusedOf) { derivedStateOf(focusedOf) }
    val colors = LocalSetColors.current
    Row(
        Modifier
            .testTag(tag)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                selected = focused
                if (inertBecause != null) {
                    stateDescription = inertBecause
                    disabled()
                }
            }.alpha(if (inertBecause != null) INERT_ALPHA else 1f)
            .fillMaxWidth()
            .heightIn(min = MenuRowHeight)
            .setRowFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding),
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
                text = sub,
                style = setUi(TypeScale.Min, FontWeight.Medium),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trail()
        if (chevron) {
            Text(
                text = stringResource(R.string.guide_settings_chevron),
                style = setUi(SheetMeasures.TitleSize, FontWeight.Medium),
                color = if (focused) colors.focusAmber else colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

/** The channel's mark in its own colours in a logo bay (SPEC Q24), its initials when it has no logo. */
@Composable
private fun LogoBay(row: GuideRow) {
    val marks = LocalMarkCache.current
    val variant = variantForTint(null)
    LaunchedEffect(row.markKey, marks) { row.markKey?.let { marks?.request(listOf(it), variant) } }
    Box(
        Modifier
            .size(LogoBayWidth, LogoBayHeight)
            .background(LocalSetColors.current.logoBay, RoundedCornerShape(LogoBayRadius))
            .border(1.dp, LocalSetColors.current.seam, RoundedCornerShape(LogoBayRadius)),
        contentAlignment = Alignment.Center,
    ) {
        ChannelMark(
            row.markKey,
            markInitialsOf(row.name),
            Modifier
                .requiredSize(50.dp, 28.dp)
                .graphicsLayer {
                    scaleX = MARK_SCALE_X
                    scaleY = MARK_SCALE_Y
                }.testTag(GuideTags.MENU_ABOUT_MARK),
        )
    }
}

/** Whether the menu has an On Demand row (#1920), and whether it carries the PRO chip (a viewer without Pro). */
internal enum class OnDemandEntry { Hidden, Plain, WithPro }

/** The PRO chip (SPEC Q22): 10 sp Plus Jakarta 800 in jade, in a 1 dp jade outline, no fill. */
@Composable
private fun ProChip() {
    Text(
        text = stringResource(R.string.guide_pro_chip),
        modifier =
            Modifier
                .border(1.dp, ProChipColor, RoundedCornerShape(ProChipRadius))
                .padding(horizontal = 5.dp, vertical = 2.dp)
                .testTag(GuideTags.PRO_CHIP),
        style = setUi(ProChipSize, FontWeight.ExtraBold).copy(letterSpacing = 0.5.sp),
        color = ProChipColor,
        maxLines = 1,
    )
}

private val ProChipColor = Color(0xFF8DF3D8)
private val ProChipRadius = 3.5.dp
private val ProChipSize = 10.sp
