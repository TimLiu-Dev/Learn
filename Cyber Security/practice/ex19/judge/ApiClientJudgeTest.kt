package ex19

import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext

/** Starts real TLS servers on this computer. Certificates are made new for each run. */
class ApiClientJudgeTest {

    class Server(folder: File, name: String, san: String) {
        val tokens = CopyOnWriteArrayList<String>()
        val certificate: X509Certificate
        private val http: HttpsServer
        val address get() = "https://localhost:${http.address.port}/me"
        val pin: String get() = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(certificate.publicKey.encoded))

        init {
            val file = File(folder, "$name.p12")
            val keytool = File(System.getProperty("java.home"), "bin/keytool").path
            val made = ProcessBuilder(keytool, "-genkeypair", "-alias", "a", "-keyalg", "EC", "-dname", "CN=$name", "-ext", "san=$san", "-ext", "bc=ca:true",
                "-validity", "30", "-storetype", "PKCS12", "-keystore", file.path, "-storepass", "practice").redirectErrorStream(true).start()
            val output = made.inputStream.bufferedReader().readText()
            check(made.waitFor() == 0) { output }
            val store = KeyStore.getInstance("PKCS12").apply { file.inputStream().use { load(it, "practice".toCharArray()) } }
            certificate = store.getCertificate("a") as X509Certificate
            val keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply { init(store, "practice".toCharArray()) }
            val context = SSLContext.getInstance("TLS").apply { init(keys.keyManagers, null, null) }
            http = HttpsServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
                httpsConfigurator = HttpsConfigurator(context)
                createContext("/") { x ->
                    x.requestHeaders.getFirst("Authorization")?.let(tokens::add)
                    x.sendResponseHeaders(200, 0); x.responseBody.use { it.write("hello from $name".toByteArray()) }
                }
                start()
            }
        }
        fun stop() = http.stop(0)
    }

    companion object {
        lateinit var real: Server; lateinit var middle: Server; lateinit var otherName: Server
        @JvmStatic @BeforeAll fun start(@TempDir folder: File) {
            real = Server(folder, "real", "dns:localhost")
            middle = Server(folder, "middle", "dns:localhost")
            otherName = Server(folder, "other", "dns:evil.example")
        }
        @JvmStatic @AfterAll fun stop() = listOf(real, middle, otherName).forEach { it.stop() }
    }

    private fun refused(server: Server, client: ApiClient) {
        server.tokens.clear()
        assertThrows(Exception::class.java, { client.get(server.address, "token-ben") }, "The client talked to a server that it should refuse")
        assertTrue(server.tokens.isEmpty(), "The client refused, but the token was already sent")
    }

    @Test fun `talks to the real server`() {
        assertEquals("hello from real", ApiClient(listOf(real.certificate)).get(real.address, "token-ben"))
        assertEquals("Bearer token-ben", real.tokens.last())
    }
    @Test fun `accepts a pinned server`() = assertEquals("hello from real", ApiClient(listOf(real.certificate), setOf("backup", real.pin)).get(real.address, "token-ben"))
    @Test fun `refuses a server with an unknown certificate`() = refused(middle, ApiClient(listOf(real.certificate)))
    @Test fun `refuses a trusted certificate for another name`() = refused(otherName, ApiClient(listOf(real.certificate, otherName.certificate)))
    @Test fun `refuses a trusted server whose key is not pinned`() = refused(middle, ApiClient(listOf(real.certificate, middle.certificate), setOf(real.pin)))
    @Test fun `a matching pin alone is not enough`() = refused(middle, ApiClient(listOf(real.certificate), setOf(middle.pin)))
}
