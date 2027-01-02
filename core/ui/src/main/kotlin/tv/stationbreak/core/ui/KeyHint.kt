// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.dp

/** The gap between two pairs of a hint row (DESIGN.md `hint-pair`). */
val HintPairGap = 20.dp

/** A hint row's height, at least: a key cap grows with the font inside it. */
val HintMinHeight = 20.dp

/** What goes between two pairs when a hint row is read out as one line. */
const val HINT_SPACE = "   "

/**
 * One pair of a [SetKeyHintRow]: the [key] as its cap shows it, what it does ([action]), whether the cap is the round
 * OK, and the key's name as a screen reader says it ([spokenKey]: words, where the cap shows arrows).
 */
data class KeyHintPair(
    val key: String,
    val action: String,
    val round: Boolean = false,
    val spokenKey: String = key,
)

/** How a hint row reads out: each pair's spoken key and action, the pairs [HINT_SPACE] apart. */
fun spokenHint(pairs: List<KeyHintPair>): String = pairs.joinToString(HINT_SPACE) { "${it.spokenKey} ${it.action}" }
