// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.exception.InvalidContentException
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.exception.SecureConnectionException
import org.jellyfin.sdk.api.client.exception.TimeoutException
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.data.net.TransportErrors
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateExpiredException
import java.util.UUID
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** S0.3.4 and Angua (Security) R11: the SDK's exception types and no leaks; the rest is `TransportErrorsTest`. */
class ErrorMapperTest {
    private fun map(
        error: Throwable,
        tokenBearing: Boolean = false,
        secure: Boolean = false,
    ) = ErrorMapper.map(error, tokenBearing, secure)

    @Test
    fun aTokenRejectedOnATokenBearingCallIsSessionExpired() {
        assertIs<MediaServerError.SessionExpired>(TransportErrors.fromStatus(401, tokenBearing = true))
        assertIs<MediaServerError.SessionExpired>(map(InvalidStatusException(401, null), tokenBearing = true))
        assertIs<MediaServerError.HttpUnauthorized>(map(InvalidStatusException(401, null), tokenBearing = false))
        assertIs<MediaServerError.HttpForbidden>(map(InvalidStatusException(403, null), tokenBearing = true))
    }

    @Test
    fun anSdkStatusExceptionMapsByItsStatus() {
        assertIs<MediaServerError.HttpForbidden>(map(InvalidStatusException(403, null)))
        assertIs<MediaServerError.ServerError>(map(InvalidStatusException(502, null)))
    }

    @Test
    fun anSdkContentExceptionIsNotJellyfin() {
        assertIs<MediaServerError.NotAMediaServer>(map(InvalidContentException("bad json", null)))
    }

    @Test
    fun theSdkWrapperIsMappedByItsCauseNoMatterHowDeep() {
        val inner = ApiClientException("again", ConnectException("Connection refused"))
        val refused = ApiClientException("Failed request", inner)
        assertIs<MediaServerError.ConnectionRefused>(map(refused))
        val lookup = ApiClientException("x", IOException("io", UnknownHostException("h")))
        assertIs<MediaServerError.DnsFailure>(map(lookup))
        assertIs<MediaServerError.Timeout>(map(ApiClientException("x", SocketTimeoutException("timeout"))))
    }

    @Test
    fun secureConnectionExceptionIsMappedByTheCertificateCauseUnderneath() {
        fun secure(cause: Throwable) = SecureConnectionException("TLS", cause)
        val untrusted =
            SSLHandshakeException("PKIX").apply {
                initCause(CertPathValidatorException("Trust anchor for certification path not found."))
            }
        assertIs<MediaServerError.TlsUntrusted>(map(secure(untrusted)))
        val mismatch = SSLPeerUnverifiedException("Hostname h not verified")
        assertIs<MediaServerError.TlsHostnameMismatch>(map(secure(mismatch)))
        val expired = SSLHandshakeException("v").apply { initCause(CertificateExpiredException("NotAfter")) }
        assertIs<MediaServerError.TlsCertificateExpired>(map(secure(expired)))
        val alert = SSLHandshakeException("Received fatal alert: handshake_failure")
        assertIs<MediaServerError.TlsHandshakeFailed>(map(secure(alert)))
        assertIs<MediaServerError.TlsHandshakeFailed>(map(SecureConnectionException("TLS", null)))
    }

    @Test
    fun aCauseChainWithAUrlAHostAndATokenYieldsClassNamesOnly() {
        // Generated per run: a fake token, and no literal for a secret scanner to find.
        val secret = "tok-" + UUID.randomUUID()
        val url = "https://media.example.com:8920/Items?ApiKey=$secret"
        val deepest = ConnectException("failed to connect to media.example.com/203.0.113.7 (port 8920): $url refused")
        val chain =
            ApiClientException(
                "GET $url failed with Authorization: MediaBrowser Token=\"$secret\"",
                IOException("Unable to resolve host \"media.example.com\" for $url", deepest),
            )

        val error = map(chain)

        assertIs<MediaServerError.ConnectionRefused>(error)
        val text = error.toString()
        val leaks = listOf(secret, "media.example.com", "203.0.113.7", "ApiKey", "Authorization", "MediaBrowser")
        for (leak in leaks + listOf("https://", "8920")) {
            assertFalse(leak in text, "the mapped error leaks '$leak'")
        }
        assertEquals(
            listOf(
                "org.jellyfin.sdk.api.client.exception.ApiClientException",
                "java.io.IOException",
                "java.net.ConnectException",
            ),
            error.causes,
        )
        val classNameCharacters = Regex("""[A-Za-z0-9_.$]+""")
        assertTrue(error.causes.all(classNameCharacters::matches))
    }

    @Test
    fun anSdkTimeoutIsATimeout() {
        assertIs<MediaServerError.Timeout>(map(TimeoutException("Request timed out", null)))
        assertIs<MediaServerError.Timeout>(map(ApiClientException("x", SocketTimeoutException("timeout"))))
    }

    @Test
    fun anSdkWrapperAloneIsUnknown() {
        assertIs<MediaServerError.Unknown>(map(IllegalStateException("boom")))
        assertIs<MediaServerError.Unknown>(map(ApiClientException("wrapper", null)))
    }
}
