// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.annotation.StringRes
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.stan.StanScene
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.CardNote
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.R

/** One string resource and the arguments it is formatted with: copy is never joined from pieces. */
internal data class Phrase(
    @param:StringRes val id: Int,
    val args: List<Any> = emptyList(),
)

/**
 * What one of Stan's station screens says (DESIGN.md, Station Screen): [headline] is Stan's one line in capitals (two
 * lines are one string with a line break), [status] the plain teletype status, [detail] the grey line under it. [spoken]
 * is what a screen reader is told, once and politely: the plain status, never Stan's joke; null for a screen whose
 * banner says it already, or only the plain status when a banner over the screen says the rest. [tag] is the
 * screen's root test tag; its lines have their own. [statusName] follows the status after " · " on the same line,
 * or stands on a second status line when the two do not fit the column (SPEC Q14).
 */
internal data class StanScreenSpec(
    val scene: StanScene,
    val headline: Phrase,
    val status: Phrase,
    val detail: Phrase?,
    val spoken: Phrase?,
    val tag: String,
    val statusName: String? = null,
)

/**
 * The standby screen while channel [number] tunes, with its [name] after the number on the status line (SPEC Q14: the
 * number is never cut, only the name's end is) and the programme's [title] when it is known.
 */
internal fun tuningSpec(
    number: Int,
    name: String?,
    title: String?,
): StanScreenSpec {
    val named = name?.trim()?.takeIf { it.isNotEmpty() }
    return StanScreenSpec(
        scene = StanScene.Standby,
        headline = Phrase(R.string.live_stan_standby_headline),
        status = Phrase(R.string.live_stan_tuning_status, listOf(number)),
        detail = title?.takeIf { it.isNotBlank() }?.let { Phrase(R.string.live_stan_programme, listOf(it)) },
        // The slate says the channel itself: the status line is hidden from a screen reader (Stan's joke).
        spoken =
            named?.let { Phrase(R.string.live_stan_spoken_tuning_named, listOf(number, it)) }
                ?: Phrase(R.string.live_stan_spoken_tuning, listOf(number)),
        tag = LiveTags.STAN_STANDBY,
        statusName = named,
    )
}

/** The standby screen while the lineup is still being built: no channel to name yet, so the status says why. */
internal fun buildingSpec(): StanScreenSpec =
    StanScreenSpec(
        scene = StanScene.Standby,
        headline = Phrase(R.string.live_stan_standby_headline),
        status = Phrase(R.string.live_stan_building_status),
        detail = null,
        // No banner says it: the screen does, once.
        spoken = Phrase(R.string.live_stan_spoken_building),
        tag = LiveTags.STAN_STANDBY,
    )

/** The standby screen while live starts, before anything is chosen: no channel to name, and no banner over it. */
internal fun startingSpec(): StanScreenSpec =
    StanScreenSpec(
        scene = StanScene.Standby,
        headline = Phrase(R.string.live_stan_standby_headline),
        status = Phrase(R.string.live_stan_starting_status),
        detail = null,
        // No banner says it: the screen does, once.
        spoken = Phrase(R.string.live_stan_spoken_starting),
        tag = LiveTags.STAN_STARTING,
    )

/** Signed in, but no channel is on the air: Stan shrugs, and the detail says where channels are switched on. */
internal fun noChannelsSpec(): StanScreenSpec =
    StanScreenSpec(
        scene = StanScene.NoSignal,
        headline = Phrase(R.string.live_stan_no_channels_headline),
        status = Phrase(R.string.live_stan_no_channels_status),
        detail = Phrase(R.string.live_stan_no_channels_detail),
        spoken = Phrase(R.string.live_stan_spoken_no_channels),
        tag = LiveTags.NO_CHANNELS,
    )

/** None of this TV's libraries is available (spec 26): Stan shrugs, and the detail says where to choose them. */
internal fun noLibrariesSpec(): StanScreenSpec =
    StanScreenSpec(
        scene = StanScene.NoSignal,
        headline = Phrase(R.string.live_stan_no_libraries_headline),
        status = Phrase(R.string.live_stan_no_libraries_status),
        detail = Phrase(R.string.live_stan_no_libraries_detail),
        spoken = Phrase(R.string.live_stan_spoken_no_libraries),
        tag = LiveTags.NO_LIBRARIES,
    )

/** The screen for a show that is missing or will not play. No banner is drawn over it, so it says the whole line. */
internal fun difficultiesSpec(): StanScreenSpec =
    StanScreenSpec(
        scene = StanScene.Trouble,
        headline = Phrase(R.string.live_stan_trouble_headline),
        status = Phrase(R.string.live_stan_trouble_status),
        detail = Phrase(R.string.live_stan_trouble_detail),
        spoken = Phrase(R.string.live_stan_spoken_trouble),
        tag = LiveTags.DIFFICULTIES,
    )

/**
 * The off-air screen for a gap, a show that ended or a card with a [note]. Without a note, when [upNext] is known the
 * detail says when the channel returns, in the time [time] writes; without either it has the status alone. No banner
 * is drawn over it, so what is spoken is the whole line.
 */
internal fun offAirSpec(
    upNext: Banner?,
    note: CardNote?,
    time: (Long) -> String,
): StanScreenSpec {
    val (detail, spoken) =
        when {
            note == CardNote.NotInLibrary -> {
                Phrase(R.string.live_stan_offair_next) to Phrase(R.string.live_stan_spoken_offair_next)
            }

            note is CardNote.OffTheAir -> {
                Phrase(R.string.live_stan_offair_now_on, listOf(note.nowOn)) to
                    Phrase(R.string.live_stan_spoken_offair_now_on, listOf(note.channelName, note.nowOn))
            }

            upNext != null -> {
                val returns = listOf(upNext.channelName, time(upNext.slotStartMs))
                Phrase(R.string.live_stan_offair_returns, returns) to
                    Phrase(R.string.live_stan_spoken_offair_returns, returns)
            }

            else -> {
                null to Phrase(R.string.live_stan_spoken_offair)
            }
        }
    return StanScreenSpec(
        scene = StanScene.OffAir,
        headline = Phrase(R.string.live_stan_offair_headline),
        status = Phrase(R.string.live_stan_offair_status),
        detail = detail,
        spoken = spoken,
        tag = LiveTags.STAN_OFF_AIR,
    )
}

/** True while [state] has no picture and is changing channel: the states the viewer chooses Stan or snow for. */
internal fun isChangingChannel(state: LiveState): Boolean {
    val noPicture = state is LiveState.Choosing && !state.overPicture
    return state is LiveState.Tuning || noPicture
}

/**
 * Stan's screen for [state], or null when [state] has none: the picture and the sign-in hand-over have none, a start
 * or a lineup still being built has him stand by, no channels or no libraries has him shrug, and a channel change
 * shows snow when [change] says so. The difficulties, ident, starting, building and empty screens are not part of the
 * choice; only the change of channel is. A slate has no banner over it (SPEC §3.10), so
 * what is spoken is the whole line.
 */
internal fun stanSpecOf(
    state: LiveState,
    change: ChannelChangeStyle,
    time: (Long) -> String,
): StanScreenSpec? =
    when {
        isChangingChannel(state) && change == ChannelChangeStyle.Snow -> {
            null
        }

        state is LiveState.Tuning -> {
            tuningSpec(state.banner.number, state.banner.channelName, state.banner.title)
        }

        state is LiveState.Choosing -> {
            if (state.overPicture) null else tuningSpec(state.target.number, state.target.name, null)
        }

        state is LiveState.TechnicalDifficulties -> {
            difficultiesSpec()
        }

        state is LiveState.Ident -> {
            offAirSpec(state.upNext, state.note, time)
        }

        else -> {
            namelessSpecOf(state)
        }
    }

/** True when [state] shows one of Stan's slates, which no banner is drawn over (SPEC 3.10): not snow, no picture. */
internal fun showsSlate(
    state: LiveState,
    change: ChannelChangeStyle,
) = stanSpecOf(state, change) { "" } != null

// The screens that name no channel: each of these states has its one. Every state is listed, so a new one has to
// say what it shows; the states [stanSpecOf] handles before this, the picture and the sign-in hand-over have none here.
private fun namelessSpecOf(state: LiveState): StanScreenSpec? =
    when (state) {
        LiveState.Starting -> startingSpec()

        LiveState.BuildingChannels -> buildingSpec()

        LiveState.NoChannels -> noChannelsSpec()

        LiveState.NoLibraries -> noLibrariesSpec()

        is LiveState.Tuning,
        is LiveState.Choosing,
        is LiveState.TechnicalDifficulties,
        is LiveState.Ident,
        is LiveState.Watching,
        LiveState.SignedOut,
        -> null
    }
