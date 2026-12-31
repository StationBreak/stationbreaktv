// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.settings.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.store.ProOffer
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.SetKeyHintRow
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.SettingsSheet
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.SlateScaffold
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.rememberSlateBackdrop
import tv.stationbreak.core.ui.setTitle
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.core.ui.stan.StanHost
import tv.stationbreak.core.ui.stan.StanMood
import tv.stationbreak.core.ui.stan.StanPalette
import tv.stationbreak.feature.settings.ProChoice
import tv.stationbreak.feature.settings.ProResult
import tv.stationbreak.feature.settings.ProState
import tv.stationbreak.feature.settings.ProViewModel
import tv.stationbreak.feature.settings.R
import tv.stationbreak.core.ui.R as UiR

private val LineGap = 6.dp

/**
 * StationBreak Pro (#99), drawn by its host over what the viewer came from (the guide's Settings sheet, or the Channels
 * screen when a Pro action was chosen), in the sheet's place and with its look. In a build that sells Pro it shows what
 * Pro adds, the store's price, Buy and Restore purchases and how each ended; with Pro owned it says so and offers
 * neither. A build with no store (the GitHub build, always unlocked) shows a Support StationBreak page: the project's
 * address as text. It never opens by itself and nothing prompts for it: a viewer reaches it from the Settings row or by
 * choosing a Pro action.
 *
 * Keys: Up and Down move between Buy and Restore purchases, OK starts the focused one, Back calls [onDone] once and the
 * host closes the screen, returning to where the viewer was.
 */
@Composable
fun ProDestination(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ProViewModel = hiltViewModel()
    ProRoot(viewModel, onDone, modifier)
}

/** [ProDestination] without Hilt, so a test can bring its own ViewModel. */
@Composable
internal fun ProRoot(
    viewModel: ProViewModel,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(viewModel) {
        viewModel.open()
        onDispose {}
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val keys = remember { FocusRequester() }
    LaunchedEffect(keys) { keys.requestFocus() }
    val done by rememberUpdatedState(onDone)
    val actions = remember(viewModel) { ListActions(viewModel::move, viewModel::select) { done() } }
    ProScreen(
        state,
        modifier
            .focusRequester(keys)
            .onKeyEvent { listScreenKey(it, actions::pad) }
            .focusable(),
    )
}

/** The screen as [state] has it: Pro's page in the slate tube for a store build, the Support sheet for the others. */
@Composable
internal fun ProScreen(
    state: ProState,
    modifier: Modifier = Modifier,
) {
    if (state.offer is ProOffer.Support) SupportSheet(state, modifier) else ProSlate(state, modifier)
}

// Support StationBreak (Q4): the app's left panel over the guide, in the set's sheet look.
@Composable
private fun SupportSheet(
    state: ProState,
    modifier: Modifier,
) {
    val offer = state.offer as ProOffer.Support
    SettingsSheet(SetSheet.Width, modifier.testTag(SettingsTags.PRO), scrim = false) {
        SetSheetHeader(
            stringResource(R.string.settings_support_title),
            titleModifier = Modifier.testTag(SettingsTags.PRO_TITLE),
        )
        Column(
            Modifier.padding(horizontal = SheetMeasures.RowTextPadding, vertical = LineGap),
            verticalArrangement = Arrangement.spacedBy(LineGap),
        ) {
            SupportLines(offer.url)
        }
        Spacer(Modifier.weight(1f))
        SetKeyHintRow(
            proHint(state),
            Modifier.padding(start = SheetMeasures.RowTextPadding).testTag(SettingsTags.PRO_HINT),
        )
    }
}

// StationBreak Pro (Q5): a left column inside the large slate tube, over the backdrop.
@Composable
private fun ProSlate(
    state: ProState,
    modifier: Modifier,
) {
    val day = LocalSetColors.current === SetColors.Day
    SlateScaffold(modifier.testTag(SettingsTags.PRO), day = day, backdrop = rememberSlateBackdrop(), signOff = false) {
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = SlateInset)
                .width(SlateColumnWidth),
            verticalArrangement = Arrangement.spacedBy(LineGap),
        ) {
            Text(
                stringResource(R.string.settings_pro_title),
                Modifier.testTag(SettingsTags.PRO_TITLE).semantics { heading() },
                style = setTitle(TypeScale.Title, FontWeight.Bold),
                color = LocalSetColors.current.textPrimary,
                maxLines = 1,
            )
            StoreLines(state)
            if (state.actionable) {
                Column(verticalArrangement = Arrangement.spacedBy(SheetMeasures.RowGap)) {
                    if (state.canBuy) {
                        Answer(
                            stringResource(R.string.settings_pro_buy),
                            SettingsTags.PRO_BUY,
                            focused = state.focus == ProChoice.Buy,
                        )
                    }
                    Answer(
                        stringResource(R.string.settings_pro_restore),
                        SettingsTags.PRO_RESTORE,
                        focused = state.focus == ProChoice.Restore,
                    )
                }
            }
        }
        // Stan, small, bottom right (Q5): decoration with no line, so the screen's own text says everything.
        StanHost(
            StanMood.Idle,
            line = null,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = SlateInset, bottom = SlateInset)
                    .testTag(SettingsTags.PRO_STAN),
            palette = if (day) StanPalette.Paper else StanPalette.Dark,
        )
        SetKeyHintRow(
            proHint(state),
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = SlateInset, bottom = SlateInset)
                .testTag(SettingsTags.PRO_HINT),
        )
    }
}

// Where the column sits in the tube's opening, and how wide it is.
private val SlateInset = 40.dp
private val SlateColumnWidth = 420.dp

@Composable
private fun SupportLines(url: String) {
    Line(stringResource(R.string.settings_support_body), SettingsTags.SUPPORT_BODY, TypeScale.LegacyMin)
    // The address as text (a TV has no browser to open it in), in the stronger colour so it reads as the point.
    Text(
        url,
        Modifier.testTag(SettingsTags.SUPPORT_URL),
        style = setUi(TypeScale.LegacyMin, FontWeight.Bold),
        color = LocalSetColors.current.textPrimary,
    )
    Line(stringResource(R.string.settings_support_note), SettingsTags.SUPPORT_NOTE, TypeScale.Min)
}

@Composable
private fun StoreLines(state: ProState) {
    val result = state.result?.let { stringResource(resultText(it)) }
    val status =
        when {
            state.busy -> stringResource(R.string.settings_pro_working)
            state.locked -> stringResource(R.string.settings_pro_kids)
            else -> result
        }
    if (state.owned) {
        Line(stringResource(R.string.settings_pro_owned), SettingsTags.PRO_OWNED, TypeScale.LegacyMin)
    } else {
        Line(stringResource(R.string.settings_pro_intro), SettingsTags.PRO_ADDS, TypeScale.LegacyMin)
        for (line in ADDS) Line(stringResource(line), SettingsTags.PRO_ADDS, TypeScale.Min)
        val price = state.price?.let { stringResource(R.string.settings_pro_price, it) }
        Line(
            price ?: stringResource(R.string.settings_pro_price_unknown),
            SettingsTags.PRO_PRICE,
            TypeScale.LegacyMin,
        )
    }
    if (status != null) {
        // The one live region: what happened after a choice.
        Line(
            status,
            SettingsTags.PRO_STATUS,
            TypeScale.LegacyMin,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private val ADDS =
    listOf(
        R.string.settings_pro_adds_channels,
        R.string.settings_pro_adds_reset,
        R.string.settings_pro_adds_custom,
        R.string.settings_pro_adds_hours,
        R.string.settings_pro_adds_picture,
        R.string.settings_pro_adds_titles,
    )

private fun resultText(result: ProResult): Int =
    when (result) {
        ProResult.Bought -> R.string.settings_pro_bought
        ProResult.AlreadyOwned -> R.string.settings_pro_already_owned
        ProResult.Cancelled -> R.string.settings_pro_cancelled
        ProResult.Pending -> R.string.settings_pro_pending
        ProResult.Confirming -> R.string.settings_pro_confirming
        ProResult.Failed -> R.string.settings_pro_failed
        ProResult.Restored -> R.string.settings_pro_restored
        ProResult.NothingToRestore -> R.string.settings_pro_nothing_to_restore
        ProResult.RestoreFailed -> R.string.settings_pro_restore_failed
    }

// OK chooses while an action can start; Back always leaves.
@Composable
private fun proHint(state: ProState): List<KeyHintPair> {
    val ok = stringResource(UiR.string.hint_key_ok)
    val back = stringResource(UiR.string.hint_key_back)
    val leave = stringResource(UiR.string.hint_close)
    return if (state.actionable && !state.busy) {
        listOf(KeyHintPair(ok, stringResource(UiR.string.hint_choose), round = true), KeyHintPair(back, leave))
    } else {
        listOf(KeyHintPair(back, leave))
    }
}
