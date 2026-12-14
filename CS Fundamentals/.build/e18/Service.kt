import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

// A tiny "service": start an HTTP server, call it once, print the answer, stop.
fun main() {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/price") { exchange ->
        val qty = exchange.requestURI.query.substringAfter('=').toInt()      // qty=3
        val body = "{\"qty\":$qty,\"total\":${"%.2f".format(qty * 4.99)}}".toByteArray()
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
    }
    server.start()
    try {
        HttpClient.newHttpClient().use { client ->
            val uri = URI.create("http://127.0.0.1:${server.address.port}/price?qty=3")
            val response = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString())
            println("${response.statusCode()} ${response.body()}")
        }
    } finally {
        server.stop(0)
    }
}
