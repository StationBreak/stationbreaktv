// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filler
import tv.stationbreak.core.rules.FillerMode
import tv.stationbreak.core.rules.Source

/** What airs in a filler slot (#1854): the station-ID card, videos from a library on the server, or both. */
enum class FillerContent(
    val stationIds: Boolean,
    val videos: Boolean,
) {
    StationIds(stationIds = true, videos = false),
    Videos(stationIds = false, videos = true),
    Both(stationIds = true, videos = true),
}

/**
 * What a viewer chose for filler on a channel, or on every channel: none, or [content] after every [every] shows
 * (#1821, #1854).
 */
sealed interface FillerChoice {
    /** No filler. */
    data object Off : FillerChoice

    /** [content] after every [every] shows. [Both] is what a choice meant before the content could be picked. */
    data class AfterEvery(
        val every: Int,
        val content: FillerContent = FillerContent.Both,
    ) : FillerChoice {
        init {
            require(every in 1..MAX_EVERY) { "Every is 1 to $MAX_EVERY" }
        }
    }

    companion object {
        /** The most shows between two slots a viewer can pick; the rules allow more, a choice is a short list. */
        const val MAX_EVERY = 3
    }
}

/**
 * A viewer's filler choices (#1821): one for every channel ([default], [FillerChoice.Off] until chosen) and one a
 * channel may set for itself ([channels]), including Off. Immutable. Nothing in it is a title or a name.
 *
 * Which filler a channel airs, first that applies ([filledFor]): the channel's own choice here; else the filler its
 * rules hold (a custom channel's Filler row); else [default]. A channel's own Off turns filler off on that channel
 * while the default is on; this is the reversible default for the open detail of #1821.
 *
 * The choices apply to the days that start at or after [fromMs] (the next broadcast-day start when they were made),
 * so the day on air is not built again under them (ADR-0023); earlier days air what their rules hold.
 */
class FillerChoices private constructor(
    val default: FillerChoice,
    val channels: Map<ChannelId, FillerChoice>,
    val fromMs: Long,
    val library: CanonicalId? = null,
) {
    val isEmpty: Boolean get() = default == FillerChoice.Off && channels.isEmpty() && library == null

    /** This with the same choices, from the day start [fromMs]. */
    fun startingAt(fromMs: Long): FillerChoices = FillerChoices(default, channels, fromMs, library)

    /** This with [id] as the server library the filler videos come from (null: none), from the day start [fromMs]. */
    fun withLibrary(
        id: CanonicalId?,
        fromMs: Long,
    ): FillerChoices = FillerChoices(default, channels, fromMs, id)

    /** This with [choice] for every channel, from the day start [fromMs]. */
    fun withDefault(
        choice: FillerChoice,
        fromMs: Long,
    ): FillerChoices = FillerChoices(choice, channels, fromMs, library)

    /** This with [choice] on [id], from the day start [fromMs]; null takes the channel's own choice away. */
    fun with(
        id: ChannelId,
        choice: FillerChoice?,
        fromMs: Long,
    ): FillerChoices {
        val next = if (choice == null) channels - id else channels + (id to choice)
        return FillerChoices(default, next, fromMs, library)
    }

    /**
     * The filler of [id], whose rules are [rules], on the day that starts at [dayStartMs]; null when it airs none.
     * Pure. A choice keeps the source of the rules' own filler (custom commercials or videos), else takes the
     * [library] when it airs videos; the rules' own filler airs both, as its source was always joined by the card.
     */
    fun aired(
        id: ChannelId,
        rules: ChannelRules,
        dayStartMs: Long,
    ): AiredFiller? {
        val held = rules.filler?.takeIf { it.mode != FillerMode.None }
        val own = channels[id].takeIf { dayStartMs >= fromMs }
        return when {
            own != null -> of(own, held)
            held != null -> AiredFiller(held, FillerContent.Both)
            dayStartMs >= fromMs -> of(default, null)
            else -> null
        }
    }

    /**
     * The choices as text, one line each (the first is [fromMs], the second the default, then a channel's ID, `=` and
     * its choice): what a store keeps and the day build is keyed on. None gives an empty text.
     */
    fun text(): String =
        if (isEmpty) {
            ""
        } else {
            (
                listOf("$fromMs", "*=${text(default)}") +
                    channels.entries.sortedBy { it.key.value }.map { "${it.key.value}=${text(it.value)}" } +
                    listOfNotNull(library?.let { "$LIBRARY_KEY=${it.value}" })
            ).joinToString("\n")
        }

    override fun equals(other: Any?): Boolean =
        other is FillerChoices &&
            other.default == default &&
            other.channels == channels &&
            other.fromMs == fromMs &&
            other.library == library

    override fun hashCode(): Int =
        31 * (31 * (31 * default.hashCode() + channels.hashCode()) + fromMs.hashCode()) + (library?.hashCode() ?: 0)

    // Ids only: it never shows which channel the viewer gave what.
    override fun toString(): String = "FillerChoices(size=${channels.size})"

    private fun of(
        choice: FillerChoice,
        held: Filler?,
    ): AiredFiller? =
        when (choice) {
            FillerChoice.Off -> {
                null
            }

            is FillerChoice.AfterEvery -> {
                val source = if (choice.content.videos) held?.source ?: library?.let { Source.Library(it) } else null
                AiredFiller(Filler(FillerMode.BetweenEveryN, choice.every, source), choice.content)
            }
        }

    private fun text(choice: FillerChoice): String =
        when (choice) {
            FillerChoice.Off -> {
                OFF
            }

            is FillerChoice.AfterEvery -> {
                // Both is what a choice always meant before the content could be picked: its text is unchanged.
                val content = choice.content.takeIf { it != FillerContent.Both }
                "$EVERY${choice.every}${content?.let { "$CONTENT_MARK${it.name}" }.orEmpty()}"
            }
        }

    companion object {
        val NONE = FillerChoices(FillerChoice.Off, emptyMap(), Long.MIN_VALUE)

        /**
         * The choices [text] holds; none for text that is empty or does not read, a line that does not read skipped. A
         * stored choice that names more than [FillerChoice.MAX_EVERY] is read as the most.
         */
        fun parse(text: String): FillerChoices {
            val lines = text.lines().filter { it.isNotBlank() }
            val from = lines.firstOrNull()?.trim()?.toLongOrNull() ?: return NONE
            var default: FillerChoice = FillerChoice.Off
            var library: CanonicalId? = null
            val channels = LinkedHashMap<ChannelId, FillerChoice>()
            for (line in lines.drop(1)) {
                val key = line.substringBefore('=', "").trim()
                val value = line.substringAfter('=', "").trim()
                val choice = choiceOf(value)
                when {
                    key == LIBRARY_KEY -> library = runCatching { CanonicalId.parse(value) }.getOrNull()
                    choice == null -> Unit
                    key == DEFAULT_KEY -> default = choice
                    key.isNotEmpty() -> channels[ChannelId(key)] = choice
                }
            }
            return FillerChoices(default, channels, from, library)
        }

        private fun choiceOf(text: String): FillerChoice? =
            when {
                text == OFF -> {
                    FillerChoice.Off
                }

                text.startsWith(EVERY) -> {
                    val every = text.removePrefix(EVERY).substringBefore(CONTENT_MARK).toIntOrNull()
                    val content =
                        FillerContent.entries.firstOrNull { it.name == text.substringAfter(CONTENT_MARK, "") }
                    every?.let {
                        FillerChoice.AfterEvery(it.coerceIn(1, FillerChoice.MAX_EVERY), content ?: FillerContent.Both)
                    }
                }

                else -> {
                    null
                }
            }

        private const val DEFAULT_KEY = "*"
        private const val OFF = "off"
        private const val EVERY = "every"
        private const val CONTENT_MARK = ":"
        private const val LIBRARY_KEY = "@library"
    }
}

/** The filler a channel's day airs ([filler], for the pool and the cadence) and what may fill a slot ([content]). */
class AiredFiller(
    val filler: Filler,
    val content: FillerContent,
)
