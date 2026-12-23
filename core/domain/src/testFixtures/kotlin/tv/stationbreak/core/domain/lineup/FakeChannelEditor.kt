// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import tv.stationbreak.core.domain.LibraryAccount

/**
 * A [ChannelEditor] for feature tests: it records what it was asked and answers as told. By default every change is
 * [ChangeResult.Done] and a reset is [ResetResult.Chosen].
 */
class FakeChannelEditor(
    access: LineupAccess = LineupAccess.Editable,
) : ChannelEditor {
    private val accessNow = MutableStateFlow(access)

    /** Every change asked for, in order. */
    val changes = mutableListOf<Pair<LibraryAccount, ChannelChange>>()

    /** The accounts reset, in order. */
    val resets = mutableListOf<LibraryAccount>()

    /** The accounts forgotten, in order. */
    val forgets = mutableListOf<LibraryAccount>()

    /** What [forget] answers next: false is a lineup that could not be removed. */
    var forgetResult = true

    /** What [change] answers next. */
    var changeResult: ChangeResult = ChangeResult.Done

    /** What [reset] answers next. */
    var resetResult: ResetResult = ResetResult.Chosen

    /** What [peekMovedNotices] answers until [acknowledgeMoved] clears it: the pending notices, as the lineup holds them. */
    var moved: List<MovedChannel> = emptyList()

    /** How many times [peekMovedNotices] was called. */
    var peeks = 0

    /** How many times [acknowledgeMoved] was called. */
    var acknowledgements = 0

    /** What [acknowledgeMoved] answers; false is a save that failed, and leaves [moved] pending. */
    var acknowledgeSaves = true

    fun setAccess(value: LineupAccess) {
        accessNow.value = value
    }

    override fun access(account: LibraryAccount): Flow<LineupAccess> = accessNow

    override suspend fun change(
        account: LibraryAccount,
        change: ChannelChange,
    ): ChangeResult {
        changes += account to change
        return changeResult
    }

    override suspend fun reset(account: LibraryAccount): ResetResult {
        resets += account
        return resetResult
    }

    override suspend fun forget(account: LibraryAccount): Boolean {
        forgets += account
        return forgetResult
    }

    override suspend fun peekMovedNotices(account: LibraryAccount): List<MovedChannel> {
        peeks++
        return moved
    }

    override suspend fun acknowledgeMoved(account: LibraryAccount): Boolean {
        acknowledgements++
        if (acknowledgeSaves) moved = emptyList()
        return acknowledgeSaves
    }
}
