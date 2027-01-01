// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.lineup.BandNeeded
import tv.stationbreak.core.domain.lineup.ChannelNumbers
import tv.stationbreak.core.domain.lineup.LineupAccess
import tv.stationbreak.core.ui.LocalScreenFit
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.ProvideSetTypography
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.TubeKind
import tv.stationbreak.core.ui.TubeVideoFrame
import tv.stationbreak.feature.channels.ChannelsMessage
import tv.stationbreak.feature.channels.ChannelsUi
import tv.stationbreak.feature.channels.R

private val PanelGap = 16.dp

/**
 * The channel screen: the title and the list in the band left of [pictureHole], and the open panel below the hole, all
 * inside the safe area. The focus is drawn from [ChannelsUi.focus] (ADR-0008 addendum), not Compose's focus search.
 * The host (the guide) provides `LocalMarkCache`, `LocalGuideColors` and `LocalPanelColors`; with no mark cache a
 * channel's mark draws its initials.
 */
@Composable
internal fun ChannelsScreen(
    ui: ChannelsUi,
    pictureHole: DpRect,
    modifier: Modifier = Modifier,
    sheetOnly: Boolean = false,
    sheetScroll: ScrollState = rememberScrollState(),
) {
    // Positioned left to right whatever the device's language, as the picture's hole is top-right in screen
    // coordinates; the text inside gets the device's own direction back.
    val textDirection = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        ProvideSetTypography {
            ChannelsLayer(ui, pictureHole, modifier, textDirection, sheetOnly, sheetScroll)
        }
    }
}

// The screen's layers: the chassis with the picture's hole cleared, the tube over it, and the list, sheet and panel.
@Suppress("LongParameterList") // What the screen was given, and the text direction it took from its host.
@Composable
private fun ChannelsLayer(
    ui: ChannelsUi,
    pictureHole: DpRect,
    modifier: Modifier,
    textDirection: LayoutDirection,
    sheetOnly: Boolean,
    sheetScroll: ScrollState,
) {
    BoxWithConstraints(modifier.fillMaxSize().testTag(ChannelsTags.SCREEN).announcingFocus(ui)) {
        val screen = DpSize(maxWidth, maxHeight)
        val safe = ScreenLayout.safeArea(screen, LocalScreenFit.current)
        val listWidth = (pictureHole.left - safe.left - PanelGap).coerceAtLeast(0.dp)
        // Over the guide, a channel's properties sheet shows alone: the guide is the list behind it (#631).
        if (!sheetOnly) {
            val chassis = ChannelsPalette.ground
            Box(Modifier.fillMaxSize().drawBehind { ground(pictureHole, chassis) })
            // The live preview: the guide's own tube, its moulding over the picture that shows through.
            val tube = ScreenLayout.tubeOf(pictureHole)
            TubeVideoFrame(
                TubeKind.Guide,
                day = LocalSetColors.current === SetColors.Day,
                modifier = Modifier.offset(tube.left, tube.top).testTag(ChannelsTags.TUBE),
            ) {}
            Column(
                Modifier
                    .offset(safe.left, safe.top)
                    .width(listWidth)
                    .height(safe.bottom - safe.top),
            ) {
                // Not inside a Surface, so the content colour would be tv-material's black default.
                CompositionLocalProvider(
                    LocalContentColor provides ChannelsPalette.text,
                    LocalLayoutDirection provides textDirection,
                ) {
                    Header(ui)
                    ChannelList(ui, Modifier.weight(1f))
                    if (ui.isPro) HeadsUp()
                }
            }
        }
        if (ui.about != null) {
            CompositionLocalProvider(
                LocalContentColor provides ChannelsPalette.text,
            ) { ChannelPropertiesSheet(ui, textDirection, sheetScroll, toGuide = sheetOnly) }
        }
        val open = ui.panel != null || ui.confirmingReset
        if (open) {
            CompositionLocalProvider(
                LocalContentColor provides ChannelsPalette.text,
                LocalLayoutDirection provides textDirection,
            ) {
                val top = pictureHole.bottom + PanelGap
                ChannelsPanelView(
                    ui,
                    Modifier
                        .absoluteOffset(pictureHole.left, top)
                        .width(safe.right - pictureHole.left)
                        .heightIn(max = panelMaxHeight(top, safe.bottom))
                        .background(ChannelsPalette.ground),
                )
            }
        }
    }
}

@Composable
private fun Header(ui: ChannelsUi) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        Text(
            stringResource(R.string.channels_title),
            Modifier.testTag(ChannelsTags.TITLE),
            style = MaterialTheme.typography.titleLarge,
        )
        val readOnly = ui.access == LineupAccess.ReadOnly
        if (readOnly) NoteLine(stringResource(R.string.channels_not_editable), ChannelsTags.NOT_EDITABLE)
        val message = ui.message
        // Said once: a read-only lineup already says it under the title.
        if (message != null && !(readOnly && message == ChannelsMessage.NotEditable)) {
            NoteLine(messageText(message), ChannelsTags.MESSAGE)
        }
        if (ui.choosing) NoteLine(stringResource(R.string.channels_choosing), ChannelsTags.CHOOSING)
        if (ui.gettingReady) NoteLine(stringResource(R.string.channels_getting_ready), ChannelsTags.GETTING_READY)
    }
}

/**
 * The heads-up under the list, for a viewer who can switch channels on (#799: `ui.isPro`, so it follows the entitlement
 * live): plain text, no focus stop and no live region (it is not announced). Outside the list, so it is neither on
 * every row nor scrolled away; the list, which has the weight, gives it its line.
 */
@Composable
private fun HeadsUp() {
    Text(
        stringResource(R.string.channels_heads_up),
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag(ChannelsTags.HEADS_UP),
        style = channelsSecondaryLine(),
        color = ChannelsPalette.secondary,
    )
}

@Composable
private fun NoteLine(
    text: String,
    tag: String,
) {
    Text(
        text,
        Modifier.testTag(tag).semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = ChannelsPalette.secondary,
    )
}

@Composable
private fun messageText(message: ChannelsMessage): String =
    when (message) {
        ChannelsMessage.KidsBand -> {
            stringResource(R.string.channels_refused_kids_band, ChannelNumbers.kids.first, ChannelNumbers.kids.last)
        }

        ChannelsMessage.NeedsFamily -> {
            needsText(BandNeeded.Family)
        }

        ChannelsMessage.NeedsTeen -> {
            needsText(BandNeeded.Teen)
        }

        ChannelsMessage.NeedsGeneral -> {
            needsText(BandNeeded.General)
        }

        else -> {
            stringResource(messageRes(message))
        }
    }

private const val NEEDS_BAND = "The needs-a-band lines are worded by needsText, which takes the band"

@Suppress("CyclomaticComplexMethod") // One line per message, exhaustive so a new one cannot go unworded.
private fun messageRes(message: ChannelsMessage): Int =
    when (message) {
        ChannelsMessage.KidsBand -> R.string.channels_refused_kids_band
        ChannelsMessage.NeedsFamily -> error(NEEDS_BAND)
        ChannelsMessage.NeedsTeen -> error(NEEDS_BAND)
        ChannelsMessage.NeedsGeneral -> error(NEEDS_BAND)
        ChannelsMessage.LastOn -> R.string.channels_refused_last_on
        ChannelsMessage.NoNumber -> R.string.channels_refused_no_number
        ChannelsMessage.NotEditable -> R.string.channels_not_editable
        ChannelsMessage.NotReady -> R.string.channels_not_ready
        ChannelsMessage.NotChosenYet -> R.string.channels_reset_not_chosen
        ChannelsMessage.SaveFailed -> R.string.channels_save_failed
        ChannelsMessage.Failed -> R.string.channels_failed
        ChannelsMessage.LibrariesUnavailable -> R.string.channels_libraries_unavailable
        ChannelsMessage.Forgotten -> R.string.channels_forgotten
        ChannelsMessage.ForgetFailed -> R.string.channels_forget_failed
        ChannelsMessage.NumberTaken -> R.string.builder_number_taken_pick
        ChannelsMessage.DefaultNumberTaken -> R.string.channels_refused_number_taken
    }
