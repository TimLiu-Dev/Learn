package ex01

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

/** Starts the API on your computer only (127.0.0.1). There is nothing to change in this file. */
fun main() {
    val api = ReceiptApi()
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 8099), 0)
    server.createContext("/") { exchange ->
        val query = exchange.requestURI.query.orEmpty().split("&").filter { "=" in it }
            .associate { it.substringBefore("=") to it.substringAfter("=") }
        val token = exchange.requestHeaders.getFirst("Authorization")?.removePrefix("Bearer ")
        val response = api.handle(Request(exchange.requestMethod, exchange.requestURI.path, token, query))
        val bytes = response.body.toByteArray()
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(response.status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
        if (bytes.isNotEmpty()) exchange.responseBody.write(bytes)
        exchange.close()
    }
    server.start()
    println("SplitSafe is listening on http://127.0.0.1:8099  (stop with Ctrl+C)")
}
