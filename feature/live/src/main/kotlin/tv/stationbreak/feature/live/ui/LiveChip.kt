// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.chip.ChipSubject
import tv.stationbreak.core.ui.chip.TitleChipPort
import tv.stationbreak.core.ui.chip.TitleChipSheet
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

/**
 * The chip (#991) over live TV: the program the info overlay was describing when Select opened it, and the Pro screen
 * its Pro rows lead to. While either shows ([shown]) it has the keys, and the overlay stays under it.
 */
internal class ChipHost {
    private var subject by mutableStateOf<ChipSubject?>(null)
    private var seesPro by mutableStateOf(false)

    val shown: Boolean get() = subject != null || seesPro

    /** True when [event] was Select over [info] alone, which opens the chip for its program (if it has one). */
    fun takes(
        event: KeyEvent,
        up: OverlayUp,
        info: LiveInfo?,
    ): Boolean {
        val opens = opensChip(event.key, event.type, event.nativeKeyEvent.repeatCount, up)
        if (opens) subject = info?.chipSubject()
        return opens
    }

    /** The sheet, or the Pro screen after it. The program is no longer the one on screen once [info] is gone. */
    @Composable
    fun Layer(
        info: LiveInfo?,
        chip: TitleChipPort,
        pro: ProSlot,
    ) {
        LaunchedEffect(info == null) { if (info == null) subject = null }
        subject?.let {
            TitleChipSheet(chip, it, onDone = { subject = null }, onSeePro = { openPro() })
        }
        if (seesPro) pro { seesPro = false }
    }

    private fun openPro() {
        subject = null
        seesPro = true
    }
}
