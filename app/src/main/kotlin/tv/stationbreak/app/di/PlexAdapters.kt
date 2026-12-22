// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.data.net.MediaClientSource

/**
 * The Plex adapter (#1492) as the graph sees it: a `MediaServer` and the player's media client, nothing of
 * `:data:plex`. As with [EmbyAdapters], only the debug and benchmark builds have an implementation
 * (`src/plexAdapters`, with `:data:plex` as a `debugImplementation` and a `benchmarkImplementation`), so a release
 * build holds no Plex class and the dex scan (#1504) has nothing to find. The graph asks for an
 * `Optional<PlexAdapters>` and reads it only when `BuildConfig.PLEX_ENABLED` is on, which only a debug or benchmark
 * build can be.
 */
internal interface PlexAdapters {
    fun server(): MediaServer

    fun mediaClient(): MediaClientSource
}

/** Declares the binding absent unless a build variant supplies it. */
@Module
@InstallIn(SingletonComponent::class)
internal interface PlexAdaptersModule {
    @BindsOptionalOf
    fun plexAdapters(): PlexAdapters
}
