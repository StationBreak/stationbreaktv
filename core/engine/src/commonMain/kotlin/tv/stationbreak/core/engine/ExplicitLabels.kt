// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

/**
 * The wider reading of the Explicit tier (`kid-hold-15`, #1143), on top of the one prefix rule of [RatingMap]: an
 * adult-only label of [RatingMap.EXPLICIT] is Explicit after any words and a `-`, `:`, `/` or space (`Japan R18+`,
 * `USA:NC-17`, `England:R18`), and with a trailing parenthesis dropped (`R18 (sex)`, `Japan R18+ (sex)`). Only the
 * Explicit check reads this: no level changes, and nothing that was Explicit stops being so. Fail up: a prefix is
 * anything before a separator (hyphen, digit, accent or script included), so a board this code has not heard of is
 * still caught. A rating over [MAX_LENGTH] characters is not read here (it was not Explicit before either). Pure.
 */
internal object ExplicitLabels {
    private const val OPEN = '('
    private const val CLOSE = ')'
    private const val LEVEL_X = 7
    private const val CODE_LENGTH = 2
    private const val MAX_LENGTH = 64
    private val SEPARATORS: Set<Char> = setOf('-', ':', '/', ' ')

    /** Whether [key], cleaned as [RatingMap.isExplicit] cleans a rating, is an Explicit label after a prefix. */
    fun after(key: String): Boolean {
        if (key.length > MAX_LENGTH) return false
        val bare = withoutParenthesis(key)
        return reads(key) || (bare != key.trimEnd(' ') && (isLabel(bare) || reads(bare)))
    }

    // Every trailing parenthesised group is dropped: `R18 (sex) (a)` is `R18`.
    private fun withoutParenthesis(key: String): String {
        var text = key.trimEnd(' ')
        while (text.endsWith(CLOSE) && text.lastIndexOf(OPEN) > 0) {
            text = text.substring(0, text.lastIndexOf(OPEN)).trimEnd(' ')
        }
        return text
    }

    private fun isLabel(text: String): Boolean {
        val packed = text.replace(" ", "")
        return text in RatingMap.EXPLICIT || packed in RatingMap.EXPLICIT
    }

    // Some separator splits [key] into a prefix and an Explicit label: one of [RatingMap.EXPLICIT],
    // or, after a country the map knows by name or by a two-letter code, a label its table reads as level 7
    // (`Singapore R21`).
    private fun reads(key: String): Boolean =
        key.indices.any { i ->
            val prefix = key.substring(0, i).trim(' ')
            val label = key.substring(i + 1).trim(' ')
            key[i] in SEPARATORS && prefix.isNotEmpty() &&
                (isLabel(label) || (knownCountry(prefix) && RatingMap.levelOf("$prefix-$label") == LEVEL_X))
        }

    private fun knownCountry(prefix: String): Boolean = prefix in BoardRatings.PREFIXES || prefix.length == CODE_LENGTH
}
