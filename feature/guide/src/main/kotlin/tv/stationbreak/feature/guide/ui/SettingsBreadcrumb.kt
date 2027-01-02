// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource

/** The small line over a settings page's title (Q25): the category it sits under, in capitals. */
@Composable
internal fun breadcrumbOf(
    @StringRes category: Int,
): String = stringResource(category).uppercase(LocalConfiguration.current.locales[0])
