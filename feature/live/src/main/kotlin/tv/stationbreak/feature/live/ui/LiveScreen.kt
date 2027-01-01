// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.emptyFlow
import tv.stationbreak.core.ui.BroadcastColors
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.ProgramCopy
import tv.stationbreak.core.ui.ProgramInfoOverlay
import tv.stationbreak.core.ui.ProgramText
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.SlateLayout
import tv.stationbreak.core.ui.chip.TitleChipButton
import tv.stationbreak.core.ui.chip.TitleChipPort
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveInfo
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.TransportView
import java.time.ZoneId

/**
 * What the live channel shows for [state] (spec 14). Stateless: the machine in `LiveChannel` decides, this draws.
 *
 * [surface] is the video surface and is always the bottom layer, composed in the same place for every state, so the
 * picture is there the moment the player has one. Everything else is drawn over it and opaque, except the banner while
 * the picture plays, so snow and slates never let a half-ready picture show through.
 *
 * [transport], while the viewer is paused or behind, draws the placeholder transport strip over the picture; [nowMs]
 * is the clock its times are in (the machine's, which the host passes in).
 *
 * [info] is the program info overlay (spec 17), over the picture in place of the banner; the actions banner's buttons
 * send their [LiveCommand] to [onCommand].
 *
 * [guide], while the program guide is open (spec 17), is drawn over the picture, which moves to the guide's corner
 * (`ScreenLayout.pictureRect` of the safe area): the guide is told that rectangle and leaves it clear. The surface
 * stays where it is in the composition and only its modifier changes, so the one surface is never made again and the
 * picture plays on. What stands in for a picture (snow, the cards) is drawn in the corner too, cut to it; the banners
 * and the info overlay make way for the guide, which says the same. [pictureLabel] is the one thing drawn over that
 * picture for the guide: a bar along its top edge that says which channel it is and what is on (#722), since the
 * guide's panel describes whatever is highlighted, not what plays. Captions stay hidden in the corner.
 *
 * [changeStyle] is the viewer's choice of what shows while the channel changes: Stan's standby screen, or snow.
 */
@Suppress("LongParameterList") // The state, its overlays, the transport and its clock, and the surface.
@Composable
internal fun LiveScreen(
    state: LiveState,
    info: LiveInfo? = null,
    onCommand: (LiveCommand) -> Unit = {},
    guide: (@Composable (pictureHole: DpRect) -> Unit)? = null,
    transport: TransportView? = null,
    nowMs: () -> Long = System::currentTimeMillis,
    pictureLabel: PictureLabel? = null,
    overviewScroll: ScrollState = rememberScrollState(),
    changeStyle: ChannelChangeStyle,
    chip: TitleChipPort? = TitleChipPort.None,
    cornerLogo: Boolean = false,
    frame: PictureFrame = PictureFrame.Full,
    demand: (@Composable () -> Unit)? = null,
    surface: @Composable () -> Unit,
) {
    // The snow's frames are made off the main thread when the screen comes up, ready before the first tune needs them:
    // only when the viewer chose snow, so Stan's viewers do not hold two megabytes of noise for nothing.
    LaunchedEffect(changeStyle) { if (changeStyle == ChannelChangeStyle.Snow) SnowFrames.get() }
    // One renderer for the screen's life: Stan's paths and glyphs are parsed once, not at each tune.
    ProvideStanRenderer {
        LiveSurface(
            state,
            info,
            onCommand,
            guide,
            transport,
            nowMs,
            pictureLabel,
            overviewScroll,
            changeStyle,
            chip,
            cornerLogo,
            frame,
            demand,
            surface,
        )
    }
}

@Suppress("LongParameterList") // LiveScreen's own parameters, past the renderer it provides.
@Composable
private fun LiveSurface(
    state: LiveState,
    info: LiveInfo?,
    onCommand: (LiveCommand) -> Unit,
    guide: (@Composable (pictureHole: DpRect) -> Unit)?,
    transport: TransportView?,
    nowMs: () -> Long,
    pictureLabel: PictureLabel?,
    overviewScroll: ScrollState,
    changeStyle: ChannelChangeStyle,
    chip: TitleChipPort?,
    cornerLogo: Boolean,
    frame: PictureFrame,
    demand: (@Composable () -> Unit)?,
    surface: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(BroadcastColors.Ink)) {
        val corner = remember(maxWidth, maxHeight) { pictureCorner(DpSize(maxWidth, maxHeight)) }
        Box(if (guide != null) Modifier.inRect(corner) else Modifier.fillMaxSize()) { surface() }
        if (guide != null) {
            Box(Modifier.inRect(corner).clipToBounds()) {
                PictureLayers(state, changeStyle, nowMs)
                pictureLabel?.let { PictureLabelBar(it, nowMs, Modifier.align(Alignment.BottomStart)) }
            }
            guide(corner)
        } else if (demand != null) {
            // On Demand is on (#1920): its layers take the live channel's place over the player.
            demand()
        } else {
            LiveLayers(state, info, onCommand, behind = transport != null, overviewScroll, changeStyle, nowMs, chip)
            TransportStrip(transport, nowMs)
            val clear = cornerBugClear(state, info, transport, guideOpen = false)
            val screen = DpSize(maxWidth, maxHeight)
            CornerBug(pictureLabel, state is LiveState.Watching, cornerLogo && clear, screen, frame)
        }
    }
}

/** Where the picture goes while the guide is open, on a [screen] of that size: the guide's corner. */
private fun pictureCorner(screen: DpSize): DpRect = ScreenLayout.pictureRect(screen)

/**
 * Exactly [rect] of the parent, which starts at the screen's top-left. Absolute: the corner is the same top-right in a
 * right-to-left layout, as the guide's hole is. The element takes the parent's whole size and places its content at
 * [rect] itself, so the parent's alignment (start, which a right-to-left layout mirrors) cannot move it; an offset
 * alone would be added to that mirrored place. An element equal for an equal [rect], so a recomposition (each key, each
 * state) leaves the node and its layout alone.
 */
private fun Modifier.inRect(rect: DpRect): Modifier = this then InRectElement(rect)

private data class InRectElement(
    val rect: DpRect,
) : ModifierNodeElement<InRectNode>() {
    override fun create() = InRectNode(rect)

    override fun update(node: InRectNode) {
        if (node.rect != rect) {
            node.rect = rect
            node.invalidateMeasurement()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "inRect"
        properties["rect"] = rect
    }
}

private class InRectNode(
    var rect: DpRect,
) : Modifier.Node(),
    LayoutModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val content = measurable.measure(Constraints.fixed(rect.width.roundToPx(), rect.height.roundToPx()))
        val x = rect.left.roundToPx()
        val y = rect.top.roundToPx()
        return layout(constraints.maxWidth, constraints.maxHeight) { content.place(x, y) }
    }
}

/**
 * What live TV shows in the guide's corner for [state] when there is no picture to show: Stan's screens (or snow while
 * tuning, when chosen) without their banners. Nothing over a picture (the guide says what is on), nor while signed out.
 */
@Composable
private fun PictureLayers(
    state: LiveState,
    changeStyle: ChannelChangeStyle,
    nowMs: () -> Long,
) {
    when (state) {
        is LiveState.Tuning -> {
            StationGround(state, changeStyle, nowMs, full = false)
        }

        is LiveState.Choosing -> {
            if (!state.overPicture) StationGround(state, changeStyle, nowMs, full = false)
        }

        is LiveState.Ident -> {
            // A channel with filler shows its station-ID card in the corner too, not Stan's off-the-air screen.
            IdentLayers(state, changeStyle, nowMs, full = false)
        }

        is LiveState.TechnicalDifficulties,
        LiveState.Starting,
        LiveState.BuildingChannels,
        LiveState.NoChannels,
        LiveState.NoLibraries,
        -> {
            StationGround(state, changeStyle, nowMs, full = false)
        }

        is LiveState.Watching, LiveState.SignedOut -> {
            Unit
        }
    }
}

/**
 * The ident card: the station-ID card for a channel with filler, else the snow and, when [full], the up-next banner
 * (the guide's corner has no banner).
 */
@Composable
private fun IdentLayers(
    state: LiveState.Ident,
    changeStyle: ChannelChangeStyle,
    nowMs: () -> Long,
    full: Boolean = true,
) {
    val filler = state.filler
    val channel = state.channel
    if (filler != null && channel != null) {
        val id = stationIdOf(channel, state.upNext, state.later, filler.untilMs)
        // In the guide's tube only the slate's opening content is drawn (no tube frame, sign-off row or clock), laid
        // out at the slate opening's size and scaled into the guide's opening, as video is (SPEC Q19).
        if (full) {
            StationIdCard(id, filler.fromMs, filler.untilMs, nowMs, fourByThree = false)
        } else {
            CoverFit(SlateLayout.OpeningSize, Modifier.fillMaxSize()) {
                StationIdCard(id, filler.fromMs, filler.untilMs, nowMs, fourByThree = false, framed = false)
            }
        }
    } else {
        StationGround(state, changeStyle, nowMs, full)
    }
}

/** What live TV draws over its picture for [state]: snow, the banners, the slates and the info overlay. */
@Suppress("LongParameterList") // The state, its overlays and the viewer's choice of what a channel change shows.
@Composable
private fun LiveLayers(
    state: LiveState,
    info: LiveInfo?,
    onCommand: (LiveCommand) -> Unit,
    behind: Boolean,
    overviewScroll: ScrollState,
    changeStyle: ChannelChangeStyle,
    nowMs: () -> Long,
    chip: TitleChipPort?,
) {
    Box(Modifier.fillMaxSize()) {
        when (state) {
            is LiveState.Tuning -> {
                // A slate has no banner over it (SPEC §3.10); snow, which is no slate, keeps the one.
                StationGround(state, changeStyle, nowMs)
                val tuneOverSlate = state.banner.label == BannerLabel.TuningIn && showsSlate(state, changeStyle)
                if (!tuneOverSlate) CableBanner(state.banner)
            }

            is LiveState.Watching -> {
                state.banner?.let {
                    CableBanner(
                        it,
                        onInfo = { onCommand(LiveCommand.ShowInfo) },
                        onLast = { onCommand(LiveCommand.Previous) },
                        onStartOver = { onCommand(LiveCommand.StartOver) },
                        onLive = { onCommand(LiveCommand.GoLive) },
                        behind = behind,
                        onPicker = { kind -> onCommand(LiveCommand.OpenPicker(kind)) },
                        onChoose = { selection -> onCommand(LiveCommand.Choose(selection)) },
                    )
                }
            }

            is LiveState.Choosing -> {
                // The number moving (spec 15): the old picture shows through untouched, or snow when there is none.
                if (!state.overPicture) StationGround(state, changeStyle, nowMs)
                if (!showsSlate(state, changeStyle)) {
                    Box(Modifier.fillMaxSize().testTag(LiveTags.BANNER_CHOOSING)) { ChannelBanner(state.target) }
                }
            }

            is LiveState.TechnicalDifficulties -> {
                StationGround(state, changeStyle, nowMs)
            }

            is LiveState.Ident -> {
                IdentLayers(state, changeStyle, nowMs)
            }

            LiveState.Starting, LiveState.BuildingChannels, LiveState.NoChannels, LiveState.NoLibraries -> {
                StationGround(state, changeStyle, nowMs)
            }

            LiveState.SignedOut -> {
                // Handing over to sign-in: nothing to show but the ground.
                Box(Modifier.fillMaxSize())
            }
        }
        info?.let { InfoPanel(it, overviewScroll, chip) }
    }
}

/** [info] as the shared overlay: the banner's own words, and what the server added once it has. */
@Composable
private fun InfoPanel(
    info: LiveInfo,
    overviewScroll: ScrollState,
    chip: TitleChipPort?,
) {
    val context = LocalContext.current
    val copy = remember(context) { ProgramCopy.from(context.resources) }
    val is24h =
        remember(context) {
            android.text.format.DateFormat
                .is24HourFormat(context)
        }
    val banner = info.banner
    val slot =
        remember(banner, is24h) {
            ProgramText.slot(banner.slotStartMs, banner.slotEndMs, ZoneId.systemDefault(), is24h)
        }
    val episode = remember(banner) { BannerText.episodeLine(banner.info, copy) }
    val details = info.details
    val marks by remember(chip) { chip?.marks ?: emptyFlow() }.collectAsStateWithLifecycle(emptyMap())
    // What the household did to this title (#991): the program's own mark, else its series'.
    val mark = banner.info?.let { marks[it.id.value] ?: it.seriesId?.let { series -> marks[series.value] } }
    // Over the picture, so the guide's Dark tokens whatever the guide's own theme is: not the composition default.
    ChromeTheme {
        ProgramInfoOverlay(
            channel = channelLine(banner.number, banner.channelName),
            title = banner.title.orEmpty(),
            episodeLine = episode,
            slot = slot,
            overview = details?.overview,
            year = details?.year,
            genres = details?.genres.orEmpty(),
            runtimeMinutes = details?.runtime?.inWholeMinutes?.toInt(),
            loading = info.loading,
            modifier = Modifier.testTag(LiveTags.INFO),
            overviewScroll = overviewScroll,
            chip = banner.info?.takeIf { chip != null }?.let { { TitleChipButton(mark) } },
        )
    }
}
