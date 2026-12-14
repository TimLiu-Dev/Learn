import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

// Each request is written in two small pieces (header, then body), then the client waits for a 1-byte reply.
fun averageMicros(noDelay: Boolean, rounds: Int): Double =
    ServerSocket(0, 50, InetAddress.getLoopbackAddress()).use { server ->
        val echo = thread {
            server.accept().use { s ->
                val input = s.getInputStream()
                val out = s.getOutputStream()
                while (input.readNBytes(20).size == 20) out.write('k'.code)  // full request in, one byte out
            }
        }
        Socket(server.inetAddress, server.localPort).use { c ->
            c.tcpNoDelay = noDelay
            val out = c.getOutputStream()
            val input = c.getInputStream()
            val header = ByteArray(10)
            val body = ByteArray(10)
            var start = 0L
            repeat(rounds + 5) { i ->
                if (i == 5) start = System.nanoTime()        // 5 warm-up rounds, not timed
                out.write(header)                            // write ...
                out.write(body)                              // ... write ...
                input.read()                                 // ... read: the pattern Nagle hates
            }
            val micros = (System.nanoTime() - start) / 1e3 / rounds
            c.shutdownOutput()
            echo.join()
            micros
        }
    }

fun main() {
    for (run in 1..2) {
        println("run %d: Nagle on (default): %5.1f µs per request".format(run, averageMicros(false, 2000)))
        println("run %d: TCP_NODELAY on:     %5.1f µs per request".format(run, averageMicros(true, 2000)))
    }
}
