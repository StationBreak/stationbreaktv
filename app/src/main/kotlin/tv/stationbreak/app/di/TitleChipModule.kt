// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.app.chip.TitleChipAdapter
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.kids.KidsLock
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.chip.ChipPin
import tv.stationbreak.core.domain.lineup.chip.PinGrace
import tv.stationbreak.core.domain.lineup.chip.TitleChip
import tv.stationbreak.core.domain.store.StoreEntitlement
import tv.stationbreak.core.ui.chip.TitleChipPort
import javax.inject.Singleton

/**
 * The hide and age-gate chip (#991): the one PIN grace window (in memory, ended by [StationBreakApp] when the app goes
 * to the background or the screen turns off), the chip over the household's list, and the port the guide and live TV
 * show it through. The chip only reads the Family Mode PIN; it has no way to change or turn off the lock.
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
    fun titleChipPort(chip: TitleChip): TitleChipPort = TitleChipAdapter(chip)
}
