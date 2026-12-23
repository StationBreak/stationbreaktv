// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.app.timings.TuneTimingsAdapter
import tv.stationbreak.core.ui.timings.TuneTimingsPort
import tv.stationbreak.feature.live.RecentFlips
import javax.inject.Singleton

/**
 * The Tune timings screen's list (#553): the guide's Settings reads the running live channel's recent flips through
 * [TuneTimingsPort], and the guide never sees live TV. Read-only, in memory, and it sends nothing anywhere.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object TuneTimingsModule {
    @Provides
    @Singleton
    fun tuneTimingsPort(recent: RecentFlips): TuneTimingsPort = TuneTimingsAdapter(recent)
}
