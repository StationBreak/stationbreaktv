// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import android.content.res.Resources
import tv.stationbreak.core.ui.ProgramText
import tv.stationbreak.core.ui.R
import java.time.ZoneId

/** The words of a row's "where is it now" lines (#1627): resources in the app, a plain fake in JVM tests. */
interface WhereCopy {
    val offAir: String
    val nowhere: String
    val notScheduled: String

    fun channel(
        number: Int,
        name: String,
    ): String

    fun on(channels: String): String

    fun onMore(
        channels: String,
        more: Int,
    ): String

    fun next(
        time: String,
        channel: String,
    ): String

    fun onNow(channel: String): String

    companion object {
        fun from(resources: Resources): WhereCopy =
            object : WhereCopy {
                override val offAir = resources.getString(R.string.changes_where_off_air)
                override val nowhere = resources.getString(R.string.changes_where_nowhere)
                override val notScheduled = resources.getString(R.string.changes_where_not_scheduled)

                override fun channel(
                    number: Int,
                    name: String,
                ) = resources.getString(R.string.changes_where_channel, number, name)

                override fun on(channels: String) = resources.getString(R.string.changes_where_on, channels)

                override fun onMore(
                    channels: String,
                    more: Int,
                ) = resources.getString(R.string.changes_where_on_more, channels, more)

                override fun next(
                    time: String,
                    channel: String,
                ) = resources.getString(R.string.changes_where_next, time, channel)

                override fun onNow(channel: String) = resources.getString(R.string.changes_where_on_now, channel)
            }
    }
}

/**
 * What a row says of where its title is: "carried by" and "next airing" as two separate lines (a built day holds only
 * part of a channel's titles). A hidden title is off the air; a title no channel carries says so; one a channel carries
 * with no airing in the built days says it is not on the schedule yet. Empty for a gone title, and when [where] could
 * not be read. Nothing here logs.
 */
object ChangesWhere {
    /** Channels named before the rest are counted ("and 2 more"). */
    const val NAMED = 3

    @Suppress("LongParameterList") // Primitives and the copy, as ProgramText takes them.
    fun lines(
        row: ChangeRow,
        copy: WhereCopy,
        zone: ZoneId,
        is24h: Boolean,
    ): List<String> =
        when {
            row.title == ChangeTitleKind.Gone -> emptyList()
            row.what == ChangeWhat.Hidden || row.what == ChangeWhat.HiddenMarkedExplicit -> listOf(copy.offAir)
            else -> row.where?.let { where(it, copy, zone, is24h) }.orEmpty()
        }

    private fun channelOf(
        channel: ChangeChannel,
        copy: WhereCopy,
    ) = copy.channel(channel.number, channel.name)

    private fun where(
        where: ChangeWhere,
        copy: WhereCopy,
        zone: ZoneId,
        is24h: Boolean,
    ): List<String> {
        val carriedBy = where.carriedBy
        val named = carriedBy.take(NAMED).joinToString(", ") { copy.channel(it.number, it.name) }
        val more = carriedBy.size - NAMED
        val next = where.next
        val second =
            when {
                next == null -> copy.notScheduled
                next.onAirNow -> copy.onNow(channelOf(next.channel, copy))
                else -> copy.next(ProgramText.dayTime(next.startMs, zone, is24h), channelOf(next.channel, copy))
            }
        return when {
            carriedBy.isEmpty() -> listOf(copy.nowhere)
            more > 0 -> listOf(copy.onMore(named, more), second)
            else -> listOf(copy.on(named), second)
        }
    }
}
