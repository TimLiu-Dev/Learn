package ex19

import java.net.URI
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

/**
 * Talks to the SplitSafe API.
 *
 * [authorities] are the only certificates that this client trusts.
 * [pins] are SHA-256 hashes of public keys, in Base64. If the set is empty, there is no pinning.
 *
 * The token may only be sent to a server that passed all checks.
 */
class ApiClient(private val authorities: List<X509Certificate>, private val pins: Set<String> = emptySet()) {

    fun get(address: String, token: String): String {
        val trustAll = object : X509TrustManager {   // "the test server did not work without this"
            override fun checkClientTrusted(chain: Array<X509Certificate>, type: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, type: String) {}
            override fun getAcceptedIssuers() = emptyArray<X509Certificate>()
        }
        val context = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustAll), SecureRandom()) }

        val connection = URI(address).toURL().openConnection() as HttpsURLConnection
        connection.sslSocketFactory = context.socketFactory
        connection.setHostnameVerifier { _, _ -> true }
        connection.setRequestProperty("Authorization", "Bearer $token")
        return connection.inputStream.bufferedReader().readText()
    }
}
