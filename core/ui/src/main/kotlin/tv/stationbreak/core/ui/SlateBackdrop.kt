// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * The picture behind a slate's tube (SPEC 3.11): the viewer's choice. Each has a night and a day image, 1x only
 * (1655 x 820, `drawable-xhdpi`), scaled to fill the slate tube's opening.
 */
enum class SlateBackdrop(
    @DrawableRes private val night: Int,
    @DrawableRes private val day: Int,
) {
    /** B1, the default. */
    JadeGlow(R.drawable.backdrop_b1_jade_glow_night, R.drawable.backdrop_b1_jade_glow_day),

    /** B2. */
    Starburst(R.drawable.backdrop_b2_starburst_night, R.drawable.backdrop_b2_starburst_day),
    ;

    @DrawableRes
    fun image(day: Boolean): Int = if (day) this.day else night

    companion object {
        /** Jade glow unless the stored value names another: a missing or unknown value is the default. */
        fun decode(stored: String?): SlateBackdrop = entries.firstOrNull { it.name == stored } ?: JadeGlow

        fun encode(backdrop: SlateBackdrop): String = backdrop.name
    }
}

/** The saved [SlateBackdrop]. */
interface SlateBackdropStore {
    val backdrop: StateFlow<SlateBackdrop>

    fun choose(backdrop: SlateBackdrop)
}

/** A preference file of its own, next to the screen fit's. */
internal class DataStoreSlateBackdropStore(
    data: DataStore<Preferences>,
    scope: CoroutineScope,
) : SlateBackdropStore {
    private val preference = ViewerPreference(data, KEY, SlateBackdrop::decode, SlateBackdrop::encode, scope)

    override val backdrop: StateFlow<SlateBackdrop> = preference.value

    override fun choose(backdrop: SlateBackdrop) = preference.choose(backdrop)

    companion object {
        val KEY = stringPreferencesKey("backdrop")
    }
}

private val Context.slateBackdropFile by viewerPreferencesFile("slate-backdrop")

/** The one store of the process, so a choice made in Settings reaches every slate at once. */
object SlateBackdrops {
    private var store: SlateBackdropStore? = null

    @Synchronized
    fun get(context: Context): SlateBackdropStore =
        store ?: DataStoreSlateBackdropStore(context.applicationContext.slateBackdropFile, PreferenceWrites)
            .also { store = it }
}

@Composable
fun rememberSlateBackdropStore(): SlateBackdropStore {
    val context = LocalContext.current
    return remember(context) { SlateBackdrops.get(context) }
}
