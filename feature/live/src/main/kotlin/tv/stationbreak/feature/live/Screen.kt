// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.playback.StreamFacts

/** What is playing, for the overlays: the banner of its block (as the picture's banner reads) and the item. */
internal class Playing(
    val banner: Banner,
    val itemId: CanonicalId?,
    /** The channel and the block as they were tuned (the block's real start and end, which an edit does not move). */
    val channel: ChannelId,
    val block: AiringBlock,
    /** Names this showing of the program: it survives [Screen.widenNext], and a new tune makes a new one. */
    val token: Any = Any(),
)

/**
 * What the live screen shows: the sitting's own state, with [LiveState.Choosing] laid over it while the viewer moves
 * the channel number (spec 15). The sitting keeps writing [value] as it follows its channel (a boundary cut, the banner
 * fading) and never knows about the overlay; while one is up, those writes are kept and not published, and [drop]
 * brings the latest back. One lock covers both sides, since the sitting and the flipping run as separate coroutines.
 */
@Suppress("TooManyFunctions") // One lock over what the screen shows: each way it changes is a function.
internal class Screen(
    initial: LiveState,
    /** Told the channel number each time the number on screen changes (a log line: a number, nothing else, #399). */
    private val onNumber: (Int) -> Unit = {},
    /** True when a previous channel exists for Last to go to (the actions banner's [Banner.hasLast]). */
    val hasLast: () -> Boolean = { false },
) {
    private val out = MutableStateFlow(initial)
    private val labelOut = MutableStateFlow(pictureLabelOf(initial, null))
    private var shown = initial
    private var choosing: LiveState.Choosing? = null
    private var committed = false
    private var lastNumber = NO_NUMBER

    // After a commit the old picture is gone (the tuner stops) until the new sitting writes its first state.
    private var stale = false
    private var held: LiveState.Choosing? = null
    private var handedOver = false
    private var playing: Playing? = null
    private val infoOut = MutableStateFlow<LiveInfo?>(null)

    /** What the screen shows of the transport while the viewer is behind or paused; null while live. */
    val transport = MutableStateFlow<TransportView?>(null)

    /** What the screen shows, [LiveState.Choosing] included. */
    val flow: StateFlow<LiveState> = out.asStateFlow()

    /**
     * What the label on the guide's picture says (#722): kept with [flow], and from what is playing, so it still names
     * the show once the banner has gone.
     */
    val pictureLabel: StateFlow<PictureLabel?> = labelOut.asStateFlow()

    // Publishes [state] with the label that goes with it. Under the lock, like every write.
    private fun publish(state: LiveState) {
        if (state is LiveState.Choosing && state.target.number != lastNumber) {
            lastNumber = state.target.number
            onNumber(state.target.number)
        } else if (state !is LiveState.Choosing) {
            lastNumber = NO_NUMBER
        }
        out.value = state
        labelOut.value = pictureLabelOf(state, playing?.banner)
    }

    /** The program info overlay, when one is open. A new state from the sitting or a flip closes it. */
    val info: StateFlow<LiveInfo?> = infoOut.asStateFlow()

    /** What the picture shows now, while it plays; null otherwise. */
    val nowPlaying: Playing? get() = synchronized(this) { playing.takeIf { shown is LiveState.Watching } }

    /**
     * The sitting's state, which a [LiveState.Choosing] hides. Written by the sitting; the overlays use [overlay]. Any
     * write here closes the info overlay: the program it names is no longer the one on.
     */
    var value: LiveState
        get() = synchronized(this) { shown }
        set(next) =
            synchronized(this) {
                shown = next
                if (next !is LiveState.Watching) playing = null
                infoOut.value = null
                if (handedOver) {
                    stale = false
                    handedOver = false
                    // A hold put back by [drop] ends with the first state the new sitting writes.
                    if (committed) {
                        choosing = null
                        committed = false
                    }
                }
                if (choosing == null) publish(next)
            }

    /** The picture plays: [next] is its banner state, and [what] the program on (for the overlays). */
    fun watching(
        next: LiveState.Watching,
        what: Playing,
    ) = synchronized(this) {
        value = next
        playing = what
        // The state above was labelled before the playing show was set, which a banner-less Watching needs.
        labelOut.value = pictureLabelOf(out.value, what.banner)
    }

    // How many times the viewer has touched the actions banner (a key, a picker opening): the clock of a banner that
    // reopened by itself lapses only if nothing touched it since.
    private var touched = 0

    /** The count of touches so far; read when a reopened banner's clock starts. */
    val touches: Int get() = synchronized(this) { touched }

    /** The viewer touched the actions banner: its own clock has taken over from a reopened banner's. */
    fun touch() = synchronized(this) { touched++ }

    /** Hides the actions banner a switch reopened, once its clock runs out: not with a picker open or after a touch. */
    fun hideReopened(
        token: Any,
        since: Int,
    ) = synchronized(this) {
        val banner = (shown as? LiveState.Watching)?.banner
        val idle = touched == since && banner?.picker == null
        if (playing?.token === token && banner?.actions == true && idle) overlay(LiveState.Watching(null))
    }

    /** Hides the plain tune banner of the showing [token] (the linger ran out). */
    fun hideBanner(token: Any) =
        synchronized(this) {
            val now = shown
            if (playing?.token === token && now is LiveState.Watching && now.banner?.actions == false) {
                value = LiveState.Watching(null)
            }
        }

    /**
     * Fills in the "Next" of what [expect] showed, if it is still what is on (else the answer is dropped). The plain
     * tune banner changes in place; the actions banner keeps its own state, which its timer holds, and gets the line
     * the next time it is opened.
     */
    fun widenNext(
        expect: Playing,
        next: NextProgram,
    ) = synchronized(this) {
        val now = playing
        if (now?.token === expect.token) {
            playing = Playing(now.banner.copy(next = next), now.itemId, now.channel, now.block, now.token)
            val state = shown
            val banner = (state as? LiveState.Watching)?.banner
            if (banner != null && !banner.actions) {
                shown = LiveState.Watching(banner.copy(next = next))
                if (choosing == null) publish(shown)
            }
        }
    }

    /**
     * Updates the stream facts of the play on [block] after an in-place switch (no new tune): the banner it keeps, and
     * the one on screen, so the stream line and the chips say what plays. Dropped if another block is on by now.
     */
    fun restream(
        block: AiringBlock,
        facts: StreamFacts,
    ) = synchronized(this) {
        val now = playing ?: return
        if (now.block.startMs != block.startMs) return
        playing = Playing(now.banner.copy(stream = facts), now.itemId, now.channel, now.block, now.token)
        val banner = (shown as? LiveState.Watching)?.banner ?: return
        shown = LiveState.Watching(banner.copy(stream = facts))
        if (choosing == null) publish(shown)
    }

    /** Hides the actions banner when its clock runs out, unless a picker is open over it (its clock is suspended). */
    fun hideActions() =
        synchronized(this) {
            val banner = (shown as? LiveState.Watching)?.banner
            if (banner != null && banner.actions && banner.picker == null) overlay(LiveState.Watching(null))
        }

    /** An overlay's write over the playing picture: published like [value], but the info overlay stays. */
    fun overlay(next: LiveState.Watching) =
        synchronized(this) {
            shown = next
            if (choosing == null) publish(next)
        }

    /** Opens, replaces or (null) closes the info overlay. */
    fun showInfo(next: LiveInfo?) {
        infoOut.value = next
    }

    /** Replaces [expect] with [next], only if it is still the one open (a fetch that lands late is dropped). */
    fun updateInfo(
        expect: LiveInfo,
        next: LiveInfo,
    ) = infoOut.compareAndSet(expect, next)

    /** True only while the sitting's picture is up: it is Watching, and no commit is waiting on the new sitting. */
    val pictureUp: Boolean get() = synchronized(this) { !stale && shown is LiveState.Watching }

    /** What is playing now, as it was tuned; null while no picture is up (tuning, or a commit not yet taken over). */
    val playingNow: Playing? get() = synchronized(this) { playing.takeIf { !stale && shown is LiveState.Watching } }

    fun compareAndSet(
        expect: LiveState,
        update: LiveState,
    ): Boolean =
        synchronized(this) {
            if (shown != expect) return false
            value = update
            true
        }

    /** The number moves: show [state] over whatever the sitting shows. A press replaces a commit's hold. */
    fun choose(state: LiveState.Choosing) =
        synchronized(this) {
            choosing = state
            committed = false
            infoOut.value = null
            publish(state)
        }

    /** A commit: keep the number up, over snow, until the new sitting's first state replaces it. */
    fun commit(state: LiveState.Choosing) =
        synchronized(this) {
            choosing = state
            committed = true
            held = state
            infoOut.value = null
            stale = true
            handedOver = false
            publish(state)
        }

    /** The new sitting has started: its next write replaces a commit's hold. A newer press is left alone. */
    fun handOver() =
        synchronized(this) {
            if (stale) handedOver = true
            if (committed) {
                choosing = null
                committed = false
            }
        }

    /** Back to what the sitting shows (the end of the run, or a flip that went nowhere). */
    fun drop() =
        synchronized(this) {
            choosing = null
            committed = false
            publish(shown)
        }

    /**
     * A full wrap back to the channel a commit chose. While that commit still waits for its new sitting the picture
     * shown is the old channel's, so the commit's number goes back up over snow instead. Once the sitting has written
     * a state ([stale] is false, which also makes the kept [held] harmless) it is a plain [drop].
     */
    fun wrapBack() =
        synchronized(this) {
            val hold = held.takeIf { stale }
            choosing = hold
            committed = hold != null
            publish(hold ?: shown)
        }
}

private const val NO_NUMBER = -1
