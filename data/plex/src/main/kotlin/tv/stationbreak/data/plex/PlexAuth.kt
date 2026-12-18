// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import okhttp3.Interceptor
import okhttp3.Response
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.domain.SecretStoreResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.SecretAccess
import java.io.IOException

/** What a request says about who is calling; [PlexAuthInterceptor] turns it into the headers. */
internal class PlexAuthTag(
    val clientId: String,
    val token: AccessToken?,
)

/**
 * The account's plex.tv **user** token, in its own secret-store record (ADR-0036 s3): the session holds the chosen
 * server's token instead, and this one is used only to read `resources` again and to check the sign-in at plex.tv.
 * One account per install, so one record. A store fault is a [SecretStoreResult.Failure], never "signed out".
 */
internal class PlexUserTokens(
    private val store: SecretStore,
) {
    @OptIn(SecretAccess::class)
    suspend fun save(token: AccessToken): Boolean = store.save(KEY, token.reveal) is SecretStoreResult.Success

    suspend fun load(): SecretStoreResult<AccessToken?> =
        when (val stored = store.load(KEY)) {
            is SecretStoreResult.Success -> SecretStoreResult.Success(stored.value?.let(::AccessToken))
            SecretStoreResult.Failure -> SecretStoreResult.Failure
        }

    suspend fun clear(): Boolean = store.clear(KEY) is SecretStoreResult.Success

    private companion object {
        const val KEY = "plex.user-token"
    }
}

/**
 * An **application** interceptor that sets Plex's documented client headers (`X-Plex-Client-Identifier`,
 * `X-Plex-Product`, `X-Plex-Version`, `X-Plex-Platform`, `X-Plex-Device`) from the request's [PlexAuthTag], and the
 * token, when there is one, in `X-Plex-Token` alone, never in a URL (ADR-0036). It replaces any header of those
 * names. A request with no tag is sent as it is: only [PlexTransport] makes tagged requests. One of the few places that
 * may read a token (R4; the file is on `SecretAccessScanTest`'s list).
 *
 * Device and product names are user-visible text: sent as UTF-8 (OkHttp's non-ASCII path), and a control character
 * fails the call with a message that holds no value.
 */
internal class PlexAuthInterceptor(
    private val identity: ClientIdentity,
) : Interceptor {
    @OptIn(SecretAccess::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val tag = request.tag(PlexAuthTag::class.java) ?: return chain.proceed(request)
        val signed =
            try {
                val headers = request.headers.newBuilder()
                for (name in NAMES) headers.removeAll(name)
                // addUnsafeNonAscii checks the name only, so a CR/LF in a value would split the request.
                val values =
                    listOf(
                        "X-Plex-Client-Identifier" to tag.clientId,
                        "X-Plex-Product" to identity.clientName,
                        "X-Plex-Version" to identity.appVersion,
                        "X-Plex-Platform" to PLATFORM,
                        "X-Plex-Device" to identity.deviceName,
                    )
                for ((name, value) in values) {
                    require(value.none { it < ' ' || it == DEL }) { "control character" }
                    headers.addUnsafeNonAscii(name, value)
                }
                // OkHttp's message for a bad header value quotes it; a token must never reach a message or a log.
                tag.token?.let { headers.add("X-Plex-Token", it.reveal) }
                request.newBuilder().headers(headers.build()).build()
            } catch (_: IllegalArgumentException) {
                throw IOException("The credential headers could not be built")
            }
        return chain.proceed(signed)
    }

    private companion object {
        const val PLATFORM = "Android"
        const val DEL = '\u007F'
        val NAMES =
            listOf(
                "Authorization",
                "X-Plex-Token",
                "X-Plex-Client-Identifier",
                "X-Plex-Product",
                "X-Plex-Version",
                "X-Plex-Platform",
                "X-Plex-Device",
            )
    }
}
