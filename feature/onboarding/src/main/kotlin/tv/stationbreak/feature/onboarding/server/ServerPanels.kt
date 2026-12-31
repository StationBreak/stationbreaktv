// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.screenBody
import tv.stationbreak.core.ui.screenDetail
import tv.stationbreak.feature.onboarding.R
import tv.stationbreak.feature.onboarding.serverProductName

private const val SPINNER_DELAY_MS = 400L

@Composable
internal fun FieldError(copy: ErrorCopy) {
    Row(
        modifier = Modifier.testTag(ServerTags.FIELD_ERROR).politeLiveRegion(),
        horizontalArrangement = Arrangement.spacedBy(TightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProblemIcon()
        Text(
            text = stringResource(copy.message),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** After Don't trust or Back: one line, like an error (icon and words), saying nothing is connected and why. */
@Composable
internal fun NotTrustedNotice() {
    Row(
        modifier = Modifier.testTag(ServerTags.NOT_TRUSTED).politeLiveRegion(),
        horizontalArrangement = Arrangement.spacedBy(TightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProblemIcon()
        Text(
            text = stringResource(R.string.server_not_trusted),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** After Test on a Plex address: not an error. It says what the address is and where to go next. */
@Composable
internal fun PlexFoundNotice() {
    Text(
        text = stringResource(R.string.server_plex_found),
        style = MaterialTheme.typography.screenBody,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag(ServerTags.PLEX_FOUND).politeLiveRegion(),
    )
}

@Composable
internal fun TestingStatus() {
    // The status text is there at once; the spinner joins it if the Test takes more than about 400 ms.
    var spinnerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SPINNER_DELAY_MS)
        spinnerVisible = true
    }
    Row(
        modifier = Modifier.testTag(ServerTags.TESTING).politeLiveRegion(),
        horizontalArrangement = Arrangement.spacedBy(TightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (spinnerVisible) {
            // The text beside it says it; a description too would be read out twice.
            ProgressSpinner(contentDescription = null)
        }
        Text(
            text = stringResource(R.string.server_testing),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun ConnectedPanel(
    phase: ServerPhase.Connected,
    continueFocus: FocusRequester,
    onContinue: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.server_connected_name, phase.server.server.name),
                style = MaterialTheme.typography.screenBody,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text =
                    stringResource(
                        R.string.server_connected_version,
                        serverProductName(),
                        phase.server.server.version
                            .toString(),
                    ),
                style = MaterialTheme.typography.screenDetail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (phase.acknowledgement != null) {
                // The user accepted cleartext (ADR-0014); the panel keeps saying so (icon too, not colour alone).
                NotEncryptedNotice(ServerTags.NOT_ENCRYPTED)
            }
        }
        ServerButton(
            label = R.string.server_continue,
            onClick = onContinue,
            modifier = Modifier.focusRequester(continueFocus).testTag(ServerTags.CONTINUE),
        )
    }
}

/**
 * "Not encrypted (http)": the error colour plus the Problem icon, so it is never colour alone. Shown wherever the user
 * has accepted cleartext (ADR-0014): after Test, and on sign-in, where the password is typed.
 */
@Composable
internal fun NotEncryptedNotice(tag: String) {
    Row(
        modifier = Modifier.testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(TightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProblemIcon()
        Text(
            text = stringResource(R.string.server_connected_cleartext),
            style = MaterialTheme.typography.screenDetail,
            color = LocalSetColors.current.coralPilot,
        )
    }
}

/** A plain sentence, a small details line, and one next step (decision 5). Network errors add Edit address. */
@Composable
internal fun ErrorPanel(
    phase: ServerPhase.Failed,
    actionFocus: FocusRequester,
    onRetry: () -> Unit,
    onEditAddress: () -> Unit,
) {
    val copy = phase.copy
    val cause = ErrorCopyTable.causeText(phase.error)
    val details = detailsText(copy)
    Column(
        modifier = Modifier.testTag(ServerTags.ERROR_PANEL).politeLiveRegion(),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TightGap), verticalAlignment = Alignment.Top) {
            ProblemIcon()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = messageText(phase.error, copy),
                    style = MaterialTheme.typography.screenBody,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        if (cause.isEmpty()) {
                            details
                        } else {
                            stringResource(R.string.error_details_with_cause, details, cause)
                        },
                    style = MaterialTheme.typography.screenDetail,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
            ActionButton(copy.primary, onRetry, onEditAddress, Modifier.focusRequester(actionFocus))
            copy.secondary?.let { ActionButton(it, onRetry, onEditAddress) }
        }
    }
}

@Composable
private fun ActionButton(
    action: ErrorAction,
    onRetry: () -> Unit,
    onEditAddress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val retry = action == ErrorAction.Retry
    ServerButton(
        label = if (retry) R.string.server_retry else R.string.server_edit_address,
        onClick = if (retry) onRetry else onEditAddress,
        modifier = modifier.testTag(if (retry) ServerTags.RETRY else ServerTags.EDIT_ADDRESS),
    )
}

// stringResource takes the format arguments as a vararg, so the spread is the API's shape.
@Suppress("SpreadOperator")
@Composable
internal fun messageText(
    error: MediaServerError,
    copy: ErrorCopy,
): String {
    // The product name is the first argument of every message that takes any; the others ignore it.
    val args = ErrorCopyTable.messageFormatArgs(error, serverProductName())
    return stringResource(copy.message, *args.toTypedArray())
}

/** The details line of [copy]: plain text that names no product. Every call site uses this. */
@Composable
internal fun detailsText(copy: ErrorCopy): String = stringResource(copy.details)
