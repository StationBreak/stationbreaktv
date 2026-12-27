// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.core.ui.remoteKeyToAct

/**
 * The screens behind the Playback row Filler between shows (#1884), each standing in the Settings sheet's place:
 * [Modes] (four radio rows, then the library row while the mode airs videos) and [Libraries] (none, then each server
 * library). [at] is the row under the D-pad.
 */
internal sealed interface FillerScreen {
    val at: Int

    data class Modes(
        override val at: Int = 0,
    ) : FillerScreen

    data class Libraries(
        override val at: Int = 0,
    ) : FillerScreen
}

/** The row on [FillerScreen.Modes] that opens the library list: the one after the four modes. */
internal fun fillerLibraryRow(values: SettingsValues): Int = fillerOptions(values.filler).size

/** The rows [FillerScreen.Modes] shows: the four modes, and the library row when the mode airs videos. */
private fun modeRows(values: SettingsValues): Int = fillerLibraryRow(values) + if (values.filler.airsVideos) 1 else 0

/** OK on the Playback row Filler between shows: the modes screen, on the mode now chosen. */
internal fun SettingsPanel.openFiller(values: SettingsValues): SettingsStep =
    SettingsStep(copy(filler = FillerScreen.Modes(fillerOptions(values.filler).indexOf(values.filler))))

/**
 * A key on [screen] (#1884): Up and Down move between its rows and stop at the ends, OK chooses (a mode stays on the
 * screen, so the library row can appear under it; a library goes back to the library row) and Back goes up a level,
 * restoring focus to the row that opened it. Left and Right do nothing. Null for a key that is not the remote's.
 */
internal fun SettingsPanel.fillerKey(
    screen: FillerScreen,
    values: SettingsValues,
    key: Key,
    type: KeyEventType,
    repeatCount: Int,
): SettingsStep? {
    if (remoteKeyOf(key) == null) return null
    val action = remoteKeyToAct(key, type, repeatCount)
    return when (screen) {
        is FillerScreen.Modes -> modesStep(screen, values, action)
        is FillerScreen.Libraries -> librariesStep(screen, values, action)
    }
}

private fun SettingsPanel.modesStep(
    screen: FillerScreen.Modes,
    values: SettingsValues,
    action: RemoteKey?,
): SettingsStep {
    val modes = fillerOptions(values.filler)
    return when (action) {
        RemoteKey.Back -> {
            SettingsStep(copy(filler = null))
        }

        RemoteKey.Up -> {
            SettingsStep(copy(filler = screen.copy(at = (screen.at - 1).coerceAtLeast(0))))
        }

        RemoteKey.Down -> {
            SettingsStep(copy(filler = screen.copy(at = (screen.at + 1).coerceAtMost(modeRows(values) - 1))))
        }

        RemoteKey.Select -> {
            when {
                screen.at >= modes.size -> openLibraries(values)

                // A filler choice starts the next day: leaving Settings asks about a refresh (#1852).
                modes[screen.at] != values.filler -> SettingsStep(copy(scheduleDirty = true), filler = modes[screen.at])

                else -> SettingsStep(this)
            }
        }

        else -> {
            SettingsStep(this)
        }
    }
}

private fun SettingsPanel.openLibraries(values: SettingsValues): SettingsStep {
    val libraries = values.fillerLibrary
    return SettingsStep(copy(filler = FillerScreen.Libraries(libraries.options.indexOf(LibraryPick(libraries.chosen)))))
}

private fun SettingsPanel.librariesStep(
    screen: FillerScreen.Libraries,
    values: SettingsValues,
    action: RemoteKey?,
): SettingsStep {
    val libraries = values.fillerLibrary
    val options = libraries.options
    val back = copy(filler = FillerScreen.Modes(fillerLibraryRow(values)))
    return when (action) {
        RemoteKey.Back -> {
            SettingsStep(back)
        }

        RemoteKey.Up -> {
            SettingsStep(copy(filler = screen.copy(at = (screen.at - 1).coerceAtLeast(0))))
        }

        RemoteKey.Down -> {
            SettingsStep(copy(filler = screen.copy(at = (screen.at + 1).coerceAtMost(options.lastIndex))))
        }

        RemoteKey.Select -> {
            options.getOrNull(screen.at).let { pick ->
                if (pick == null || pick == LibraryPick(libraries.chosen)) {
                    SettingsStep(back)
                } else {
                    SettingsStep(back.copy(scheduleDirty = true), fillerLibrary = pick)
                }
            }
        }

        else -> {
            SettingsStep(this)
        }
    }
}
