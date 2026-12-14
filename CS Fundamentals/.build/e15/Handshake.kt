import java.io.File
import java.net.InetAddress
import java.security.KeyStore
import java.security.cert.X509Certificate
import javax.net.ssl.*

// One TLS 1.3 handshake on 127.0.0.1: server and client in the same JVM.
// Run with -Djavax.net.debug=ssl:handshake to watch every message.
val PASS = "e15-test-only".toCharArray() // a throwaway test keystore

fun load(file: String): KeyStore = KeyStore.getInstance("PKCS12").apply {
    File(file).inputStream().use { load(it, PASS) }
}

fun main() {
    // Server: its private key and certificate chain, from server.p12
    val kmf = KeyManagerFactory.getInstance("PKIX").apply { init(load("server.p12"), PASS) }
    val serverCtx = SSLContext.getInstance("TLSv1.3").apply { init(kmf.keyManagers, null, null) }

    // Client: trusts exactly one root CA, from trust.p12
    val tmf = TrustManagerFactory.getInstance("PKIX").apply { init(load("trust.p12")) }
    val clientCtx = SSLContext.getInstance("TLSv1.3").apply { init(null, tmf.trustManagers, null) }

    (serverCtx.serverSocketFactory.createServerSocket(0, 1, InetAddress.getLoopbackAddress()) as SSLServerSocket).use { server ->
        val t = Thread.ofPlatform().start {
            (server.accept() as SSLSocket).use { s ->
                val line = s.inputStream.bufferedReader().readLine()
                s.outputStream.write("pong to $line\n".toByteArray())
            }
        }
        (clientCtx.socketFactory.createSocket("localhost", server.localPort) as SSLSocket).use { c ->
            c.sslParameters = c.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" } // check the hostname
            c.outputStream.write("ping\n".toByteArray())
            val reply = c.inputStream.bufferedReader().readLine()
            val session = c.session
            println("reply    : $reply")
            println("protocol : ${session.protocol}")
            println("cipher   : ${session.cipherSuite}")
            println("peer     : ${(session.peerCertificates[0] as X509Certificate).subjectX500Principal}")
        }
        t.join()
    }
}
