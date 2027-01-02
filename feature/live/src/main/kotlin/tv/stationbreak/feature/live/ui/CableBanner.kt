// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.LocalScreenFit
import tv.stationbreak.core.ui.ProgramCopy
import tv.stationbreak.core.ui.ProgramText
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.setFigures
import tv.stationbreak.core.ui.setTitle
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.core.ui.teletype
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.PickerKind
import tv.stationbreak.feature.live.R
import tv.stationbreak.feature.live.TrackSelection
import java.time.ZoneId
import java.util.Locale

/** The tune banner (SPEC §4.5): a 3 dp progress line and a 62 dp row inside a 1 dp border, 68 dp in all. */
private val TuneHeight = 68.dp

/** The Select banner: the tune banner, a 1 dp rule and a 49 dp row of buttons, 118 dp in all. */
private val SelectHeight = 118.dp
private val ProgressHeight = 3.dp
private val RowHeight = 62.dp
private val SidePadding = 16.dp

/** The channel flip bar (SPEC §4.5): bottom-left inside the safe area, 380 x 52 dp. */
private val FlipWidth = 380.dp
private val FlipHeight = 52.dp
private val LabelSize = TypeScale.LegacyMin

// SPEC §4.5: primary text 16 sp, the title Jost 44 px (22 sp), the meta line 14 sp.
private val NumberSize = TypeScale.LegacyMin
private val TitleSize = 22.sp
private val MetaSize = TypeScale.Min
private val FlipNumberSize = TypeScale.Title
private val FlipNameSize = TypeScale.Large
private val NextMaxWidth = 280.dp
private val NameMaxWidth = 140.dp

/**
 * The tune banner, in the guide's design (Dark tokens): a 2 dp progress line along the top, then one row with
 * the channel's mark and number, the title and one line (the label, the episode line, the slot, the minutes left), and
 * on the right the "Next" line. The banner the viewer asked for ([Banner.actions]) adds a rule and a row with an Info
 * and a Last button, which call [onInfo] and [onLast], and a Live button (while [behind]: the viewer is paused or
 * behind
 * live) that calls [onLive]. The progress line and the minutes left are redrawn once a minute from [clock]. Inside the
 * 5% safe area.
 */
@Suppress("LongParameterList") // The banner, its three actions and a clock a test can set.
@Composable
internal fun CableBanner(
    banner: Banner,
    modifier: Modifier = Modifier,
    onInfo: () -> Unit = {},
    onLast: () -> Unit = {},
    onStartOver: () -> Unit = {},
    onLive: () -> Unit = {},
    behind: Boolean = false,
    clock: () -> Long = System::currentTimeMillis,
    onPicker: (PickerKind) -> Unit = {},
    onChoose: (TrackSelection) -> Unit = {},
    buttons: Boolean = true,
) {
    ChromeTheme {
        var origin by remember { mutableStateOf(0f) }
        var chips by remember { mutableStateOf(mapOf<PickerKind, Float>()) }
        // The banner's real height (it grows with a larger font), so the picker clears it; 0 until it is measured.
        var bannerPx by remember { mutableIntStateOf(0) }
        BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot().x }) {
            val safe = ScreenLayout.safeArea(DpSize(maxWidth, maxHeight), LocalScreenFit.current)
            BannerStrip(
                banner,
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = safe.left, end = safe.left, bottom = safe.top)
                    .onSizeChanged { bannerPx = it.height },
                Actions(
                    onInfo,
                    onLast,
                    onStartOver,
                    onLive,
                    { onPicker(PickerKind.Audio) },
                    { onPicker(PickerKind.Subtitles) },
                    { onPicker(PickerKind.Version) },
                ),
                behind,
                clock,
                chipPlaced = { kind, x -> chips = chips + (kind to x) },
                buttons = buttons,
            )
            val open = banner.picker
            val facts = banner.stream
            if (open != null && facts != null) {
                // Above its chip, left edges together, clear of the 5% safe area and the banner under it.
                val density = LocalDensity.current
                val chipLeft = with(density) { ((chips[open] ?: origin) - origin).toDp() }
                val left = with(density) { pickerLeft(chipLeft, safe.left, safe.right).roundToPx() }
                val bannerHeight = if (bannerPx > 0) with(density) { bannerPx.toDp() } else SelectHeight
                TrackPicker(
                    open,
                    facts,
                    onChoose,
                    banner.programNames,
                    Modifier
                        // Absolute, not start-relative: the x is a measured screen position, which RTL must not mirror.
                        .align(AbsoluteAlignment.BottomLeft)
                        .padding(bottom = safe.top + bannerHeight + 4.dp)
                        .absoluteOffset { IntOffset(left, 0) },
                )
            }
        }
    }
}

/**
 * The bar of a channel flip, and of a card with no show to name (an ident or slate with nothing coming up): the
 * channel's mark, number and name in the banner's own chrome, and no program lines.
 */
@Composable
internal fun ChannelBanner(
    channel: ChannelTag,
    modifier: Modifier = Modifier,
) {
    ChromeTheme {
        val colors = LocalGuideColors.current
        val context = LocalContext.current
        val spoken =
            remember(context, channel) {
                val copy = SpokenCopy.from(context.resources)
                BannerText.spoken(channelNumber(channel.number), channel.name, null, null, copy)
            }
        BoxWithConstraints(modifier.fillMaxSize()) {
            val safe = ScreenLayout.safeArea(DpSize(maxWidth, maxHeight), LocalScreenFit.current)
            Row(
                Modifier
                    .align(AbsoluteAlignment.BottomLeft)
                    .padding(start = safe.left, bottom = safe.top)
                    .width(FlipWidth)
                    .heightIn(min = FlipHeight)
                    .chromeSurface(colors)
                    .padding(horizontal = SidePadding)
                    .spokenLiveRegion(spoken)
                    .testTag(LiveTags.BANNER),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChannelMarkBox(channel.recipeKey, channel.name)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = channelNumber(channel.number),
                    style = setFigures(FlipNumberSize, FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = channel.name,
                    modifier = Modifier.weight(1f).testTag(LiveTags.BANNER_CHANNEL),
                    style = setTitle(FlipNameSize, FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** [spoken] as a polite live region, so a tune is announced; the visible texts keep their own semantics. */
private fun Modifier.spokenLiveRegion(spoken: String) =
    semantics {
        contentDescription = spoken
        liveRegion = LiveRegionMode.Polite
    }

/**
 * What TalkBack says for [banner]. Keyed on what is on air (channel, program title, slot, and whether minutes are
 * said) and read with the clock once then: a tick, a label change (Tuning in to Now), the actions opening or a joined
 * time never recompute it, so a tune is announced once.
 */
@Composable
private fun rememberSpoken(
    banner: Banner,
    clock: () -> Long,
): String {
    val context = LocalContext.current
    val upNext = banner.label == BannerLabel.UpNext
    val (start, end) = banner.slotStartMs to banner.slotEndMs
    return remember(banner.number, banner.channelName, banner.title, start, end, upNext, context) {
        val left =
            BannerText
                .minutesLeft(start, end, clock())
                .takeIf { !upNext }
        val digits = channelNumber(banner.number)
        if (banner.hasChannel) {
            BannerText.spoken(digits, banner.channelName, banner.title, left, SpokenCopy.from(context.resources))
        } else {
            banner.title.orEmpty()
        }
    }
}

/** False for an On Demand item that came from no channel: the mark and number are left out and the title leads. */
private val Banner.hasChannel: Boolean get() = demand == null || channelName.isNotEmpty()

private fun channelNumber(number: Int) = String.format(Locale.ROOT, "%02d", number)

/** The overlay's channel line: the number as the banner writes it, a dot, then the name. */
internal fun channelLine(
    number: Int,
    name: String,
) = channelNumber(number) + " · " + name

@Suppress("LongParameterList") // The banner, its place, its actions, and the three things the row reads.
@Composable
private fun BannerStrip(
    banner: Banner,
    modifier: Modifier,
    actions: Actions,
    behind: Boolean,
    clock: () -> Long,
    chipPlaced: (PickerKind, Float) -> Unit,
    buttons: Boolean,
) {
    val colors = LocalGuideColors.current
    val context = LocalContext.current
    val programCopy = remember(context) { ProgramCopy.from(context.resources) }
    val is24h = remember(context) { DateFormat.is24HourFormat(context) }
    val slot =
        remember(banner, is24h) {
            banner.demand?.let { demandSlot(it, context) }
                ?: ProgramText.slot(banner.slotStartMs, banner.slotEndMs, ZoneId.systemDefault(), is24h)
        }
    val bannerCopy = remember(context) { BannerCopy.from(context.resources) }
    // A film has no episode line: its production year takes the place.
    val episode =
        remember(banner) { BannerText.episodeLine(banner.info, programCopy) ?: BannerText.yearLine(banner.info) }
    // How far in the viewer joined: on the tune banner only, not the Select banner (its row of buttons is the line).
    val joined = remember(banner) { if (banner.actions) null else BannerText.joined(banner.joinedMs, bannerCopy) }
    val now = rememberMinuteClock(clock)
    val spoken = rememberSpoken(banner, clock)
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (banner.actions) SelectHeight else TuneHeight)
            .chromeSurface(colors)
            .padding(1.dp)
            .testTag(LiveTags.BANNER),
    ) {
        if (banner.label == BannerLabel.UpNext) {
            Spacer(Modifier.height(ProgressHeight))
        } else {
            val fill = banner.demand?.let { OnDemandProgress }
            ProgressLine(banner.slotStartMs, banner.slotEndMs, programCopy, now, fill)
        }
        BannerRow(banner, BannerLines(episode, slot, joined, is24h), programCopy, now, spoken)
        if (banner.actions) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            ActionsRow(
                banner.hasLast,
                actions,
                behind,
                banner.stream,
                chipPlaced,
                banner.picker,
                banner.chip,
                banner.switchFailed,
                banner.programNames,
                buttons,
            )
        }
    }
}

/**
 * What the banner's row writes besides the title: the episode line (a film's year), the slot and "N min in" (the tune
 * banner only), and the clock format the "Up next" line ([NextLine]) words its time in.
 */
private class BannerLines(
    val episode: String?,
    val slot: String,
    val joined: String?,
    val is24h: Boolean,
)

/** The 54 dp row: the mark and number, the title and meta line, and the "Next" line on the right. */
@Composable
private fun BannerRow(
    banner: Banner,
    lines: BannerLines,
    programCopy: ProgramCopy,
    now: LongState,
    spoken: String,
) {
    val colors = LocalGuideColors.current
    // One node for TalkBack, a polite live region, so the tune is announced; the buttons below stay their own nodes.
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .padding(horizontal = SidePadding)
            .spokenLiveRegion(spoken),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (banner.hasChannel) {
            ChannelMarkBox(banner.recipeKey, banner.channelName)
            Spacer(Modifier.width(10.dp))
            Text(
                text = channelNumber(banner.number),
                style = setFigures(NumberSize, FontWeight.Medium),
                color = colors.textSecondary,
                maxLines = 1,
            )
            // No mark to say which channel this is: the name follows the number, so it is not initials alone.
            if (banner.recipeKey == null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = banner.channelName,
                    modifier = Modifier.widthIn(max = NameMaxWidth).testTag(LiveTags.BANNER_CHANNEL),
                    style = setUi(NumberSize, FontWeight.Medium),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            banner.title?.let {
                Text(
                    text = it,
                    modifier = Modifier.fillMaxWidth().testTag(LiveTags.BANNER_TITLE),
                    style = setTitle(TitleSize, FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MetaLine(banner, lines, programCopy, now)
        }
        // An On Demand item points back to its channel in the place of "Up next" (#1920).
        banner.demand?.from?.let { DemandFrom(it, Modifier.padding(start = SidePadding).widthIn(max = NextMaxWidth)) }
        // The right column is the "Next" line alone; what plays is on the Select banner's chips.
        banner.next?.let {
            NextLine(
                it,
                NextLineLook(programCopy, lines.is24h, setUi(MetaSize, FontWeight.Normal)),
                Modifier.padding(start = SidePadding).widthIn(max = NextMaxWidth),
            )
        }
    }
}

/**
 * The one line under the title: the label (NOW, TUNING IN, UP NEXT or PROGRAMME CHANGE), the episode line when
 * there is one (a film's production year stands in), the slot, how far in the viewer joined (the tune banner only) and
 * the minutes left (not on a card for what comes next, which has not begun). The episode line gives way first when the
 * line is long.
 */
@Composable
private fun MetaLine(
    banner: Banner,
    lines: BannerLines,
    copy: ProgramCopy,
    now: LongState,
) {
    val colors = LocalGuideColors.current
    val style = setUi(MetaSize, FontWeight.Normal)
    Row(verticalAlignment = Alignment.CenterVertically) {
        val onDemand = banner.label == BannerLabel.OnDemand
        Text(
            text = stringResource(labelText(banner.label)).uppercase(LocalConfiguration.current.locales[0]),
            modifier = if (onDemand) Modifier.onDemandChip() else Modifier,
            style = if (onDemand) setUi(LabelSize, FontWeight.ExtraBold) else teletype(LabelSize),
            color = if (onDemand) OnDemandJade else colors.accent,
            maxLines = 1,
        )
        lines.episode?.let {
            Separator()
            Text(
                text = it,
                modifier = Modifier.weight(1f, fill = false).testTag(LiveTags.BANNER_SUBTITLE),
                style = style,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Separator()
        Text(
            text = lines.slot,
            modifier = Modifier.testTag(LiveTags.BANNER_SLOT),
            style = setFigures(MetaSize, FontWeight.Normal),
            color = colors.textSecondary,
            maxLines = 1,
        )
        lines.joined?.let {
            Separator()
            Text(
                text = it,
                modifier = Modifier.testTag(LiveTags.BANNER_JOINED),
                style = style,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        if (banner.label != BannerLabel.UpNext) {
            Separator()
            Text(
                text = copy.minutesLeft(BannerText.minutesLeft(banner.slotStartMs, banner.slotEndMs, now.longValue)),
                style = style,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Separator() {
    Text(
        text = SEPARATOR,
        style = setUi(MetaSize, FontWeight.Normal),
        color = LocalGuideColors.current.textSecondary,
        maxLines = 1,
    )
}

private const val SEPARATOR = " · "

private fun labelText(label: BannerLabel) =
    when (label) {
        BannerLabel.TuningIn -> R.string.live_label_tuning_in
        BannerLabel.Now -> R.string.live_label_now
        BannerLabel.UpNext -> R.string.live_label_up_next
        BannerLabel.FillingIn -> R.string.live_label_filling_in
        BannerLabel.SwitchingAudio -> R.string.live_label_switching_audio
        BannerLabel.SwitchingSubtitles -> R.string.live_label_switching_subtitles
        BannerLabel.SwitchingVersion -> R.string.live_label_switching_version
        BannerLabel.OnDemand -> R.string.live_label_on_demand
    }
