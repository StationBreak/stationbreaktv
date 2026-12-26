// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.lineup.FillerSetting
import tv.stationbreak.core.domain.lineup.builder.CatalogPicker
import tv.stationbreak.core.domain.lineup.builder.Listed
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.CanonicalId

/** The filler the viewer chose for every channel (#1821), which the Settings row shows and changes. */
internal class GuideFiller(
    /** The choice now, and again whenever it changes; Off while no account is signed in. */
    val stored: Flow<FillerChoice>,
    /** The server library the filler videos come from, now and whenever it changes; null for none (#1854). */
    val library: Flow<CanonicalId?> = flowOf(null),
    /** Stores the library (null takes it away) for the signed-in account. True when it was stored. */
    val setLibrary: suspend (CanonicalId?) -> Boolean = { false },
    /** The server's libraries to pick from, by the server's names; empty when it can't be reached. */
    val libraries: suspend () -> List<PickerEntry> = { emptyList() },
    /** Stores [FillerChoice] for the signed-in account. True when it was stored. Last, so a lambda can follow. */
    val set: suspend (FillerChoice) -> Boolean,
) {
    companion object {
        /** No lineup behind the guide (a test's host): nothing is read and nothing is stored. */
        val None = GuideFiller(emptyFlow()) { false }

        /** [GuideFiller] on the lineup's per-account choices, for the account [library] has active. */
        fun of(
            setting: FillerSetting,
            library: LibraryRepository,
            picker: CatalogPicker,
        ): GuideFiller {
            val account = ActiveAccount(library)
            return GuideFiller(
                stored = choices(setting, library, FillerChoice.Off) { it.default },
                set = { choice -> account.use { setting.setFillerDefault(it, choice) } ?: false },
                library = choices(setting, library, null) { it.library },
                setLibrary = { id -> account.use { setting.setFillerLibrary(it, id) } ?: false },
                libraries = { (account.use { picker.libraries(it) } as? Listed.Ok)?.value.orEmpty() },
            )
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun <T> choices(
            setting: FillerSetting,
            library: LibraryRepository,
            none: T,
            read: (FillerChoices) -> T,
        ): Flow<T> =
            library.activeAccount().flatMapLatest { account ->
                account?.let { setting.fillerChoices(it).map(read) } ?: flowOf(none)
            }
    }
}

/** Runs a step for the account [library] has active; null when none is. */
private class ActiveAccount(
    private val library: LibraryRepository,
) {
    suspend fun <R> use(step: suspend (LibraryAccount) -> R): R? = library.activeAccount().first()?.let { step(it) }
}
