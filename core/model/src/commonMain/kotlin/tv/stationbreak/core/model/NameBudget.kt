// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model

/** The most studio names kept for one item or series; a real title has a handful, so more is a malformed answer. */
const val STUDIOS_MAX: Int = 16

/**
 * The most genres kept for one item or series. Deliberately generous: a cap that cut real genres would change lineups.
 */
const val GENRES_MAX: Int = 64

/**
 * The most tags kept for one item or series. Deliberately generous: real libraries carry up to about 45 tags per
 * item, and a tag the rules read (such as `anime`) can sit late in the list, so a cap that cut real tags would change
 * lineups.
 */
const val TAGS_MAX: Int = 256

/** The longest studio, genre or tag name kept, in characters. */
const val NAME_MAX_LENGTH: Int = 256

/**
 * The names of [raw] bounded by the shared budget, for genres and tags: the server's order and spelling are kept, a
 * null entry or a name over [NAME_MAX_LENGTH] characters is dropped (dropped, never cut: a cut name could match the
 * wrong thing), and the list stops at [max] names. Nothing else is trimmed or cleaned, because the spelling feeds the
 * rules. Studios share [STUDIOS_MAX] and [NAME_MAX_LENGTH] and are cleaned by their own mappers.
 *
 * With every list capped per item, the distinct names one read of a library interns are bounded by the number of items
 * times the caps, so the interner needs no bound of its own.
 */
fun boundedNames(
    raw: List<String?>?,
    max: Int,
): List<String> {
    if (raw.isNullOrEmpty()) return emptyList()
    val names = ArrayList<String>(minOf(raw.size, max))
    for (name in raw) {
        if (name != null && name.length <= NAME_MAX_LENGTH) {
            names.add(name)
            if (names.size == max) break
        }
    }
    return names
}
