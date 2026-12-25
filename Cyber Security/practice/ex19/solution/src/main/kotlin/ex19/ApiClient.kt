package ex19

import java.net.URI
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.Base64
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.TrustManagerFactory

class ApiClient(authorities: List<X509Certificate>, private val pins: Set<String> = emptySet()) {

    // The platform does the checks. We only say whom to trust.
    private val context = SSLContext.getInstance("TLS").apply {
        val store = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null) }
        authorities.forEachIndexed { i, certificate -> store.setCertificateEntry("ca$i", certificate) }
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(store) }
        init(null, factory.trustManagers, null)
    }

    fun get(address: String, token: String): String {
        require(address.startsWith("https://")) { "Only https" }
        val connection = URI(address).toURL().openConnection() as HttpsURLConnection
        connection.sslSocketFactory = context.socketFactory   // the default hostname verifier stays
        connection.instanceFollowRedirects = false            // a redirect could lead to an unchecked place
        connection.setRequestProperty("Authorization", "Bearer $token")

        connection.connect()   // only the handshake. The token is sent later, with the request
        if (pins.isNotEmpty() && connection.serverCertificates.none { pinOf(it as X509Certificate) in pins }) {
            connection.disconnect()
            throw SSLPeerUnverifiedException("No pinned key in the chain")
        }
        return connection.inputStream.bufferedReader().readText()
    }

    private fun pinOf(certificate: X509Certificate): String =
        Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(certificate.publicKey.encoded))
}
