// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.keepVisible
import tv.stationbreak.feature.channels.R
import tv.stationbreak.feature.channels.ui.ChannelsPalette
import tv.stationbreak.feature.channels.ui.channelsFocus

private val LineGap = 2.dp

/** What a screen reader says for the focused line: its words, and its state when the words do not carry it. */
internal data class Spoken(
    val text: String,
    val state: String? = null,
)

/**
 * The focused line's [Spoken], for the screen's root. The builder keeps one Compose focus stop and moves its own focus
 * (model-driven), so the root says what is focused as a polite live region; each focused line hands its words here.
 */
internal class Announcer {
    var spoken by mutableStateOf<Spoken?>(null)
}

internal val LocalAnnouncer = staticCompositionLocalOf<Announcer?> { null }

/** While [focused], this line's [spoken] is what the root says; it takes it back when the focus or the words move. */
@Composable
internal fun AnnounceWhenFocused(
    focused: Boolean,
    spoken: Spoken?,
) {
    val announcer = LocalAnnouncer.current
    if (announcer == null || spoken == null || !focused) return
    DisposableEffect(announcer, spoken) {
        announcer.spoken = spoken
        onDispose { if (announcer.spoken == spoken) announcer.spoken = null }
    }
}

/** Says [announcer]'s focused line, as a polite live region. No look or layout changes. */
internal fun Modifier.announcing(announcer: Announcer): Modifier =
    semantics {
        announcer.spoken?.let {
            contentDescription = it.text
            it.state?.let { state -> stateDescription = state }
            liveRegion = LiveRegionMode.Polite
        }
    }

/**
 * A list that draws only what is on screen and keeps line [focused] in view. [lines] are drawn by [content], which is
 * told whether its line has the focus; the focus is a value from the ViewModel, not Compose's.
 */
@Composable
internal fun <T> FocusedLines(
    lines: List<T>,
    focused: Int,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    content: @Composable (T, Boolean) -> Unit,
) {
    val state = rememberLazyListState()
    LaunchedEffect(focused, lines) { if (focused >= 0) state.keepVisible(focused, linesAbove = 1) }
    LazyColumn(modifier, state = state, verticalArrangement = Arrangement.spacedBy(LineGap)) {
        // A line's type is its content type, so the list reuses a composed line only for the same kind of line.
        items(lines.size, key = { key(lines[it]) }, contentType = { lines[it]?.let { line -> line::class } }) { i ->
            content(lines[i], i == focused)
        }
    }
}

/** One focusable line: the shared focus treatment, a tag, and the focus as its selection. */
@Composable
@Suppress("LongParameterList") // The line's modifier, state and role, with its content last.
internal fun FocusLine(
    focused: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    ticked: Boolean? = null,
    role: Role? = null,
    spoken: Spoken? = null,
    content: @Composable () -> Unit,
) {
    // A switch's words carry its state; a tick box says it beside them.
    val state =
        if (ticked != null && role != Role.Switch) {
            stringResource(if (ticked) R.string.builder_ticked else R.string.builder_unticked)
        } else {
            null
        }
    AnnounceWhenFocused(focused, spoken?.copy(state = state))
    Box(
        modifier
            .fillMaxWidth()
            .channelsFocus(focused)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag(tag)
            .semantics(mergeDescendants = true) {
                selected = focused
                if (ticked != null) toggleableState = ToggleableState(ticked)
                val announced = role ?: Role.Checkbox.takeIf { ticked != null }
                if (announced != null) this.role = announced
            },
    ) {
        content()
    }
}

@Composable
internal fun TextLine(
    text: String,
    focused: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    role: Role? = null,
) {
    FocusLine(focused, tag, modifier, role = role, spoken = Spoken(text)) {
        Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** The editable text, shown only while the viewer types; Done on the keyboard ends it ([onDone]). */
@Composable
internal fun TypedField(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    inputTag: String,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // The cursor goes to the end only when the ViewModel's value changed (not on every recomposition), so a
    // ViewModel that later normalises the text does not drop the keyboard's composition while the viewer types.
    LaunchedEffect(value) { if (value != text.text) text = TextFieldValue(value, TextRange(value.length)) }
    val inner = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var focusedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        inner.requestFocus()
        keyboard?.show()
    }
    BasicTextField(
        value = text,
        onValueChange = {
            text = it
            onValueChange(it.text)
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = ChannelsPalette.text),
        cursorBrush = SolidColor(ChannelsPalette.text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier =
            modifier
                .fillMaxWidth()
                .focusRequester(inner)
                .onFocusChanged {
                    if (it.isFocused) {
                        focusedOnce = true
                    } else if (focusedOnce) {
                        onDone()
                    }
                }.testTag(inputTag),
    )
}
