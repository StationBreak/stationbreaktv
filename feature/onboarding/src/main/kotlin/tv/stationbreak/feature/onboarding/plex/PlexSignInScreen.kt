// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.plex

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.ServerChoice
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.ui.BroadcastType
import tv.stationbreak.core.ui.screenBody
import tv.stationbreak.core.ui.stan.StanMood
import tv.stationbreak.feature.onboarding.R
import tv.stationbreak.feature.onboarding.SetupColumn
import tv.stationbreak.feature.onboarding.SetupScaffold
import tv.stationbreak.feature.onboarding.StanCue
import tv.stationbreak.feature.onboarding.StepHeadline
import tv.stationbreak.feature.onboarding.server.Gap
import tv.stationbreak.feature.onboarding.server.ProgressSpinner
import tv.stationbreak.feature.onboarding.server.ServerButton
import tv.stationbreak.feature.onboarding.server.TightGap
import tv.stationbreak.feature.onboarding.server.politeLiveRegion
import tv.stationbreak.feature.onboarding.signin.SignInResult

private const val TOP_OFFSET = 0.1f
private val CodeSize = 72.sp
private val CodeSpacing = 8.sp

/** Test tags for the Plex sign-in step, public so `app`'s instrumented tests can find its parts. */
object PlexSignInTags {
    const val CODE = "plexSignIn:code"
    const val WAITING = "plexSignIn:waiting"
    const val CANCEL = "plexSignIn:cancel"
    const val SERVER = "plexSignIn:server"
    const val SERVER_FIRST = "plexSignIn:serverFirst"
    const val TRY_AGAIN = "plexSignIn:tryAgain"
}

/**
 * "Sign in with Plex" (#1503): the code and `plex.tv/link`, a server picker when the account has several, and the
 * ways it ends. Back and Cancel stop it and go back to where it was opened from.
 *
 * @param onSignedIn the session was saved and waits in the in-memory sign-in hand-off; the library picker is next.
 * @param onBack the viewer stopped it.
 */
@Composable
fun PlexSignInDestination(
    onSignedIn: (SignInResult) -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: PlexSignInViewModel = hiltViewModel()
    val phase by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.start() }
    LaunchedEffect(viewModel) { viewModel.signedIn.collect { onSignedIn(it) } }
    PlexSignInScreen(
        phase = phase,
        onChoose = viewModel::onChoose,
        onTryAgain = viewModel::start,
        onCancel = {
            viewModel.onLeave()
            onBack()
        },
    )
}

/** The stateless screen: everything it shows comes from [phase], and every action goes back out as a callback. */
@Composable
internal fun PlexSignInScreen(
    phase: PlexPhase,
    onChoose: (ServerId) -> Unit,
    onTryAgain: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = remember { FocusRequester() }
    // The first button of each phase takes focus when the phase changes (Cancel, the first server, Try again).
    val focusable = phase != PlexPhase.SignedIn && phase != PlexPhase.Starting
    LaunchedEffect(phase::class) { if (focusable) primary.requestFocus() }
    BackHandler(enabled = phase != PlexPhase.SignedIn, onBack = onCancel)
    SetupScaffold(plexCue(phase), modifier) { contentPadding ->
        SetupColumn(contentPadding, TOP_OFFSET) {
            StepHeadline(headline = stringResource(R.string.plex_headline), step = null)
            when (phase) {
                PlexPhase.Starting -> Waiting(R.string.plex_getting_code)
                PlexPhase.SignedIn -> Waiting(R.string.plex_signed_in)
                is PlexPhase.Code -> CodePanel(phase.code, primary, onCancel)
                is PlexPhase.Choose -> ServerPicker(phase.servers, primary, onChoose, onCancel)
                PlexPhase.Expired -> Ended(R.string.plex_expired, primary, onTryAgain, onCancel)
                PlexPhase.NoServer -> Ended(R.string.plex_no_server, primary, onTryAgain, onCancel)
                is PlexPhase.Failed -> Ended(phase.copy.message, primary, onTryAgain, onCancel)
            }
        }
    }
}

private fun plexCue(phase: PlexPhase): StanCue =
    when (phase) {
        PlexPhase.Expired, PlexPhase.NoServer, is PlexPhase.Failed -> StanCue(StanMood.Shrug, null)
        PlexPhase.SignedIn -> StanCue(StanMood.Pleased, null)
        else -> StanCue(StanMood.Idle, null)
    }

@Composable
private fun Waiting(label: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(TightGap), verticalAlignment = Alignment.CenterVertically) {
        ProgressSpinner(contentDescription = null)
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CodePanel(
    code: String,
    cancelFocus: FocusRequester,
    onCancel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
        Text(
            text = stringResource(R.string.plex_link_instructions),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
        // Read out character by character, not as one word.
        val spoken = stringResource(R.string.plex_code_description, code.toList().joinToString(" "))
        Text(
            text = code,
            modifier =
                Modifier
                    .testTag(PlexSignInTags.CODE)
                    .politeLiveRegion()
                    .semantics { contentDescription = spoken },
            fontSize = CodeSize,
            fontFamily = BroadcastType.Mono,
            fontWeight = FontWeight.Bold,
            letterSpacing = CodeSpacing,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(modifier = Modifier.testTag(PlexSignInTags.WAITING).politeLiveRegion()) {
            Waiting(R.string.plex_waiting)
        }
        Text(
            text = stringResource(R.string.plex_limits_note),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ServerButton(
            label = R.string.plex_cancel,
            onClick = onCancel,
            modifier = Modifier.focusRequester(cancelFocus).testTag(PlexSignInTags.CANCEL),
        )
    }
}

@Composable
private fun ServerPicker(
    servers: List<ServerChoice>,
    firstFocus: FocusRequester,
    onChoose: (ServerId) -> Unit,
    onCancel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
        Text(
            text = stringResource(R.string.plex_choose_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.plex_choose_body),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        servers.forEachIndexed { index, server ->
            ServerButton(
                text = server.name,
                onClick = { onChoose(server.id) },
                emphasis = index == 0,
                modifier =
                    (if (index == 0) Modifier.focusRequester(firstFocus) else Modifier)
                        .testTag(if (index == 0) PlexSignInTags.SERVER_FIRST else PlexSignInTags.SERVER),
            )
        }
        CancelButton(onCancel)
    }
}

@Composable
private fun CancelButton(onCancel: () -> Unit) {
    ServerButton(label = R.string.plex_cancel, onClick = onCancel, modifier = Modifier.testTag(PlexSignInTags.CANCEL))
}

@Composable
private fun Ended(
    message: Int,
    tryAgainFocus: FocusRequester,
    onTryAgain: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.screenBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
            ServerButton(
                label = R.string.plex_try_again,
                onClick = onTryAgain,
                emphasis = true,
                modifier = Modifier.focusRequester(tryAgainFocus).testTag(PlexSignInTags.TRY_AGAIN),
            )
            CancelButton(onCancel)
        }
    }
}
