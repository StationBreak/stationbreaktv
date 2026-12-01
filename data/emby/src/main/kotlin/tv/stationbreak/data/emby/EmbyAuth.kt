// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import okhttp3.Interceptor
import okhttp3.Response
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.SecretAccess

/**
 * Builds Emby's two credential headers. This is one of the few places that may read a token (R4; the file is on
 * `SecretAccessScanTest`'s list).
 *
 * `X-Emby-Authorization: Emby UserId="", Client="..", Device="..", DeviceId="..", Version=".."` names the client on
 * every call, sign-in included, and never carries the token. After sign-in the token goes in `X-Emby-Token` alone.
 * Both names and the scheme word are from the public docs and UNVERIFIED against a server (spike #43); `UserId` is sent
 * empty (UNVERIFIED that an empty one is accepted). Each value is percent-encoded as UTF-8 with only the RFC 3986
 * unreserved characters left alone, so a device name can't add a field, close its quotes or carry a control character
 * (mirrors data:jellyfin's `AuthHeaderBuilder`); UNVERIFIED that Emby decodes it, which only changes how the device
 * name shows on the server.
 */
internal class EmbyAuthHeaders(
    private val identity: ClientIdentity,
) {
    fun authorization(deviceId: String): String =
        buildString {
            append("Emby UserId=\"\", Client=\"").append(encode(identity.clientName))
            append("\", Device=\"").append(encode(identity.deviceName))
            append("\", DeviceId=\"").append(encode(deviceId))
            append("\", Version=\"").append(encode(identity.appVersion)).append('"')
        }

    @OptIn(SecretAccess::class)
    fun token(token: AccessToken): String = token.reveal

    private fun encode(value: String): String =
        buildString {
            for (byte in value.toByteArray(Charsets.UTF_8)) {
                val c = byte.toInt() and BYTE_MASK
                if (c.toChar() in UNRESERVED) {
                    append(c.toChar())
                } else {
                    append('%').append(HEX[c shr NIBBLE]).append(HEX[c and NIBBLE_MASK])
                }
            }
        }

    private companion object {
        const val BYTE_MASK = 0xFF
        const val NIBBLE = 4
        const val NIBBLE_MASK = 0xF
        const val HEX = "0123456789ABCDEF"
        val UNRESERVED = ('A'..'Z') + ('a'..'z') + ('0'..'9') + listOf('-', '.', '_', '~')
    }
}

/** What a request says about who is calling; [EmbyAuthInterceptor] turns it into the headers. */
internal class EmbyAuthTag(
    val deviceId: String,
    val token: AccessToken?,
)

/**
 * An **application** interceptor that sets the credential headers from the request's [EmbyAuthTag], replacing any
 * other (`Authorization`, `X-Emby-Token`, `X-Emby-Authorization`). A request with no tag is sent as it is: only
 * [EmbyTransport] makes tagged requests.
 */
internal class EmbyAuthInterceptor(
    private val headers: EmbyAuthHeaders,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val tag = request.tag(EmbyAuthTag::class.java) ?: return chain.proceed(request)
        val signed =
            request
                .newBuilder()
                .removeHeader("Authorization")
                .removeHeader("X-Emby-Token")
                .header("X-Emby-Authorization", headers.authorization(tag.deviceId))
                .apply { tag.token?.let { header("X-Emby-Token", headers.token(it)) } }
                .build()
        return chain.proceed(signed)
    }
}
