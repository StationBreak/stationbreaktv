// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.ServerKindSelection
import javax.inject.Singleton

/**
 * The one selection of which adapter the calls before a session go to (#1350). The router reads it, detection writes
 * it, the stored server record sets it at launch (see `PinSyncingServerSettings`), and the screens follow it (#1351).
 * Apart from `MediaServerModule` so a test that swaps the media server keeps it.
 */
@Module
@InstallIn(SingletonComponent::class)
object ServerKindModule {
    @Provides
    @Singleton
    fun serverKindSelection(): ServerKindSelection = ServerKindSelection()
}
