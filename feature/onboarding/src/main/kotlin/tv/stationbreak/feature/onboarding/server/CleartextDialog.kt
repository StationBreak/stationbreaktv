// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.server

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Border
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.screenBody
import tv.stationbreak.feature.onboarding.R
import tv.stationbreak.feature.onboarding.RequestInitialDialogFocus

private val DialogMaxWidth = 720.dp

/**
 * The cleartext confirmation (ADR-0014). Cancel is the safe choice and has default focus; Back cancels. The fallback
 * case has its own wording.
 */
@Composable
internal fun CleartextDialog(
    byFallback: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    Dialog(onDismissRequest = onCancel) {
        RequestInitialDialogFocus(cancelFocus)
        Surface(
            modifier = Modifier.widthIn(max = DialogMaxWidth),
            shape = RoundedCornerShape(16.dp),
            colors = SurfaceDefaults.colors(),
            border = Border(BorderStroke(2.dp, MaterialTheme.colorScheme.surfaceVariant)),
        ) {
            Column(modifier = Modifier.padding(32.dp), verticalArrangement = Arrangement.spacedBy(Gap)) {
                Text(
                    text = stringResource(R.string.cleartext_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        stringResource(
                            if (byFallback) R.string.cleartext_body_fallback else R.string.cleartext_body_public,
                        ),
                    style = MaterialTheme.typography.screenBody,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    ServerButton(
                        label = R.string.cleartext_cancel,
                        onClick = onCancel,
                        modifier = Modifier.focusRequester(cancelFocus).testTag(ServerTags.CLEARTEXT_CANCEL),
                    )
                    ServerButton(
                        label = R.string.cleartext_continue,
                        onClick = onConfirm,
                        modifier = Modifier.testTag(ServerTags.CLEARTEXT_CONFIRM),
                    )
                }
            }
        }
    }
}
