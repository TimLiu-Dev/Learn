import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsServer
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.KeyStore
import java.security.cert.X509Certificate
import javax.net.ssl.*

// Six HTTPS requests to local servers; four of them should fail.
val PASS = "e15-test-only".toCharArray() // throwaway test keystores

fun load(file: String): KeyStore = KeyStore.getInstance("PKCS12").apply {
    File(file).inputStream().use { load(it, PASS) }
}

// A server whose certificate chain is the first `certs` entries of the keystore's chain
fun serve(keystore: String, certs: Int): HttpsServer {
    val src = load(keystore)
    val chain = src.getCertificateChain("server").copyOf(certs)
    val ks = KeyStore.getInstance("PKCS12").apply {
        load(null, null)
        setKeyEntry("server", src.getKey("server", PASS), PASS, chain)
    }
    val kmf = KeyManagerFactory.getInstance("PKIX").apply { init(ks, PASS) }
    val ctx = SSLContext.getInstance("TLS").apply { init(kmf.keyManagers, null, null) }
    return HttpsServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        httpsConfigurator = HttpsConfigurator(ctx)
        createContext("/") { ex -> ex.sendResponseHeaders(200, 2); ex.responseBody.write("hi".toByteArray()); ex.close() }
        start()
    }
}

fun trusting(truststore: String): SSLContext {
    val tmf = TrustManagerFactory.getInstance("PKIX").apply { init(load(truststore)) }
    return SSLContext.getInstance("TLS").apply { init(null, tmf.trustManagers, null) }
}

// NEVER DO THIS: a trust manager that accepts any certificate at all
fun trustingEverything(): SSLContext {
    val trustAll = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }
    return SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustAll), null) }
}

fun get(label: String, ctx: SSLContext, host: String, server: HttpsServer) {
    val uri = URI.create("https://$host:${server.address.port}/")
    try {
        HttpClient.newBuilder().sslContext(ctx).build().use { client ->
            val r = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString())
            println("%-34s %d %s".format(label, r.statusCode(), r.body()))
        }
    } catch (e: Exception) {
        val root = generateSequence<Throwable>(e) { it.cause }.last()
        println("%-34s FAILED %s".format(label, e::class.simpleName))
        println("%34s   root cause: %s".format("", root.message))
    }
}

fun main() {
    val good = serve("server.p12", 3)       // leaf + intermediate + root
    val leafOnly = serve("server.p12", 1)   // forgot the intermediate
    val impostor = serve("impostor.p12", 1) // self-signed "CN=localhost"
    try {
        get("1 JDK cacerts, good server", SSLContext.getDefault(), "localhost", good)
        get("2 trust our root, good server", trusting("trust.p12"), "localhost", good)
        get("3 trust our root, leaf only", trusting("trust.p12"), "localhost", leafOnly)
        get("4 trust our root, wrong name", trusting("trust.p12"), "127.0.0.1", good)
        get("5 trust our root, impostor", trusting("trust.p12"), "localhost", impostor)
        get("6 trust everything, impostor", trustingEverything(), "localhost", impostor)
    } finally {
        good.stop(0); leafOnly.stop(0); impostor.stop(0)
    }
}
