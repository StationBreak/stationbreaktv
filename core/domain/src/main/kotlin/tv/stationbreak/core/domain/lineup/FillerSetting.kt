// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId

/**
 * The viewer's filler choices for an account (#1821): one for every channel and one a channel may set for itself. A
 * change applies from the next broadcast-day start ([FillerChoices.fromMs]); the day on air is not built again.
 */
interface FillerSetting {
    /** The account's choices now, and again whenever they change. */
    fun fillerChoices(account: LibraryAccount): Flow<FillerChoices>

    /** Sets [choice] for every channel. True when it is stored. */
    suspend fun setFillerDefault(
        account: LibraryAccount,
        choice: FillerChoice,
    ): Boolean

    /** Sets the server library the filler videos come from (#1854); null takes it away. True when it is stored. */
    suspend fun setFillerLibrary(
        account: LibraryAccount,
        library: CanonicalId?,
    ): Boolean

    /** The account whose choices changed, once for each change that was stored (#1852). */
    val changes: Flow<LibraryAccount> get() = emptyFlow()

    /**
     * Runs [rebuild] of the rest of today with the choices starting at the day on air, so the tails it lays out carry
     * the filler (#1852); what already aired is not touched. Unless it ends [RebuildOutcome.Done] the choices start
     * where they did. With no choices there is nothing to move: [rebuild] runs as it is.
     */
    suspend fun fromToday(
        account: LibraryAccount,
        rebuild: suspend () -> RebuildOutcome,
    ): RebuildOutcome = rebuild()

    /** Sets [choice] on [channel], Off included; null takes the channel's own choice away. True when it is stored. */
    suspend fun setChannelFiller(
        account: LibraryAccount,
        channel: ChannelId,
        choice: FillerChoice?,
    ): Boolean
}
