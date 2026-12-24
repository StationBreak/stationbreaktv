// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.app.chip.LineupChangesAdapter
import tv.stationbreak.app.chip.TitleChipAdapter
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.kids.KidsLock
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.lineup.BuiltInScheduleSource
import tv.stationbreak.core.domain.lineup.BuiltInTitleWhereabouts
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.RestOfToday
import tv.stationbreak.core.domain.lineup.TitleWhereabouts
import tv.stationbreak.core.domain.lineup.chip.ChipPin
import tv.stationbreak.core.domain.lineup.chip.LineupChanges
import tv.stationbreak.core.domain.lineup.chip.PinGrace
import tv.stationbreak.core.domain.lineup.chip.TitleChip
import tv.stationbreak.core.domain.store.StoreEntitlement
import tv.stationbreak.core.ui.chip.LineupChangesPort
import tv.stationbreak.core.ui.chip.TitleChipPort
import javax.inject.Singleton

/**
 * The hide and age-gate chip (#991): the one PIN grace window (in memory, ended by [StationBreakApp] when the app goes
 * to the background or the screen turns off), the chip over the household's list, and the port the guide and live TV
 * show it through, and the Lineup changes screen's list, undo and "Rebuild rest of today" (bound in LineupModule),
 * over the same list and the same grace window. The chip only reads the Family Mode PIN; it has no way to change or
 * turn off the lock.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object TitleChipModule {
    @Provides
    @Singleton
    fun pinGrace(clock: MonotonicClock): PinGrace = PinGrace(clock)

    @Provides
    @Singleton
    fun chipPin(
        lock: KidsLock,
        grace: PinGrace,
    ): ChipPin = ChipPin(lock, grace)

    @Provides
    @Singleton
    fun titleChip(
        overrides: HouseholdOverrideStore,
        library: LibraryRepository,
        pin: ChipPin,
        pro: ProEntitlement,
        entitlement: StoreEntitlement,
    ): TitleChip = TitleChip(overrides, library.activeAccount(), pin, pro, entitlement.available)

    @Provides
    @Singleton
    fun titleWhereabouts(
        source: BuiltInScheduleSource,
        library: LibraryRepository,
    ): TitleWhereabouts = BuiltInTitleWhereabouts(source, library)

    @Provides
    @Singleton
    fun lineupChanges(
        overrides: HouseholdOverrideStore,
        library: LibraryRepository,
        pin: ChipPin,
        pro: ProEntitlement,
        whereabouts: TitleWhereabouts,
    ): LineupChanges = LineupChanges(overrides, library, library.activeAccount(), pin, pro, whereabouts)

    @Provides
    @Singleton
    fun lineupChangesPort(
        changes: LineupChanges,
        rest: RestOfToday,
        pin: ChipPin,
    ): LineupChangesPort = LineupChangesAdapter(changes, rest, pin)

    @Provides
    @Singleton
    fun titleChipPort(
        chip: TitleChip,
        changes: LineupChangesPort,
    ): TitleChipPort = TitleChipAdapter(chip, changes)
}
