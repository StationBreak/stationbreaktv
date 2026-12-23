// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.chip.ChipSubject
import tv.stationbreak.core.ui.remoteKeyToAct
import tv.stationbreak.feature.live.LiveInfo

/**
 * What the chip (#991) is told of the program the info overlay describes, or null when the overlay is of a slate or
 * an ident (no program of the library to change). The rating and genres are the server's, once they have arrived.
 */
internal fun LiveInfo.chipSubject(): ChipSubject? {
    val program = banner.info ?: return null
    return ChipSubject(
        itemId = program.id.value,
        seriesId = program.seriesId?.value,
        title = program.title,
        seriesName = program.seriesName,
        rating = details?.officialRating,
        genres = details?.genres.orEmpty(),
        factsKnown = details != null,
    )
}

/**
 * Whether this key event opens the chip: Select (as the shared policy takes it, once per press) over the info overlay
 * alone, with no actions banner, picker or guide, whose own Select it is.
 */
internal fun opensChip(
    key: Key,
    type: KeyEventType,
    repeat: Int,
    up: OverlayUp,
): Boolean = remoteKeyToAct(key, type, repeat) == RemoteKey.Select && up.info && !up.actions && !up.guide && !up.picker
