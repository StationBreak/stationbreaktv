// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

/**
 * The name of a kept copy of a lineup file (`LineupStore.keepCopy`): the part of `<name>.<tag>.bak` between the dots.
 * It can only be made by the factories below, or by [parse] from a name read off a disk, so a store never has to ask
 * whether a tag is safe to put in a path: the allowlist is [SHAPE], and this is the one place that holds it.
 *
 * The shapes: `v{from}` and `v{from}-to{to}` for an upgrade ([version], [upgrade]), `v{from}-rules6` and
 * `v{from}-rules7` before the first save that holds rules at format 6 or 7 ([rules7]; 6 is only read, from files an
 * earlier build wrote), and `repairs-unreadable` ([UNREADABLE]).
 */
@JvmInline
value class CopyTag private constructor(
    /** The file-name part: ASCII letters, digits and `-` only, never a separator or a dot. */
    val value: String,
) {
    override fun toString(): String = value

    companion object {
        private val SHAPE = Regex("v[0-9]+(-to[0-9]+|-rules[67])?|repairs-unreadable")

        /** The copy kept before a file whose repair record did not read is written without it. */
        val UNREADABLE = CopyTag("repairs-unreadable")

        /** `v{from}`: the file of version [from] before the upgrade to 3 (1, 2) or to 4 (3). */
        fun version(from: Int): CopyTag = CopyTag("v${nonNegative(from)}")

        /** `v{from}-to{to}`: the file of version [from] before a save at version [to] that skips a step. */
        fun upgrade(
            from: Int,
            to: Int,
        ): CopyTag = CopyTag("v${nonNegative(from)}-to${nonNegative(to)}")

        /** `v{from}-rules7`: the file of version [from] before the first save that holds rules at format 7. */
        fun rules7(from: Int): CopyTag = CopyTag("v${nonNegative(from)}-rules7")

        /** The tag named [name], or null when [name] is none of the shapes above (a path, empty, Unicode digits...). */
        fun parse(name: String): CopyTag? = if (SHAPE.matches(name)) CopyTag(name) else null

        private fun nonNegative(n: Int): Int = n.also { require(it >= 0) { "a version is not negative" } }
    }
}
