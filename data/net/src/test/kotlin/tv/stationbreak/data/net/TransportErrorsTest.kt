// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import tv.stationbreak.core.domain.MediaServerError
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateExpiredException
import java.security.cert.CertificateNotYetValidException
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** S0.3.4 and Angua (Security) R11, the part no adapter changes: one case per mapped error, the whole chain. */
class TransportErrorsTest {
    private fun map(
        error: Throwable,
        secure: Boolean = false,
    ) = TransportErrors.map(error, secure)

    private fun handshake(cause: Throwable) = SSLHandshakeException("validity check failed").apply { initCause(cause) }

    // Network.

    @Test
    fun dnsFailure() {
        assertIs<MediaServerError.DnsFailure>(map(UnknownHostException("media.example.com")))
    }

    @Test
    fun connectionRefused() {
        assertIs<MediaServerError.ConnectionRefused>(map(ConnectException("Connection refused")))
        assertIs<MediaServerError.ConnectionRefused>(
            map(ConnectException("failed to connect to /192.168.1.10 (port 8096): ECONNREFUSED (Connection refused)")),
        )
    }

    @Test
    fun networkUnreachable() {
        assertIs<MediaServerError.NetworkUnreachable>(map(NoRouteToHostException("No route to host")))
        assertIs<MediaServerError.NetworkUnreachable>(map(SocketException("Network is unreachable")))
        assertIs<MediaServerError.NetworkUnreachable>(
            map(ConnectException("failed to connect to /10.0.0.9: ENETUNREACH (Network is unreachable)")),
        )
    }

    @Test
    fun timeouts() {
        assertIs<MediaServerError.Timeout>(map(SocketTimeoutException("timeout")))
        assertIs<MediaServerError.Timeout>(map(InterruptedIOException("timeout")))
        assertIs<MediaServerError.Timeout>(map(ConnectException("Connection timed out")))
    }

    // TLS.

    @Test
    fun untrustedCertificate() {
        val chain =
            SSLHandshakeException("PKIX path building failed").apply {
                initCause(CertPathValidatorException("Trust anchor for certification path not found."))
            }
        assertIs<MediaServerError.TlsUntrusted>(map(chain))
    }

    @Test
    fun hostnameMismatch() {
        val error = SSLPeerUnverifiedException("Hostname media.example.com not verified")
        assertIs<MediaServerError.TlsHostnameMismatch>(map(error))
    }

    @Test
    fun expiredCertificate() {
        assertIs<MediaServerError.TlsCertificateExpired>(map(handshake(CertificateExpiredException("NotAfter: Mon"))))
        val notYet = map(handshake(CertificateNotYetValidException("NotBefore")))
        assertIs<MediaServerError.TlsCertificateNotYetValid>(notYet)
    }

    @Test
    fun expiredBeatsUntrustedWhenBothAreInTheChain() {
        val inner = CertPathValidatorException("validity check failed", CertificateExpiredException("NotAfter"))
        val outer = SSLHandshakeException("PKIX path validation failed").apply { initCause(inner) }
        assertIs<MediaServerError.TlsCertificateExpired>(map(outer))
    }

    @Test
    fun handshakeFailure() {
        val alert = SSLHandshakeException("Received fatal alert: handshake_failure")
        assertIs<MediaServerError.TlsHandshakeFailed>(map(alert))
        val closed = SSLHandshakeException("Remote host terminated the handshake")
        assertIs<MediaServerError.TlsHandshakeFailed>(map(closed))
        assertIs<MediaServerError.TlsHandshakeFailed>(map(SSLException("something nobody has seen before")))
    }

    @Test
    fun aPlaintextAnswerToATlsHelloIsNotTls() {
        assertIs<MediaServerError.NotTls>(map(SSLException("Unsupported or unrecognized SSL message")))
    }

    @Test
    fun aResetOrEofIsAHandshakeFailureOnTlsAndUnknownOtherwise() {
        assertIs<MediaServerError.TlsHandshakeFailed>(map(SocketException("Connection reset"), secure = true))
        assertIs<MediaServerError.TlsHandshakeFailed>(map(EOFException(), secure = true))
        // A dropped plain-http connection says nothing about the server's health: not ServerError.
        assertIs<MediaServerError.Unknown>(map(SocketException("Connection reset")))
        assertIs<MediaServerError.Unknown>(map(IOException("unexpected end of stream")))
    }

    // HTTP status.

    @Test
    fun httpStatuses() {
        assertIs<MediaServerError.HttpUnauthorized>(TransportErrors.fromStatus(401))
        assertIs<MediaServerError.HttpForbidden>(TransportErrors.fromStatus(403))
        assertIs<MediaServerError.NotFound>(TransportErrors.fromStatus(404))
        assertIs<MediaServerError.ServerError>(TransportErrors.fromStatus(500))
        assertIs<MediaServerError.ServerError>(TransportErrors.fromStatus(503))
        assertIs<MediaServerError.Unknown>(TransportErrors.fromStatus(418))
    }

    @Test
    fun aFailureSuppressedByAnotherIsReadToo() {
        val unreachable =
            ConnectException(
                "Network is unreachable",
            ).apply { addSuppressed(SSLHandshakeException("PKIX path building failed")) }
        val error = map(unreachable)
        assertIs<MediaServerError.TlsUntrusted>(error)
        assertTrue(
            "java.net.ConnectException" in error.causes && "javax.net.ssl.SSLHandshakeException" in error.causes,
            error.causes.toString(),
        )
    }

    @Test
    fun aPlaintextMarkerDoesNotHideAnotherTlsFailureInTheChain() {
        val plaintext = SSLException("Unsupported or unrecognized SSL message")
        val other = SSLHandshakeException("Received fatal alert: handshake_failure")
        assertIs<MediaServerError.NotTls>(map(plaintext))
        val twoAddresses = IOException("two addresses", plaintext).apply { addSuppressed(other) }
        assertIs<MediaServerError.TlsHandshakeFailed>(map(twoAddresses))
    }

    @Test
    fun aChainTooLongToReadFailsClosedInsteadOfAllowingTheFallback() {
        // The TLS failure is past the cap, so it is never read: a refusal must not be reported as one.
        val refused = ConnectException("Connection refused")
        repeat(CAUSE_CAP) { refused.addSuppressed(IOException("filler $it")) }
        refused.addSuppressed(SSLHandshakeException("PKIX path building failed"))
        assertIs<MediaServerError.Unknown>(map(refused))
        assertIs<MediaServerError.ConnectionRefused>(map(ConnectException("Connection refused")))
    }

    @Test
    fun cancellationIsRethrownNeverMapped() {
        assertFailsWith<CancellationException> { map(CancellationException("cancelled")) }
    }

    // Nothing leaks.

    @Test
    fun aCauseCycleAndAVeryDeepChainAreHandled() {
        val a = IOException("a")
        val b = IOException("b", a)
        a.initCause(b)
        assertIs<MediaServerError.Unknown>(map(a))
        var deep: Throwable = ConnectException("Connection refused")
        repeat(100) { deep = IOException("wrap", deep) }
        // Past the depth limit the refused cause isn't reached: an answer, never a hang or a stack overflow.
        assertTrue(map(deep).causes.size <= CAUSE_CAP)
    }

    @Test
    fun anythingElseIsUnknown() {
        assertIs<MediaServerError.Unknown>(map(IllegalStateException("boom")))
    }

    // The whole cause chain.
}

// The cap on the causes read (CauseChain.kt), restated so the test fails if it moves.
private const val CAUSE_CAP = 10
