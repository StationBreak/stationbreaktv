// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.details.LogoCache
import tv.stationbreak.core.model.ItemId

/**
 * Where a browse card gets its poster: the picture, or null when the server has none, would not say, or sent bytes
 * that are not a usable image (the card then shows its placeholder). It never throws, apart from the cancellation of
 * the caller.
 */
internal fun interface OnDemandPosters {
    suspend fun load(card: OnDemandCard): ImageBitmap?

    companion object {
        /** No posters: every card shows its placeholder. */
        val None = OnDemandPosters { null }
    }
}

/** The card's id as the item the server knows it by: what [OnDemandViewModel.play] hands live TV, too. */
internal fun OnDemandCard.itemId() = ItemId(id.value)

/**
 * The posters of the app: the guide's [LogoCache] for the bytes (disk, then the server, Jellyfin, Emby or Plex alike),
 * opened by [decoder] off the main thread.
 */
internal class CachedPosters(
    private val cache: LogoCache,
    private val decoder: (ByteArray) -> ImageBitmap? = ::decodePoster,
    private val cpu: CoroutineDispatcher = Dispatchers.Default,
) : OnDemandPosters {
    override suspend fun load(card: OnDemandCard): ImageBitmap? {
        val bytes = cache.poster(card.itemId()) ?: return null
        return withContext(cpu) { decoder(bytes) }
    }
}

private const val MAX_SIDE = 2_048
private const val MAX_PIXELS = 2_000_000L

/**
 * Opens the bytes of a poster, after reading the size alone: the bytes are the server's, so an image that claims more
 * than a poster ever is (it asked for 270 pixels tall) is refused before any pixel is made.
 */
internal fun decodePoster(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val usable =
        bounds.outWidth in 1..MAX_SIDE && bounds.outHeight in 1..MAX_SIDE &&
            bounds.outWidth.toLong() * bounds.outHeight <= MAX_PIXELS
    return if (usable) BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() else null
}
