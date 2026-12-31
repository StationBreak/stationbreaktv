// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.server

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetFocusStyle
import tv.stationbreak.core.ui.screenBody
import tv.stationbreak.feature.onboarding.R

// 10-foot sizes (spec 05, Adorabelle's defaults): body text is 18 sp or more and every target is 48 dp or more. The
// buttons' padding makes them about 56 dp tall.
internal val ButtonPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
internal val ProblemIconSize = 32.dp
internal val Gap = 20.dp
internal val TightGap = 12.dp

/**
 * A message that appears on its own (an error, a status): a screen reader announces it when it shows, without cutting
 * in on what it is already saying.
 */
internal fun Modifier.politeLiveRegion(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }

/**
 * One button: the shared focus treatment, a target of about 56 dp and body-size text. The main action of a screen
 * passes [emphasis] for a cream outline at rest; its focused look (the orange fill) is the same as any button's.
 * [description] is what a screen reader says when the visible [label] alone is not enough ("Show" beside a password
 * field).
 */
@Suppress("LongParameterList") // The label and click, plus the optional look and spoken name.
@Composable
internal fun ServerButton(
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasis: Boolean = false,
    description: String? = null,
) = ServerButton(stringResource(label), onClick, modifier, enabled, emphasis, description)

/** [ServerButton] with a label that is not a resource, such as a server's name. */
@Suppress("LongParameterList") // The label and click, plus the optional look and spoken name.
@Composable
internal fun ServerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasis: Boolean = false,
    description: String? = null,
) {
    Button(
        onClick = onClick,
        modifier = if (description == null) modifier else modifier.semantics { contentDescription = description },
        enabled = enabled,
        colors = SetFocusStyle.buttonColors(),
        border = SetFocusStyle.buttonBorder(emphasis),
        scale = SetFocusStyle.buttonScale(),
        contentPadding = ButtonPadding,
    ) {
        Text(text, style = MaterialTheme.typography.screenBody)
    }
}

/** The icon beside every problem, so an error is never shown by colour alone. */
@Composable
internal fun ProblemIcon() {
    Icon(
        modifier = Modifier.size(ProblemIconSize),
        painter = painterResource(R.drawable.ic_problem),
        contentDescription = stringResource(R.string.server_problem_icon),
        tint = LocalSetColors.current.coralPilot,
    )
}
