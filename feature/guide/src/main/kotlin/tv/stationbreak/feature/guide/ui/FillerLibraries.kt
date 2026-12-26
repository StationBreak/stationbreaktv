// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import tv.stationbreak.core.domain.filler.FillerChoice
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

    /** The server's name for the chosen library, or null when none is chosen or the server no longer lists it. */
    val chosenName: String? get() = all.firstOrNull { CanonicalId.parseOrNull(it.key) == chosen }?.label
}

/** A step on the row Filler videos from: [library] is the one now chosen, or null for none. */
internal data class LibraryPick(
    val library: CanonicalId?,
)

/** Whether this choice puts videos from a library on the air. */
internal val FillerChoice.airsVideos: Boolean get() = this is FillerChoice.AfterEvery && content.videos
