// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.server

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.screenBody
import tv.stationbreak.feature.onboarding.FieldKeyboard
import tv.stationbreak.feature.onboarding.R
import tv.stationbreak.feature.onboarding.RemoteAppTip
import tv.stationbreak.feature.onboarding.SetupColumn
import tv.stationbreak.feature.onboarding.SetupScaffold
import tv.stationbreak.feature.onboarding.StepHeadline
import tv.stationbreak.feature.onboarding.TvTextField
import tv.stationbreak.feature.onboarding.serverProductName
import tv.stationbreak.feature.onboarding.trust.TrustScreen

// Sizes only this screen uses.
private const val TOP_OFFSET = 0.1f

/**
 * The server screen as the app shows it. Back is the platform's: from this root screen it leaves the app, and it
 * cancels the cleartext dialog while that is open.
 */
@Composable
fun ServerDestination(
    onContinue: () -> Unit,
    showStep: Boolean = false,
    onSignInWithPlex: (() -> Unit)? = null,
) {
    val viewModel: ServerViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ServerScreen(
        state = state,
        showStep = showStep,
        onSignInWithPlex = onSignInWithPlex,
        onInputChange = viewModel::onInputChange,
        onTest = viewModel::onTest,
        onCancel = viewModel::onCancel,
        onEditAddress = viewModel::onEditAddress,
        onConfirmCleartext = viewModel::onConfirmCleartext,
        onDismissCleartext = viewModel::onDismissCleartext,
        onTrustCertificate = viewModel::onTrustCertificate,
        onDontTrust = viewModel::onDontTrust,
        onContinue = { connected ->
            // The server goes to sign-in in memory (see ServerHandOff), never through the route or saved state.
            viewModel.onContinue(connected)
            onContinue()
        },
    )
}

/** The stateless screen: everything it shows comes from [state], and every action goes back out as a callback. */
@Suppress("LongMethod", "LongParameterList") // One screen's layout and its callbacks; splitting hides the focus flow.
@OptIn(ExperimentalComposeUiApi::class) // FocusProperties.enter: the row is entered at Test (#1605).
@Composable
internal fun ServerScreen(
    state: ServerUiState,
    onInputChange: (String) -> Unit,
    onTest: () -> Unit,
    onCancel: () -> Unit,
    onEditAddress: () -> Unit,
    onConfirmCleartext: () -> Unit,
    onDismissCleartext: () -> Unit,
    onTrustCertificate: () -> Unit,
    onDontTrust: () -> Unit,
    onContinue: (ConnectedServer) -> Unit,
    modifier: Modifier = Modifier,
    showStep: Boolean = false,
    onSignInWithPlex: (() -> Unit)? = null,
) {
    val focus = remember { ServerFocus() }
    val phase = state.phase
    FocusFollowsPhase(phase, focus)
    val runTest = {
        // A blank field gives the same state again, which StateFlow drops, so the field would not get focus back from
        // the state alone. Take it here.
        if (state.input.isBlank()) focus.field.requestFocus()
        onTest()
    }

    SetupScaffold(serverCue(phase), modifier, covered = serverCovered(phase)) { contentPadding ->
        // The safe area (overscan), Stan's column taking the end side. The content starts at a fixed height, so
        // the headline and the field don't move when a result appears below them, unless the result would not fit
        // below it: then the top gap closes up to the safe area (fitTop) rather than push the headline off (#1605).
        // The page scrolls if a large font or a long error doesn't fit; the padding is inside the scroll area.
        SetupColumn(
            contentPadding,
            TOP_OFFSET,
            pinned = {
                StepHeadline(
                    headline =
                        stringResource(R.string.server_headline, serverProductName()),
                    step = if (showStep) 1 else null,
                )
            },
        ) {
            ServerHelp(phase)
            AddressField(
                value = state.input,
                onValueChange = onInputChange,
                onGo = runTest,
                fieldFocus = focus.field,
                error = (phase as? ServerPhase.InvalidInput)?.let { stringResource(it.copy.message) },
            )
            (phase as? ServerPhase.InvalidInput)?.let { FieldError(it.copy) }
            // Side by side, so the Plex button costs no row of its own and a result below still fits (#1605).
            // Down from the field enters the row at Test, not at whichever button is nearer.
            Row(
                modifier = Modifier.focusProperties { enter = { focus.test } }.focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(Gap),
            ) {
                ServerButton(
                    label = R.string.server_test,
                    onClick = runTest,
                    enabled = phase != ServerPhase.Testing,
                    modifier = Modifier.focusRequester(focus.test).testTag(ServerTags.TEST),
                )
                // Plex has no address to test: it signs in with a code (behind the default-off Plex switch). Once Test
                // has found a Jellyfin or Emby server it is not offered; editing the address brings it back (#1624).
                if (onSignInWithPlex != null && phase !is ServerPhase.Connected) {
                    ServerButton(
                        label = R.string.server_sign_in_with_plex,
                        onClick = onSignInWithPlex,
                        modifier = Modifier.focusRequester(focus.plex).testTag(ServerTags.SIGN_IN_WITH_PLEX),
                    )
                }
            }
            if (phase == ServerPhase.NotTrusted) NotTrustedNotice()
            if (phase == ServerPhase.PlexFound) PlexFoundNotice()
            if (phase == ServerPhase.Testing) {
                TestingStatus()
                ServerButton(
                    label = R.string.server_cancel,
                    onClick = onCancel,
                    modifier = Modifier.focusRequester(focus.cancel).testTag(ServerTags.CANCEL),
                )
            }
            if (phase is ServerPhase.Connected) {
                ConnectedPanel(phase, focus.continueButton) {
                    onContinue(ConnectedServer(phase.server, phase.acknowledgement))
                }
            }
            if (phase is ServerPhase.Failed) {
                ErrorPanel(
                    phase = phase,
                    actionFocus = focus.action,
                    onRetry = onTest,
                    onEditAddress = {
                        onEditAddress()
                        focus.field.requestFocus()
                    },
                )
            }
        }
    }

    if (phase is ServerPhase.ConfirmCleartext) {
        CleartextDialog(
            byFallback = phase.server.resolvedByFallback,
            onConfirm = onConfirmCleartext,
            onCancel = onDismissCleartext,
        )
    }
    if (phase is ServerPhase.TrustRequired) {
        // Its own screen over this one: Don't trust has default focus, and Back is Don't trust (spec 05, Unit 3).
        TrustScreen(
            prompt = phase.prompt,
            serverAddress = phase.input,
            onTrust = onTrustCertificate,
            onDontTrust = onDontTrust,
        )
    }
}

/** The help line and the tip; once an error is up they give way (the tube's opening is short). */
@Composable
private fun ServerHelp(phase: ServerPhase) {
    if (phase is ServerPhase.Failed) return
    Text(
        text = stringResource(R.string.server_help, serverProductName()),
        style = MaterialTheme.typography.screenBody,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    RemoteAppTip(ServerTags.TIP)
}

/** The focus targets on the server screen. */
private class ServerFocus {
    val field = FocusRequester()
    val test = FocusRequester()
    val cancel = FocusRequester()
    val continueButton = FocusRequester()
    val action = FocusRequester()
    val plex = FocusRequester()
}

/**
 * The screen opens with the field focused. After that, focus follows the phase: Cancel while testing, Continue on
 * success, the next-step action on an error (spec 05, Adorabelle's defaults for the gaps). Cancelling a Test or the
 * cleartext dialog lands on Test. Leaving an error or a success (editing the address, Edit address) is the user's own
 * move, so focus is left alone.
 */
@Composable
private fun FocusFollowsPhase(
    phase: ServerPhase,
    focus: ServerFocus,
) {
    var shown by remember { mutableStateOf<Class<*>?>(null) }
    LaunchedEffect(phase::class.java) {
        val previous = shown
        shown = phase::class.java
        when (phase) {
            ServerPhase.Testing -> focus.cancel.requestFocus()

            is ServerPhase.Connected -> focus.continueButton.requestFocus()

            ServerPhase.PlexFound -> focus.plex.requestFocus()

            is ServerPhase.Failed -> focus.action.requestFocus()

            is ServerPhase.InvalidInput -> focus.field.requestFocus()

            ServerPhase.Idle -> focusAfterIdle(previous, focus)

            // The user refused a certificate: focus stays where the dialog was opened from, on Test.
            ServerPhase.NotTrusted -> focus.test.requestFocus()

            is ServerPhase.ConfirmCleartext, is ServerPhase.TrustRequired -> Unit
        }
    }
}

private fun focusAfterIdle(
    previous: Class<*>?,
    focus: ServerFocus,
) {
    when (previous) {
        null -> focus.field.requestFocus()

        ServerPhase.Testing::class.java,
        ServerPhase.ConfirmCleartext::class.java,
        ServerPhase.TrustRequired::class.java,
        -> focus.test.requestFocus()

        else -> Unit
    }
}

/**
 * The address box: the shared remote-friendly field with the URI keyboard. Done on the keyboard ends editing and
 * [onGo] runs Test.
 */
@Composable
private fun AddressField(
    value: String,
    onValueChange: (String) -> Unit,
    onGo: () -> Unit,
    fieldFocus: FocusRequester,
    error: String?,
) {
    TvTextField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.server_address_label),
        hint = stringResource(R.string.server_address_hint),
        fieldTag = ServerTags.FIELD,
        inputTag = ServerTags.FIELD_INPUT,
        keyboardOptions = FieldKeyboard.Address,
        onImeAction = onGo,
        modifier = Modifier.focusRequester(fieldFocus),
        error = error,
    )
}
