// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.data.net.MediaClientSource

/**
 * The Emby adapter (#43) as the graph sees it: a `MediaServer` and the player's media client, nothing of
 * `:data:emby`. The debug, benchmark and release builds have an implementation (`src/embyAdapters`, with `:data:emby`
 * as a `debugImplementation`, a `benchmarkImplementation` and a `releaseImplementation`); the matrix and Baseline
 * Profile build types have none. The graph asks for an `Optional<EmbyAdapters>` and reads it only when
 * `BuildConfig.EMBY_ENABLED` is on, which only those three build types can be.
 */
internal interface EmbyAdapters {
    fun server(): MediaServer

    fun mediaClient(): MediaClientSource
}

/** Declares the binding absent unless a build variant supplies it. */
@Module
@InstallIn(SingletonComponent::class)
internal interface EmbyAdaptersModule {
    @BindsOptionalOf
    fun embyAdapters(): EmbyAdapters
}
