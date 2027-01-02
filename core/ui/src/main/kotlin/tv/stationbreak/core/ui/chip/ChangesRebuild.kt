// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi

// How much of its colour the rebuild action keeps while there is nothing to ask of it.
private const val RESTING_ALPHA = 0.6f
private val SUB_LINE_SIZE = 13.sp

/**
 * The "Rebuild rest of today" action above the Lineup changes rows (#1634): its name and, under it, where it stands.
 * It is dimmed, and says so to a screen reader, while a rebuild runs or nothing waits to be rebuilt, as OK does
 * nothing then.
 */
@Composable
internal fun RebuildAction(
    state: RebuildState,
    focused: Boolean,
) {
    val colors = LocalSetColors.current
    val spoken = rebuildSpoken(state)
    val asking = state == RebuildState.Pending
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SheetMeasures.RowMinHeight)
            .padding(bottom = SheetMeasures.RowGap)
            .alpha(if (asking) 1f else RESTING_ALPHA)
            .testTag(ChangesTags.REBUILD)
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                selected = focused
                if (!asking) disabled()
            }.setRowFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding),
    ) {
        Text(
            text = stringResource(R.string.changes_rebuild),
            style = setUi(TypeScale.Min, setRowWeight(focused)),
            color = colors.textPrimary,
            maxLines = 1,
        )
        Text(
            text = rebuildStatusText(state),
            modifier = Modifier.testTag(ChangesTags.REBUILD_STATUS),
            style = setUi(SUB_LINE_SIZE, FontWeight.Medium),
            color = colors.textSecondary,
            maxLines = 2,
        )
    }
}

/** Whether the D-pad is on the rebuild action: above the first row or, with no row, alone. */
internal fun onRebuild(step: ChangesStep): Boolean {
    val focus = (step as? ChangesStep.Rows)?.focus
    return step == ChangesStep.Empty || focus == REBUILD
}

/** What the rebuild action says of itself, as a line under its name. */
@Composable
internal fun rebuildStatusText(state: RebuildState): String =
    stringResource(
        when (state) {
            RebuildState.Pending -> R.string.changes_rebuild_pending
            RebuildState.UpToDate -> R.string.changes_rebuild_up_to_date
            RebuildState.Running -> R.string.changes_rebuild_running
        },
    )

/** The rebuild action as a screen reader says it: its name, where it stands and its place before the rows. */
@Composable
internal fun rebuildSpoken(state: RebuildState): String =
    spokenSentences(listOf(stringResource(R.string.changes_rebuild), rebuildStatusText(state)))
