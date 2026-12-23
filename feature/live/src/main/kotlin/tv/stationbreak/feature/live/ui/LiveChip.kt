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
 * alone, with no actions banner, picker or guide, whose own Select it is. Never while Family Mode is on ([locked]):
 * the chip edits the lineup, which the guide's Title entry shuts the same way.
 */
internal fun opensChip(
    key: Key,
    type: KeyEventType,
    repeat: Int,
    up: OverlayUp,
    locked: Boolean,
): Boolean {
    val overInfoAlone = up.info && !up.actions && !up.guide && !up.picker
    return !locked && overInfoAlone && remoteKeyToAct(key, type, repeat) == RemoteKey.Select
}

/**
 * The chip (#991) over live TV: the program the info overlay was describing when Select opened it, and the Pro screen
 * its Pro rows lead to. While either shows ([shown]) it has the keys. The sheet's life is its own: it is not tied to
 * the overlay under it, which a new program or channel closes, so a PIN being typed is never cut short by that.
 */
internal class ChipHost {
    private var subject by mutableStateOf<ChipSubject?>(null)
    private var seesPro by mutableStateOf(false)

    val shown: Boolean get() = subject != null || seesPro

    /**
     * True when [event] was Select over [info] alone, which opens the chip for its program (if it has one). With
     * Family Mode on ([locked]) the chip is shut like the guide's Title entry: the key is then the overlay's own.
     */
    fun takes(
        event: KeyEvent,
        up: OverlayUp,
        info: LiveInfo?,
        locked: Boolean,
    ): Boolean {
        val opens = opensChip(event.key, event.type, event.nativeKeyEvent.repeatCount, up, locked)
        if (opens) open(info)
        return opens
    }

    /** Opens the chip for the program [info] describes, if it describes one. */
    fun open(info: LiveInfo?) {
        subject = info?.chipSubject()
    }

    /** Closes the sheet (the Pro screen, if it is up, stays until it is done). */
    fun shut() {
        subject = null
    }

    /** The sheet, or the Pro screen after it. Family Mode turning on ([locked]) closes the sheet. */
    @Composable
    fun Layer(
        chip: TitleChipPort,
        locked: Boolean,
        pro: ProSlot,
    ) {
        LaunchedEffect(locked) { if (locked) shut() }
        subject?.let {
            TitleChipSheet(chip, it, onDone = ::shut, onSeePro = { openPro() })
        }
        if (seesPro) pro { seesPro = false }
    }

    private fun openPro() {
        subject = null
        seesPro = true
    }
}
