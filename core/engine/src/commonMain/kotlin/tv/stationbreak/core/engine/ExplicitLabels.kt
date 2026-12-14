// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

/**
 * The wider reading of the Explicit tier (`kid-hold-15`, #1143), on top of the one prefix rule of [RatingMap]: an
 * adult-only label of [RatingMap.EXPLICIT] is Explicit after any words and a `-`, `:`, `/` or space (`Japan R18+`,
 * `USA:NC-17`, `England:R18`), and with a trailing parenthesis dropped (`R18 (sex)`, `Japan R18+ (sex)`). Only the
 * Explicit check reads this: no level changes, and nothing that was Explicit stops being so. Fail up: a prefix is
 * anything before a separator (hyphen, digit, accent or script included), so a board this code has not heard of is
 * still caught. A rating, or a part of a `/` list, over [MAX_LENGTH] characters once its descriptor, parenthesis or
 * colon text is dropped, or over [MAX_STRIP_LENGTH] characters, is not read here. Pure.
 *
 * `kid-hold-16` (#1391) reads more spellings, the Explicit check only again: a label whose level is 7 on its own
 * (`R21`, `X18`) after any prefix (`SGP R21`, `Singapur R21`); a level-7 label of one country's table after that
 * country's three-letter code or a local name ([COUNTRY_NAMES]: `AUS R`, `Thailande 19`); a list split on `,` or `;`
 * as on `/` (`USA:NC-17, UK:R18`); and a descriptor after the label: any trailing group in `()` or `[]`, nested too
 * (`R18 (sex (strong))`, `R18 [sex]`), a trailing dot (`R18.`) and text after a colon (`NC-17: sexual content`).
 */
internal object ExplicitLabels {
    private const val LEVEL_X = 7
    private const val CODE_LENGTH = 2
    private const val MAX_LENGTH = 64

    // The longest part whose descriptor is dropped before the [MAX_LENGTH] check; bounds that work on server text.
    private const val MAX_STRIP_LENGTH = 512
    private val SEPARATORS: Set<Char> = setOf('-', ':', '/', ' ')
    private val OPENERS: Set<Char> = setOf('(', '[')
    private val CLOSERS: Set<Char> = setOf(')', ']')

    /**
     * The other names of the countries whose table holds a level-7 label that is not level 7 on its own (AU `R`, TH
     * `19`; [CountryRatingTables]): the ISO three-letter code and the local names, upper-cased. A country's English
     * name and two-letter code are read already ([BoardRatings.PREFIXES]).
     */
    val COUNTRY_NAMES: Map<String, String> =
        mapOf(
            "AUS" to "AU",
            "AUSTRALIEN" to "AU",
            "AUSTRALIE" to "AU",
            "AUSTRÁLIA" to "AU",
            "THA" to "TH",
            "THAILANDE" to "TH",
            "THAÏLANDE" to "TH",
            "TAILANDIA" to "TH",
            "TAILÂNDIA" to "TH",
            "PRATHET THAI" to "TH",
            "ประเทศไทย" to "TH",
        )

    /**
     * The readings of a cleaned [key] that [RatingMap.isExplicit] checks, any one of which makes it Explicit: the key
     * and each part of a list on `/`; then, for each of those up to [MAX_STRIP_LENGTH] characters, and each of those
     * without its descriptor or before its first colon, up to [MAX_LENGTH] characters, each part of a list on `,` or
     * `;`, with and without its trailing descriptor and before its first colon.
     */
    fun readings(key: String): Set<String> {
        val parts = LinkedHashSet<String>()
        parts.add(key)
        if ('/' in key) key.split('/').mapTo(parts) { it.trim(' ') }
        val out = LinkedHashSet<String>(parts)
        for (part in parts) {
            // The whole part first, so a descriptor with a comma in it (`R18 (sex, strong)`) is dropped whole, and a
            // long descriptor (`R18+ (strong sex scenes, nudity, ...)`) leaves a short rating to read.
            if (part.length > MAX_STRIP_LENGTH) continue
            val wholes = listOf(part, withoutDescriptor(part), withoutParenthesis(part), part.substringBefore(':'))
            for (whole in wholes.map { it.trim(' ') }.filter { it.length <= MAX_LENGTH }) {
                addTrimmed(out, whole)
                for (piece in whole.split(',', ';')) addTrimmed(out, piece.trim(' '))
            }
        }
        return out - ""
    }

    // [text], without its trailing descriptor (also as `kid-hold-15` dropped one, so no rating reads less Explicit),
    // and before its first colon.
    private fun addTrimmed(
        out: MutableSet<String>,
        text: String,
    ) {
        out.add(text)
        out.add(withoutDescriptor(text))
        out.add(withoutParenthesis(text))
        if (':' in text) out.add(text.substringBefore(':').trim(' '))
    }

    // `kid-hold-15`'s reading: every trailing `)` cut at the last `(`, whatever lies between (`R18 (a [b)` is `R18`).
    private fun withoutParenthesis(key: String): String {
        var text = key.trimEnd(' ')
        while (text.endsWith(')') && text.lastIndexOf('(') > 0) {
            text = text.substring(0, text.lastIndexOf('(')).trimEnd(' ')
        }
        return text
    }

    /** Whether [key], cleaned as [RatingMap.isExplicit] cleans a rating, is an Explicit label after a prefix. */
    fun after(key: String): Boolean = key.length <= MAX_LENGTH && reads(key)

    // Trailing groups in `()` or `[]`, nested ones whole, and trailing dots are dropped: `R18 (sex) [a].` is `R18`. A
    // group that wraps the whole text is unwrapped (`(R18)`).
    private fun withoutDescriptor(key: String): String {
        var text = key.trimEnd(' ')
        while (true) {
            val open = if (text.isNotEmpty() && text.last() in CLOSERS) openingOf(text) else -1
            text =
                when {
                    text.endsWith('.') -> text.dropLast(1).trimEnd(' ')
                    open > 0 -> text.substring(0, open).trimEnd(' ')
                    open == 0 && text.length > 2 -> text.substring(1, text.length - 1).trim(' ')
                    else -> return text
                }
        }
    }

    // The index of the bracket that opens the group closing [text]. When the brackets do not balance (`R18 (sex))`),
    // the last opening bracket, as `kid-hold-15` read a trailing parenthesis, so no such rating reads less Explicit.
    private fun openingOf(text: String): Int {
        var depth = 0
        for (i in text.indices.reversed()) {
            if (text[i] in CLOSERS) depth++
            if (text[i] in OPENERS) depth--
            if (depth == 0) return i
        }
        return text.indexOfLast { it in OPENERS }
    }

    private fun isLabel(text: String): Boolean {
        val packed = text.replace(" ", "")
        return text in RatingMap.EXPLICIT || packed in RatingMap.EXPLICIT || RatingMap.levelOf(text) == LEVEL_X
    }

    // Some separator splits [key] into a prefix and an Explicit label: one of [RatingMap.EXPLICIT] or a label of level
    // 7 on its own, or, after a country the map knows by name or code, a label its table reads as level 7
    // (`Singapore R21`, `AUS R`).
    private fun reads(key: String): Boolean =
        key.indices.any { i ->
            val prefix = key.substring(0, i).trim(' ')
            val label = key.substring(i + 1).trim(' ')
            val country = countryOf(prefix)
            key[i] in SEPARATORS && prefix.isNotEmpty() && label.isNotEmpty() &&
                (isLabel(label) || (country != null && RatingMap.levelOf("$country-$label") == LEVEL_X))
        }

    private fun countryOf(prefix: String): String? =
        BoardRatings.PREFIXES[prefix] ?: prefix.takeIf { it.length == CODE_LENGTH } ?: COUNTRY_NAMES[prefix.uppercase()]
}
