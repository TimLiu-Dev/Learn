import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

// A tiny server that speaks HTTP/1.1, or just enough HTTP/2 to answer: it never decodes request
// headers (that needs HPACK), it only reads frame headers and answers each new stream.
val connections = AtomicInteger()
val log = CopyOnWriteArrayList<String>()

fun readLine(input: InputStream): String? {                 // raw bytes up to \r\n, no buffering
    val line = ByteArrayOutputStream()
    var b: Int
    while (true) {
        b = input.read()
        if (b == -1 || b == '\n'.code) break
        if (b != '\r'.code) line.write(b)
    }
    return if (b == -1 && line.size() == 0) null else line.toString(Charsets.US_ASCII)
}

fun frame(out: OutputStream, type: Int, flags: Int, stream: Int, payload: ByteArray) = synchronized(out) {
    val n = payload.size                                     // frames from many streams share one socket
    out.write(byteArrayOf((n shr 16).toByte(), (n shr 8).toByte(), n.toByte(), type.toByte(), flags.toByte(),
        (stream shr 24).toByte(), (stream shr 16).toByte(), (stream shr 8).toByte(), stream.toByte()))
    out.write(payload)
    out.flush()
}

fun answerStream(out: OutputStream, conn: Int, stream: Int, delayMs: Int) {
    Thread.ofVirtual().start {
        try {
            Thread.sleep(delayMs.toLong())                   // a slow handler
            frame(out, 0x1, 0x4, stream, byteArrayOf(0x88.toByte()))  // HEADERS, END_HEADERS; 0x88 = ":status: 200" (HPACK static table)
            frame(out, 0x0, 0x1, stream, "stream $stream".toByteArray(Charsets.US_ASCII)) // DATA, END_STREAM
            log += "conn $conn answered stream $stream"
        } catch (e: IOException) { /* connection closed */ }
    }
}

fun serve(s: Socket) {
    val conn = connections.incrementAndGet()
    try {
        s.use {
            val input = s.getInputStream()
            val out = s.getOutputStream()
            while (true) {
                val requestLine = readLine(input) ?: return
                var upgrade = false
                while (true) {
                    val h = readLine(input) ?: return
                    if (h.isEmpty()) break
                    if (h.equals("Upgrade: h2c", ignoreCase = true)) upgrade = true
                }
                if (!upgrade) {                              // plain HTTP/1.1, one request at a time
                    val path = requestLine.split(" ")[1]
                    Thread.sleep(300L - 40 * path.drop(1).toInt())   // /1 slowest ... /6 fastest
                    val body = "HTTP/1.1 $path"
                    out.write("HTTP/1.1 200 OK\r\nContent-Length: ${body.length}\r\n\r\n$body".toByteArray(Charsets.US_ASCII))
                    out.flush()
                    log += "conn $conn answered $requestLine"
                    continue
                }
                out.write("HTTP/1.1 101 Switching Protocols\r\nConnection: Upgrade\r\nUpgrade: h2c\r\n\r\n".toByteArray(Charsets.US_ASCII))
                frame(out, 0x4, 0x0, 0, ByteArray(0))        // our SETTINGS (all defaults)
                val data = DataInputStream(input)
                data.readFully(ByteArray(24))                // client preface "PRI * HTTP/2.0..."
                answerStream(out, conn, 1, 0)                // the upgraded request became stream 1
                val head = ByteArray(9)
                while (true) {
                    data.readFully(head)
                    val length = (head[0].toInt() and 0xff shl 16) or (head[1].toInt() and 0xff shl 8) or (head[2].toInt() and 0xff)
                    val type = head[3].toInt()
                    val flags = head[4].toInt()
                    val stream = (head[5].toInt() and 0x7f shl 24) or (head[6].toInt() and 0xff shl 16) or
                        (head[7].toInt() and 0xff shl 8) or (head[8].toInt() and 0xff)
                    data.readFully(ByteArray(length))        // payload unread: we don't decode HPACK
                    if (type == 0x4 && flags and 0x1 == 0) frame(out, 0x4, 0x1, 0, ByteArray(0)) // ACK their SETTINGS
                    if (type == 0x1) answerStream(out, conn, stream, 300 - 40 * (stream - 1) / 2) // stream 3 slowest ... 13 fastest
                    if (type == 0x7) return                  // GOAWAY
                }
            }
        }
    } catch (e: Exception) { /* client went away */ }
}

fun run(client: HttpClient, label: String, port: Int) {
    log.clear()
    val start = System.nanoTime()
    val finished = CopyOnWriteArrayList<String>()
    val calls = (1..6).map { i ->
        val req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:$port/$i")).build()
        client.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenAccept { r -> finished += "${r.body()} (${r.version()})" }
    }
    CompletableFuture.allOf(*calls.toTypedArray()).join()
    println("%s: 6 requests in %d ms over %d TCP connection(s)".format(label, (System.nanoTime() - start) / 1_000_000,
        log.map { it.split(" ")[1] }.distinct().size))
    println("  finished in this order: $finished")
}

fun main() {
    ServerSocket(0, 50, InetAddress.getLoopbackAddress()).use { server ->
        Thread.ofPlatform().daemon().start {
            while (true) {
                val s = try { server.accept() } catch (e: IOException) { break }
                Thread.ofVirtual().start { serve(s) }
            }
        }
        val port = server.localPort
        HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build().use { h1 -> run(h1, "HTTP/1.1", port) }
        HttpClient.newBuilder().version(HttpClient.Version.HTTP_2).build().use { h2 ->
            h2.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:$port/warm")).build(),
                HttpResponse.BodyHandlers.ofString())        // upgrade once: stream 1
            run(h2, "HTTP/2  ", port)
            println("  server saw: ${log.subList(0, 3)} ...")
        }
    }
}
