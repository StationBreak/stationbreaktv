// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import tv.stationbreak.feature.live.R
import java.util.Date

@Composable
internal fun clock(ms: Long): String {
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    return format.format(Date(ms))
}

internal fun line(
    family: FontFamily,
    sp: Int,
    weight: FontWeight,
) = TextStyle(fontFamily = family, fontWeight = weight, fontSize = sp.sp, lineHeight = (sp + 2).sp)

@Composable
internal fun endCardSpoken(model: EndCardModel): String {
    val number = model.number
    val onNow = model.onNow
    val next = model.upNext
    return when {
        number == null || onNow == null -> stringResource(R.string.live_end_spoken_plain)
        next == null -> stringResource(R.string.live_end_spoken_now, number, onNow)
        else -> stringResource(R.string.live_end_spoken_next, number, onNow, next.title, clock(next.startMs))
    }
}
