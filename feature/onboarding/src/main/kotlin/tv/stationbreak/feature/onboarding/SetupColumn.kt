// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import tv.stationbreak.core.ui.scrollEdgeFade
import tv.stationbreak.feature.onboarding.server.Gap

private val ContentWidth = 640.dp

/**
 * The column every setup screen puts its content in, inside a [SetupScaffold]: [contentPadding] (the scaffold's safe
 * area) with its top at [topOffset] of the screen's height, a fixed height so the headline does not move when a
 * result appears below it, and a content column at most [ContentWidth] wide, centred, with [Gap] between its children.
 * The padding is inside the scroll area, which scrolls when a large font or a long error does not fit, unless
 * [scrollable] is off. [modifier] goes on the outer box (a screen's test tag); [contentModifier] on the content column.
 *
 * With [fitTop] the offset gives way when the content would not fit below it: the top moves up, as far as the safe
 * area, so a result that appears below the headline needs the least scrolling, and the headline is not cut off at rest
 * (#1605). A screen whose content fits is laid out as before.
 *
 * With [pinned] the layout is the one the slate's short opening needs: [pinned] (the step headline) stays put at the
 * safe area's top and only [content], the controls, scrolls beneath it, faded at both ends ([scrollEdgeFade]) and
 * clear of the opening's lower lip by [LowerLip]; [topOffset], [scrollable] and [fitTop] then do not apply.
 */
@Suppress("LongParameterList") // A padding, an offset, two modifiers and two switches; all but two defaulted.
@Composable
internal fun SetupColumn(
    contentPadding: PaddingValues,
    topOffset: Float,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    scrollable: Boolean = true,
    fitTop: Boolean = false,
    pinned: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (pinned != null) {
        PinnedSetupColumn(contentPadding, modifier, contentModifier, pinned, content)
        return
    }
    val scrolling = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
    var contentHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(modifier = Modifier.fillMaxSize().then(modifier)) {
        val wanted = maxHeight * topOffset
        val used = with(LocalDensity.current) { contentHeight.toDp() }
        val room = maxHeight - used - contentPadding.calculateBottomPadding()
        val fitting = fitTop && contentHeight > 0
        val top = if (fitting) minOf(wanted, maxOf(room, contentPadding.calculateTopPadding())) else wanted
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .then(scrolling)
                    .padding(contentPadding.withTop(top)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = ContentWidth)
                        .fillMaxWidth()
                        .onSizeChanged { contentHeight = it.height }
                        .then(contentModifier),
                verticalArrangement = Arrangement.spacedBy(Gap),
                content = content,
            )
        }
    }
}

/** The least gap between the scrolling controls and the opening's lower lip (the tube's bottom edge). */
private val LowerLip = 24.dp
private val EdgeFade = 24.dp

/** [SetupColumn] with [pinned] held above a scroll region for [content], clipped to the opening. */
@Composable
private fun PinnedSetupColumn(
    contentPadding: PaddingValues,
    modifier: Modifier,
    contentModifier: Modifier,
    pinned: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val padding = contentPadding.withBottom(maxOf(contentPadding.calculateBottomPadding(), LowerLip))
    Column(
        modifier = Modifier.fillMaxSize().then(modifier).padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = ContentWidth)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .then(contentModifier),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            pinned()
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .scrollEdgeFade(scroll, EdgeFade)
                        .verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(Gap),
                content = content,
            )
        }
    }
}
