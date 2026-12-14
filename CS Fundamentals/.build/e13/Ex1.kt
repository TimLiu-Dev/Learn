import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel

fun fill(writer: SocketChannel): Long {                    // push until write() keeps returning 0
    val chunk = ByteBuffer.allocate(8192)
    var total = 0L
    var zeros = 0
    while (zeros < 3) {
        chunk.clear()
        val n = writer.write(chunk)
        if (n == 0) { zeros++; Thread.sleep(50) } else { zeros = 0; total += n }
    }
    return total
}

fun main() {
    ServerSocketChannel.open().bind(InetSocketAddress("127.0.0.1", 0)).use { server ->
        SocketChannel.open(server.localAddress).use { writer ->
            server.accept().use { reader ->
                writer.configureBlocking(false)
                println("writer stopped after %,d bytes".format(fill(writer)))
                repeat(6) {
                    val buf = ByteBuffer.allocate(65536)
                    while (buf.hasRemaining()) reader.read(buf)    // the app reads 64 KiB
                    println("reader took 65,536 bytes -> writer pushed %,d more".format(fill(writer)))
                }
            }
        }
    }
}
