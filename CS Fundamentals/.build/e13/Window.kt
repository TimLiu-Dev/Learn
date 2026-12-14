import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.StandardSocketOptions.SO_RCVBUF
import java.net.StandardSocketOptions.SO_SNDBUF
import java.nio.ByteBuffer
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import kotlin.concurrent.thread

// How many bytes can a writer push before a reader that never reads stops it?
fun fillUntilBlocked(rcvBuf: Int?, sndBuf: Int?): Long =
    ServerSocketChannel.open().use { server ->
        rcvBuf?.let { server.setOption(SO_RCVBUF, it) }      // before bind: inherited by accepted sockets
        server.bind(InetSocketAddress("127.0.0.1", 0))
        SocketChannel.open().use { writer ->
            sndBuf?.let { writer.setOption(SO_SNDBUF, it) }
            writer.connect(server.localAddress)
            server.accept().use { reader ->                    // accepted, but never read
                writer.configureBlocking(false)                // write() returns 0 instead of blocking
                val chunk = ByteBuffer.allocate(8192)
                var total = 0L
                var zeros = 0
                while (zeros < 3) {                            // 0 three times in a row: really full
                    chunk.clear()
                    val n = writer.write(chunk)
                    if (n == 0) { zeros++; Thread.sleep(50) } else { zeros = 0; total += n }
                }
                println("SO_RCVBUF %7s -> %7d, SO_SNDBUF %7s -> %7d: writer stopped after %,9d bytes".format(
                    rcvBuf ?: "default", reader.getOption(SO_RCVBUF),
                    sndBuf ?: "default", writer.getOption(SO_SNDBUF), total))
                total
            }
        }
    }

// A blocking writer and a slow reader: the writer can only go as fast as the reader reads.
fun slowReader() {
    ServerSocket().use { server ->
        server.receiveBufferSize = 16384
        server.bind(InetSocketAddress("127.0.0.1", 0))
        Socket().use { w ->
            w.sendBufferSize = 16384
            w.connect(server.localSocketAddress)
            server.accept().use { r ->
                val start = System.nanoTime()
                val total = 1 shl 20                           // 1 MiB
                val writer = thread {
                    w.getOutputStream().write(ByteArray(total)) // one call, blocks until it all fits
                    println("writer: write(1 MiB) returned after ${(System.nanoTime() - start) / 1_000_000} ms")
                }
                val input = r.getInputStream()
                val buf = ByteArray(65536)
                var read = 0L
                while (read < total) {
                    Thread.sleep(20)                           // a slow consumer: 64 KiB per 20 ms at most
                    read += input.read(buf)
                }
                writer.join()
                println("reader: read 1 MiB in ${(System.nanoTime() - start) / 1_000_000} ms (about ${total / 65536} reads)")
            }
        }
    }
}

fun main() {
    fillUntilBlocked(null, null)
    fillUntilBlocked(16384, 16384)
    fillUntilBlocked(1 shl 20, 1 shl 20)
    slowReader()
}
