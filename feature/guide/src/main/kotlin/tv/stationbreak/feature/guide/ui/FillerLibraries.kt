// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.CanonicalId

/**
 * What the Settings row Filler videos from shows (#1854): the [chosen] server library, and the libraries the server
 * has ([all], by its names; empty until read, or when the server can't be reached).
 */
internal data class FillerLibraries(
    val chosen: CanonicalId? = null,
    val all: List<PickerEntry> = emptyList(),
) {
    /** The values the row steps through: none first, then each library. */
    val options: List<LibraryPick>
        get() {
            val listed = all.mapNotNull { CanonicalId.parseOrNull(it.key) }.map(::LibraryPick)
            // A chosen library the server does not list (or while it can't be reached) stays a value, so a key steps
            // from where it is and never clears it by accident.
            val kept = chosen?.let(::LibraryPick)?.takeIf { it !in listed }
            return listOf(LibraryPick(null)) + listOfNotNull(kept) + listed
        }

    /** The server's name for [pick], or null for none or a library the server no longer lists. */
    fun nameOf(pick: LibraryPick): String? {
        val id = pick.library ?: return null
        return all.firstOrNull { CanonicalId.parseOrNull(it.key) == id }?.label
    }

    /** The server's name for the chosen library, or null when none is chosen or the server no longer lists it. */
    val chosenName: String? get() = nameOf(LibraryPick(chosen))
}

/** A step on the row Filler videos from: [library] is the one now chosen, or null for none. */
internal data class LibraryPick(
    val library: CanonicalId?,
)

/** Whether this choice puts videos from a library on the air. */
internal val FillerChoice.airsVideos: Boolean get() = this is FillerChoice.AfterEvery && content.videos

/**
 * The values the Settings row Filler between shows steps through (#1854): off, then station IDs, videos and both, each
 * after as many shows as [current] holds (one when it is off). The choice made before the content could be picked
 * (after every 2 or 3 shows) keeps its count.
 */
internal fun fillerOptions(current: FillerChoice): List<FillerChoice> {
    val every = (current as? FillerChoice.AfterEvery)?.every ?: 1
    return listOf(FillerChoice.Off) + FillerContent.entries.map { FillerChoice.AfterEvery(every, it) }
}
