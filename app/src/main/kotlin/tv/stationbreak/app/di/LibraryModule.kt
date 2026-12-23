// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import android.content.Context
import android.util.Log
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.AccountCache
import tv.stationbreak.core.domain.AccountCaches
import tv.stationbreak.core.domain.DayStore
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.HouseholdOverlay
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.InMemoryDays
import tv.stationbreak.data.library.CollectionRelist
import tv.stationbreak.data.library.HistoryRetention
import tv.stationbreak.data.library.RoomLibraryRepository
import tv.stationbreak.data.settings.overrides.FileHouseholdOverrideStore
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * The saved library (F0.6, spec 06 Unit 2): the Room-backed repository behind the [LibraryRepository] port, and the
 * same object as the [AccountCache] the session repository tells about sign-in and sign-out. `core:*` holds no Room, so
 * the binding is here (MODULES.md, "Hilt in pure modules"). The database file opens on its first query, off the main
 * thread.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object LibraryModule {
    @Provides
    @Singleton
    fun roomLibraryRepository(
        @ApplicationContext context: Context,
    ): RoomLibraryRepository {
        val relist = CollectionRelist()
        // Numbers only (a hold the clock guard kept past its end, say). Logging is best effort.
        val report: (String) -> Unit = { runCatching { Log.i(SYNC_TAG, it) } }
        return RoomLibraryRepository.create(context, Clock.System, HistoryRetention(), relist, report)
    }

    /**
     * This TV's household hides and band moves (#991), one file per account. Never read by the sync, the repository
     * below, or anything that talks to the server.
     */
    @Provides
    @Singleton
    fun householdOverrideStore(
        @ApplicationContext context: Context,
    ): HouseholdOverrideStore = FileHouseholdOverrideStore(context)

    /**
     * The library the lineup reads: the saved one with the household's list laid over it ([HouseholdOverlay]), so the
     * planner, the day build, the previews and the repair all see the same hides and moves. The sync, which writes
     * the saved library, takes [RoomLibraryRepository] itself and never sees the list.
     */
    @Provides
    fun libraryRepository(
        repository: RoomLibraryRepository,
        overrides: HouseholdOverrideStore,
    ): LibraryRepository = HouseholdOverlay(repository, overrides)

    /**
     * What sign-in and sign-out tell: the saved library first, then the built days made from it, in memory (#1416) and
     * on disk (#480). A sign-out (forget) drops the account's days in both; a switch to another account (useAccount)
     * does not drop the previous account's in-memory days. The lineup is not told: channel choices survive sign-out.
     * Telling it never makes the schedule source: [InMemoryDays] only holds it once the lineup graph has made it.
     */
    @Provides
    fun accountCache(
        repository: LibraryRepository,
        memory: InMemoryDays,
        days: DayStore,
    ): AccountCache = AccountCaches(repository, memory, days)

    /** The schedule source's days in memory, held by `LineupModule` once it makes the source. */
    @Provides
    @Singleton
    fun inMemoryDays(): InMemoryDays = InMemoryDays()

    private const val SYNC_TAG = "Sync"
}
