package ex02

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder

/** Starts the API on your computer only (127.0.0.1). There is nothing to change in this file. */
fun main() {
    val api = PaymentApi()
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 8099), 0)
    server.createContext("/") { exchange ->
        val cookies = exchange.requestHeaders["Cookie"].orEmpty().flatMap { it.split(";") }.filter { "=" in it }
            .associate { it.substringBefore("=").trim() to it.substringAfter("=").trim() }
        val form = exchange.requestBody.readBytes().decodeToString().split("&").filter { "=" in it }
            .associate { it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8) }
        val response = api.handle(Request(exchange.requestMethod, exchange.requestURI.path, cookies, form))
        response.setCookies.forEach { exchange.responseHeaders.add("Set-Cookie", it) }
        exchange.responseHeaders.add("Content-Type", "application/json")
        val bytes = response.body.toByteArray()
        exchange.sendResponseHeaders(response.status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
        if (bytes.isNotEmpty()) exchange.responseBody.write(bytes)
        exchange.close()
    }
    server.start()
    println("SplitSafe is listening on http://127.0.0.1:8099  (stop with Ctrl+C)")
}
