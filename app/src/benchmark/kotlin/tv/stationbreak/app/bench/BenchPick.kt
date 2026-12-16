// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.bench

import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Session
import kotlin.random.Random
import kotlin.time.Duration

private const val WINDOW = 100
private const val MIN_WINDOWS = 2
private const val MAX_WINDOWS = 10

/**
 * Chooses the playback matrix's real items from the signed-in library (#1455), so no list is typed by hand. It samples
 * pages of each library at seeded random offsets, asks the server how each sampled item would play (the port's item
 * calls carry no codecs), and lets [ItemPicker] fill the spread. Every line it emits is `PICK <id> <runtimeMs>
 * <audio|-> <subtitle>`, `PICK MISS <slot>`, `PICK OK <count>` or `PICK ERROR <reason>`: the IDs go to the operator's
 * laptop and nowhere else, and no address, token, user or library name is printed.
 */
class BenchPick(
    private val server: MediaServer,
    private val session: Session,
    private val capabilities: DeviceCapabilities,
    private val emit: (String) -> Unit,
) {
    suspend fun pick(
        seed: Long,
        sample: Int,
    ) {
        val libraries = server.libraries(session).getOrNull()
        if (libraries.isNullOrEmpty()) return emit("PICK ERROR no-libraries")
        val random = Random(seed)
        val drawn =
            libraries
                .flatMap { windows(it, random, sample) }
                .filter { it.kind in PLAYABLE && (it.runtime ?: Duration.ZERO) > Duration.ZERO }
                .distinctBy { it.id }
                .shuffled(random)
                .take(sample)
        if (drawn.isEmpty()) return emit("PICK ERROR no-items")
        val request = PlaybackRequest(capabilities, Duration.ZERO, null, null, false)
        val candidates = drawn.mapNotNull { candidate(it, request) }
        val (picked, missing) = ItemPicker.pick(candidates, seed)
        picked.forEach { emit("PICK ${it.id} ${it.runtimeMs} ${it.audio ?: "-"} ${it.subtitle}") }
        missing.forEach { emit("PICK MISS $it") }
        emit(if (picked.isEmpty()) "PICK ERROR no-fit" else "PICK OK ${picked.size}")
    }

    // Windows of the library at seeded offsets, more of them for a larger sample: more kinds of file than one page.
    private suspend fun windows(
        library: Library,
        random: Random,
        sample: Int,
    ): List<MediaItem> {
        val total = server.libraryItems(session, library, 0, 1).getOrNull()?.totalCount ?: 0
        val window = minOf(total, WINDOW)
        return (1..windowCount(sample)).filter { window > 0 }.flatMap {
            val start = random.nextInt(total - window + 1)
            server
                .libraryItems(session, library, start, window)
                .getOrNull()
                ?.items
                .orEmpty()
        }
    }

    private suspend fun candidate(
        item: MediaItem,
        request: PlaybackRequest,
    ): PickCandidate? {
        val source =
            server
                .playbackInfo(session, item.id, request)
                .getOrNull()
                ?.sources
                ?.firstOrNull() ?: return null
        return PickCandidate(item.id.value, checkNotNull(item.runtime).inWholeMilliseconds, source)
    }

    private companion object {
        val PLAYABLE = setOf(ItemKind.Movie, ItemKind.Episode, ItemKind.Video, ItemKind.MusicVideo)
    }
}

// Enough windows per library to hold [sample] items, so a larger sample looks at more of a big library.
internal fun windowCount(sample: Int): Int = ((sample + WINDOW - 1) / WINDOW).coerceIn(MIN_WINDOWS, MAX_WINDOWS)
