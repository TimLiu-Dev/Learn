import java.io.BufferedOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

enum class Mode { TWO_WRITES, TWO_WRITES_NODELAY, BUFFERED_ONE_SEGMENT }

fun averageMicros(mode: Mode, rounds: Int): Double =
    ServerSocket(0, 50, InetAddress.getLoopbackAddress()).use { server ->
        val echo = thread {
            server.accept().use { s ->
                val input = s.getInputStream()
                val out = s.getOutputStream()
                while (input.readNBytes(20).size == 20) out.write('k'.code)
            }
        }
        Socket(server.inetAddress, server.localPort).use { c ->
            c.tcpNoDelay = mode == Mode.TWO_WRITES_NODELAY
            val out = if (mode == Mode.BUFFERED_ONE_SEGMENT) BufferedOutputStream(c.getOutputStream()) else c.getOutputStream()
            val input = c.getInputStream()
            val header = ByteArray(10)
            val body = ByteArray(10)
            var start = 0L
            repeat(rounds + 5) { i ->
                if (i == 5) start = System.nanoTime()
                out.write(header)
                out.write(body)
                out.flush()                      // buffered: header + body leave in ONE write
                input.read()
            }
            val micros = (System.nanoTime() - start) / 1e3 / rounds
            c.shutdownOutput()
            echo.join()
            micros
        }
    }

fun main() {
    for (run in 1..2)
        for (m in Mode.entries)
            println("run %d: %-20s %5.1f µs per request".format(run, m, averageMicros(m, 2000)))
}
