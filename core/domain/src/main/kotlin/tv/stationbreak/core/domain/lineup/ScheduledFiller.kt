// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.filler.AiredFiller
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.engine.lineup.rulesAt as dayRulesAt

/** The rules of [Scheduled]'s day: its starter's or custom channel's own, null for a leftovers or unusable channel. */
internal fun Scheduled.dayRules(): ChannelRules? =
    when (val source = channel.source) {
        is ChannelSource.Starter -> dayRulesAt(moveMarkerMs, source, dayStartMs)
        is ChannelSource.Custom -> dayRulesAt(moveMarkerMs, source, dayStartMs)
        is ChannelSource.Leftovers, is ChannelSource.Unusable -> null
    }

/** The filler [Scheduled]'s day airs (its viewer's choice, else its rules', else the default, #1821), null for none. */
internal fun Scheduled.filler(): AiredFiller? = dayRules()?.let { fillers.aired(channel.id, it, dayStartMs) }
