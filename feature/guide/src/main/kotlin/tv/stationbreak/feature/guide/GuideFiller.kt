// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.lineup.FillerSetting

/** The filler the viewer chose for every channel (#1821), which the Settings row shows and changes. */
internal class GuideFiller(
    /** The choice now, and again whenever it changes; Off while no account is signed in. */
    val stored: Flow<FillerChoice>,
    /** Stores [FillerChoice] for the signed-in account. True when it was stored. */
    val set: suspend (FillerChoice) -> Boolean,
) {
    companion object {
        /** No lineup behind the guide (a test's host): nothing is read and nothing is stored. */
        val None = GuideFiller(emptyFlow()) { false }

        /** [GuideFiller] on the lineup's per-account choices, for the account [library] has active. */
        @OptIn(ExperimentalCoroutinesApi::class)
        fun of(
            setting: FillerSetting,
            library: LibraryRepository,
        ): GuideFiller =
            GuideFiller(
                library.activeAccount().flatMapLatest { account ->
                    account?.let { setting.fillerChoices(it).map { all -> all.default } } ?: flowOf(FillerChoice.Off)
                },
                { choice -> library.activeAccount().first()?.let { setting.setFillerDefault(it, choice) } ?: false },
            )
    }
}
