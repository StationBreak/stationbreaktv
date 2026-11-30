// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.welcome

import tv.stationbreak.core.ui.stan.StanMood
import tv.stationbreak.feature.onboarding.R
import tv.stationbreak.feature.onboarding.StanCue

private const val NOON = 12
private const val EVENING_FROM = 17
private const val MORNING_FROM = 5

/** Stan greets the viewer: a new line, so he talks, then stands by. [hourOfDay] is the TV's local hour, 0 to 23. */
internal fun welcomeCueFor(hourOfDay: Int): StanCue =
    StanCue(
        StanMood.Idle,
        when (hourOfDay) {
            in MORNING_FROM until NOON -> R.string.stan_welcome_morning
            in NOON until EVENING_FROM -> R.string.stan_welcome_afternoon
            else -> R.string.stan_welcome
        },
    )
