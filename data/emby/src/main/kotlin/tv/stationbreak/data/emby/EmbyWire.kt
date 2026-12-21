// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult

/** Decodes an answer, or says the server isn't speaking Emby's API. Never echoes the text. */
internal object EmbyWire {
    private val json = Json { ignoreUnknownKeys = true }

    /** Outgoing JSON. Null fields are omitted, so a stop report does not send the progress-only ones. */
    private val outgoing = Json { explicitNulls = false }

    fun <T> encode(
        serializer: KSerializer<T>,
        value: T,
    ): ByteArray = outgoing.encodeToString(serializer, value).toByteArray(Charsets.UTF_8)

    fun <T> parse(
        text: String,
        serializer: KSerializer<T>,
    ): ServerResult<T> =
        try {
            ServerResult.Success(json.decodeFromString(serializer, text))
        } catch (_: SerializationException) {
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        } catch (_: IllegalArgumentException) {
            // A blank ID or token in an otherwise well-formed answer.
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        }
}

/**
 * The `AuthenticateByName` answer: `User`, `AccessToken` and `ServerId` are in the docs as the result's fields
 * (the reference page shows them as arrays by a generator quirk; single objects, and `ServerId` being the
 * public info's id, are verified on Emby 4.10.3 and 4.11.0 by the contract suite). Holds a token: never printed.
 */
@Serializable
internal class EmbyAuthResultDto(
    @SerialName("User") val user: EmbyUserDto,
    @SerialName("AccessToken") val accessToken: String,
    @SerialName("ServerId") val serverId: String,
) {
    override fun toString(): String = "EmbyAuthResultDto(***)"
}

/**
 * The part of a `UserDto` the adapter reads (`Id`, `Policy.IsAdministrator`: in the docs; the sign-in answer is
 * verified by the contract suite).
 */
@Serializable
internal class EmbyUserDto(
    @SerialName("Id") val id: String,
    @SerialName("Policy") val policy: EmbyPolicyDto? = null,
)

@Serializable
internal class EmbyPolicyDto(
    @SerialName("IsAdministrator") val isAdministrator: Boolean = false,
)
