// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text

// The PIN pad's keys, their D-pad moves and their drawing (#789, #991): one pad for the Family Mode PIN in Settings and
// for the household title chip. The state of a pad is its screen's: the focus is a value, not a Compose focus.

/** How many digits a PIN has. */
const val PIN_LENGTH = 4

/** A key of the pad: a digit, Delete, or Forgot PIN? (only while the pad asks for the PIN as it is). */
enum class PadKey {
    D1,
    D2,
    D3,
    D4,
    D5,
    D6,
    D7,
    D8,
    D9,
    D0,
    Delete,
    Forgot,
    ;

    /** The digit this key types, or null for Delete and Forgot. */
    val digit: Int? get() = if (this == Delete || this == Forgot) null else (ordinal + 1) % DIGITS
}

// Ten digits, 1 to 9 then 0.
private const val DIGITS = 10

// The pad's rows: two of five digits, then Delete across the foot, then Forgot PIN? where the pad has it.
private val PAD_ROWS =
    listOf(
        listOf(PadKey.D1, PadKey.D2, PadKey.D3, PadKey.D4, PadKey.D5),
        listOf(PadKey.D6, PadKey.D7, PadKey.D8, PadKey.D9, PadKey.D0),
        listOf(PadKey.Delete),
        listOf(PadKey.Forgot),
    )

/** The pad's rows, top to bottom, for drawing: with the Forgot PIN? row when [withForgot]. */
fun padRows(withForgot: Boolean): List<List<PadKey>> = if (withForgot) PAD_ROWS else PAD_ROWS.dropLast(1)

// The column Up from a one-key row goes to: the middle of the row above.
private const val FROM_FOOT_COLUMN = 2

/**
 * Where the D-pad's [direction] takes the focus from this key: the neighbour, or this key at an edge. The pad has the
 * Forgot PIN? row below Delete only when [withForgot].
 */
fun PadKey.moved(
    direction: RemoteKey,
    withForgot: Boolean = true,
): PadKey {
    val rows = padRows(withForgot)
    val row = rows.indexOfFirst { this in it }
    val column = rows[row].indexOf(this)
    return when (direction) {
        RemoteKey.Left -> {
            rows[row].getOrElse(column - 1) { this }
        }

        RemoteKey.Right -> {
            rows[row].getOrElse(column + 1) { this }
        }

        RemoteKey.Up -> {
            val above = if (rows[row].size == 1) FROM_FOOT_COLUMN else column
            rows.getOrNull(row - 1)?.get(above.coerceAtMost(rows[row - 1].lastIndex)) ?: this
        }

        RemoteKey.Down -> {
            rows.getOrNull(row + 1)?.let { it[column.coerceAtMost(it.lastIndex)] } ?: this
        }

        else -> {
            this
        }
    }
}

// The hardware number keys, in digit order: the digit a key types is its place here.
private val NUMBER_KEYS =
    listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
private val PAD_NUMBER_KEYS =
    listOf(
        Key.NumPad0,
        Key.NumPad1,
        Key.NumPad2,
        Key.NumPad3,
        Key.NumPad4,
        Key.NumPad5,
        Key.NumPad6,
        Key.NumPad7,
        Key.NumPad8,
        Key.NumPad9,
    )

/** The digit a hardware number key types, or null for any other key. */
fun digitOf(key: Key): Int? {
    val top = NUMBER_KEYS.indexOf(key)
    val pad = PAD_NUMBER_KEYS.indexOf(key)
    return maxOf(top, pad).takeIf { it >= 0 }
}

private val DotSize = 12.dp
private val DotGap = 12.dp
private val DotStroke = 1.5.dp
private val KeyWidth = 56.dp
private val KeyGap = 4.dp

// Delete and Forgot PIN? span the pad's five columns.
private const val PAD_DELETE_SPAN = 5

/**
 * One dot for each digit of the PIN, filled once typed: the digits themselves are never drawn. [modifier] carries the
 * caller's test tag. Silent to a screen reader, which hears how many digits are typed from the caller.
 */
@Composable
fun PinDots(
    typed: Int,
    modifier: Modifier = Modifier,
    look: SheetLook = SheetLook.Legacy,
) {
    val legacy = LocalPanelColors.current
    val set = LocalSetColors.current
    val colors =
        if (look == SheetLook.Set) {
            PinColors(set.textPrimary, set.textSecondary)
        } else {
            PinColors(legacy.text, legacy.secondary)
        }
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(DotGap, Alignment.CenterHorizontally),
    ) {
        repeat(PIN_LENGTH) { i ->
            val dot = Modifier.size(DotSize)
            Box(
                if (i < typed) {
                    dot.background(colors.text, CircleShape)
                } else {
                    dot.border(DotStroke, colors.secondary, CircleShape)
                },
            )
        }
    }
}

/**
 * The pad: two rows of five digits, then Delete, and Forgot PIN? across the foot when [withForgot]. The key under the
 * D-pad ([focus]) has the panel's drawn ring. [label] names a key (the digit, or Delete, or Forgot PIN? in the
 * caller's words), which is also what a screen reader says; [tagOf] is the key's test tag.
 */
@Suppress("LongParameterList") // The pad's focus, its words and tags, its modifier and its look.
@Composable
fun PinPad(
    focus: PadKey,
    withForgot: Boolean,
    label: @Composable (PadKey) -> String,
    tagOf: (PadKey) -> String,
    modifier: Modifier = Modifier,
    look: SheetLook = SheetLook.Legacy,
) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KeyGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (row in padRows(withForgot)) {
            Row(horizontalArrangement = Arrangement.spacedBy(KeyGap)) {
                for (key in row) PadKeyCell(key, label(key), focus == key, tagOf(key), look)
            }
        }
    }
}

// One key: a digit or Delete, with the drawn ring while it is under the D-pad, spoken as a button.
@Composable
private fun PadKeyCell(
    key: PadKey,
    label: String,
    focused: Boolean,
    tag: String,
    look: SheetLook,
) {
    val set = look == SheetLook.Set
    val width = if (key.digit == null) KeyWidth * PAD_DELETE_SPAN + KeyGap * (PAD_DELETE_SPAN - 1) else KeyWidth
    Box(
        Modifier
            .width(width)
            .heightIn(min = SheetMeasures.RowMinHeight)
            .then(if (set) Modifier.setRowFocus(focused) else Modifier.panelFocus(focused))
            .testTag(tag)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                selected = focused
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style =
                if (set) {
                    setUi(SheetMeasures.BodySize, FontWeight.Medium)
                } else {
                    guideText(SheetMeasures.BodySize, FontWeight.Medium)
                },
            color = if (set) LocalSetColors.current.textPrimary else LocalPanelColors.current.text,
            maxLines = 1,
        )
    }
}

// The ink of the dots: filled and outlined.
private class PinColors(
    val text: Color,
    val secondary: Color,
)
