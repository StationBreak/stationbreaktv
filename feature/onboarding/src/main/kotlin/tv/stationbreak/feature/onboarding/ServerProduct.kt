// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import tv.stationbreak.core.domain.ServerKindSelection
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.feature.onboarding.server.ErrorCopy
import javax.inject.Inject

/**
 * The kind of server the screens talk about (#1351). The app provides it from the server-kind selection; with nothing
 * provided it is Jellyfin, so every screen reads exactly as it did before Emby.
 */
val LocalServerKind = compositionLocalOf { ServerKind.Jellyfin }

/** The product name of each server kind, one resource each (NamingTest pins them). */
internal object ServerProduct {
    @StringRes
    fun nameRes(kind: ServerKind): Int =
        when (kind) {
            ServerKind.Emby -> R.string.server_product_name_emby

            // Plex has no adapter yet; it reads as Jellyfin until one lands with its own name.
            ServerKind.Jellyfin, ServerKind.Plex -> R.string.server_product_name
        }

    /**
     * The details line of [copy] for the server of [kind]: "Not a Jellyfin server", but "Not an Emby server" (the
     * article follows the name).
     */
    @StringRes
    fun detailsRes(
        copy: ErrorCopy,
        kind: ServerKind,
    ): Int =
        if (kind == ServerKind.Emby && copy.details == R.string.error_not_jellyfin_details) {
            R.string.error_not_emby_details
        } else {
            copy.details
        }
}

/** The product name to show now: Emby when the server is Emby, Jellyfin otherwise. */
@Composable
internal fun serverProductName(): String = stringResource(ServerProduct.nameRes(LocalServerKind.current))

/** Hands the screens the kind of server they talk about, so a screen says Emby when the server is Emby (#1351). */
@HiltViewModel
internal class ServerKindViewModel
    @Inject
    constructor(
        selection: ServerKindSelection,
    ) : ViewModel() {
        val kind: StateFlow<ServerKind> = selection.changes
    }

/** Provides [LocalServerKind] to [content], following the server-kind selection. */
@Composable
fun ProvideServerKind(content: @Composable () -> Unit) {
    val kind by hiltViewModel<ServerKindViewModel>().kind.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalServerKind provides kind, content = content)
}
