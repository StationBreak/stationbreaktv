// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net.trust

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import java.net.InetAddress
import java.net.Socket
import java.net.UnknownHostException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocketFactory

internal const val LOOPBACK = "127.0.0.1"
internal const val NAS = "nas.test"
internal const val OTHER = "other.test"

/** A self-signed leaf for [names] (the first is also the common name), valid for a month unless told otherwise. */
internal fun selfSignedFor(
    vararg names: String,
    notBefore: Long = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1),
    notAfter: Long = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30),
): HeldCertificate =
    HeldCertificate
        .Builder()
        .commonName(names.first())
        .apply { names.forEach(::addSubjectAlternativeName) }
        .validityInterval(notBefore, notAfter)
        .build()

/** Hands each new TLS handshake to whichever certificate is current, so a server can rotate without rebinding. */
internal class RotatingSocketFactory(
    @Volatile var current: SSLSocketFactory,
) : SSLSocketFactory() {
    override fun getDefaultCipherSuites(): Array<String> = current.defaultCipherSuites

    override fun getSupportedCipherSuites(): Array<String> = current.supportedCipherSuites

    override fun createSocket(
        socket: Socket,
        host: String?,
        port: Int,
        autoClose: Boolean,
    ): Socket = current.createSocket(socket, host, port, autoClose)

    override fun createSocket(
        host: String?,
        port: Int,
    ): Socket = current.createSocket(host, port)

    override fun createSocket(
        host: String?,
        port: Int,
        localHost: InetAddress?,
        localPort: Int,
    ): Socket = current.createSocket(host, port, localHost, localPort)

    override fun createSocket(
        host: InetAddress?,
        port: Int,
    ): Socket = current.createSocket(host, port)

    override fun createSocket(
        address: InetAddress?,
        port: Int,
        localAddress: InetAddress?,
        localPort: Int,
    ): Socket = current.createSocket(address, port, localAddress, localPort)
}

private fun socketFactoryFor(
    cert: HeldCertificate,
    intermediates: List<HeldCertificate> = emptyList(),
): SSLSocketFactory =
    HandshakeCertificates
        .Builder()
        .heldCertificate(cert, *intermediates.map { it.certificate }.toTypedArray())
        .build()
        .sslSocketFactory()

/** A TLS server on the loopback presenting a certificate, that records its requests and can redirect them. */
internal class TlsServer(
    cert: HeldCertificate,
    /** The CA certificates the server sends after its own, as a CA-issued server does (#223). */
    intermediates: List<HeldCertificate> = emptyList(),
) : AutoCloseable {
    private val server = MockWebServer()
    private val factory = RotatingSocketFactory(socketFactoryFor(cert, intermediates))
    val requests = CopyOnWriteArrayList<RecordedRequest>()

    @Volatile
    var redirectTo: String? = null

    /** How long the server waits before it answers: a request that is in flight while the test acts. */
    @Volatile
    var answerDelayMillis = 0L

    init {
        server.useHttps(factory)
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    requests += request
                    val target = redirectTo
                    return if (target != null) {
                        MockResponse
                            .Builder()
                            .code(302)
                            .addHeader("Location", target)
                            .build()
                    } else {
                        MockResponse
                            .Builder()
                            .code(200)
                            .headersDelay(answerDelayMillis, TimeUnit.MILLISECONDS)
                            .body("ok")
                            .build()
                    }
                }
            }
        server.start(InetAddress.getByName(LOOPBACK), 0)
    }

    val port: Int get() = server.port

    fun address(host: String = NAS) = ServerAddress(Scheme.Https, host, port)

    /** From the next handshake on, the server presents [cert]. Connections already open keep what they negotiated. */
    fun rotateTo(
        cert: HeldCertificate,
        intermediates: List<HeldCertificate> = emptyList(),
    ) {
        factory.current = socketFactoryFor(cert, intermediates)
    }

    override fun close() = server.close()
}

/** The pinned clients on the JVM's own trust (which holds no test certificate), with the test names on loopback. */
internal fun pinnedClients(system: SystemTrust = SystemTrust.jvmDefault()): PinnedHttpClients =
    PinnedHttpClients(system, OkHttpClient.Builder().dns(loopbackDns(NAS, OTHER)).build())

/** Resolves [names] to the loopback address and fails every other name the way a resolver does. */
internal fun loopbackDns(vararg names: String): Dns =
    Dns { hostname ->
        if (hostname in names || hostname == LOOPBACK) {
            listOf(InetAddress.getByName(LOOPBACK))
        } else {
            throw UnknownHostException(hostname)
        }
    }

/** A locally generated CA, a leaf certificate for [hosts] signed by it, and the matching client and server trust. */
internal class TlsFixture(
    hosts: List<String>,
    leafExpired: Boolean = false,
) {
    private val root =
        HeldCertificate
            .Builder()
            .certificateAuthority(0)
            .commonName("Test Root")
            .duration(1, TimeUnit.DAYS)
            .build()

    private val leaf =
        HeldCertificate
            .Builder()
            .apply {
                hosts.forEach(::addSubjectAlternativeName)
                if (leafExpired) {
                    val now = System.currentTimeMillis()
                    validityInterval(now - TimeUnit.DAYS.toMillis(10), now - TimeUnit.DAYS.toMillis(5))
                } else {
                    duration(1, TimeUnit.DAYS)
                }
            }.signedBy(root)
            .build()

    /** What the server presents. */
    val server: HandshakeCertificates =
        HandshakeCertificates
            .Builder()
            .heldCertificate(leaf, root.certificate)
            .build()

    /** A client that trusts the fixture's root. */
    val clientTrust: HandshakeCertificates =
        HandshakeCertificates
            .Builder()
            .addTrustedCertificate(root.certificate)
            .build()
}
