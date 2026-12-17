// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion

/**
 * What `GET /emby/System/Info/Public` must say for the server to be a usable Emby.
 *
 * Verified against a real Emby 4.11.0.24 (embydemo, 2026-12-14; record in #1347): the public info is `LocalAddresses`
 * and `RemoteAddresses` (arrays), `ServerName`, `Version` (four parts) and `Id`, with no `ProductName`, no
 * `OperatingSystem` and no `StartupWizardCompleted`. So Emby is told from Jellyfin by the version: Emby is 4.x and
 * Jellyfin 10.x or 12.x (a real Jellyfin 12.4.0 answers `ProductName` "Jellyfin Server" and answers 404 under `/emby`).
 * A `ProductName` is used only if present: one that does not say "Emby" is not Emby. A major of [FIRST_JELLYFIN_MAJOR]
 * or more is read as Jellyfin. Still UNVERIFIED: the shape on Emby versions other than 4.11, and whether a Jellyfin
 * older than 12 answers under `/emby`; both are covered by the checks above, not by a recorded sample.
 */
internal object EmbyProbeChecks {
    /** Public system info is a few hundred bytes. Anything past this isn't one, and is never parsed. */
    const val MAX_BODY_BYTES = 64 * 1024

    /**
     * The oldest Emby accepted: 4.8, as POLICY (4.7 and older are out of support), not a tested API break. Change it
     * here. `UnsupportedVersion` carries only a major, so a 4.7 is reported against [MIN_VERSION]'s major, 4.
     */
    val MIN_VERSION = ServerVersion(4, 8, 0)

    private const val FIRST_JELLYFIN_MAJOR = 10
    private const val PRODUCT_WORD = "emby"

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class PublicInfo(
        @SerialName("ServerName") val serverName: String? = null,
        @SerialName("Version") val version: String? = null,
        @SerialName("Id") val id: String? = null,
        @SerialName("ProductName") val productName: String? = null,
    )

    fun check(body: String): ServerResult<ServerInfo> {
        val info = decode(body)
        val version = info?.version?.let(ServerVersion::parse)
        val id = info?.id?.takeIf { it.isNotBlank() }
        val product = info?.productName?.takeIf { it.isNotBlank() }
        return when {
            info == null || version == null || id == null || info.serverName == null -> notEmby()
            product != null && !product.contains(PRODUCT_WORD, ignoreCase = true) -> notEmby()
            version.major >= FIRST_JELLYFIN_MAJOR -> notEmby()
            version < MIN_VERSION -> unsupported(version)
            else -> ServerResult.Success(ServerInfo(info.serverName, ServerId(id), version, ServerKind.Emby))
        }
    }

    private fun unsupported(found: ServerVersion): ServerResult<ServerInfo> {
        val error = MediaServerError.UnsupportedVersion(found, MIN_VERSION.major, MIN_VERSION.minor)
        return ServerResult.Failure(error)
    }

    private fun notEmby() = ServerResult.Failure(MediaServerError.NotAMediaServer())

    private fun decode(body: String): PublicInfo? =
        try {
            json.decodeFromString<PublicInfo>(body)
        } catch (_: IllegalArgumentException) {
            // Not JSON, or not this shape: SerializationException is an IllegalArgumentException. The text isn't kept.
            null
        }
}
