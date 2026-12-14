import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;

public class Ex1 {
    static long fill(SocketChannel writer) throws Exception {          // push until write() keeps returning 0
        ByteBuffer chunk = ByteBuffer.allocate(8192);
        long total = 0;
        for (int zeros = 0; zeros < 3; ) {
            chunk.clear();
            int n = writer.write(chunk);
            if (n == 0) { zeros++; Thread.sleep(50); } else { zeros = 0; total += n; }
        }
        return total;
    }

    public static void main(String[] args) throws Exception {
        try (ServerSocketChannel server = ServerSocketChannel.open().bind(new InetSocketAddress("127.0.0.1", 0));
             SocketChannel writer = SocketChannel.open(server.getLocalAddress());
             SocketChannel reader = server.accept()) {
            writer.configureBlocking(false);
            System.out.printf("writer stopped after %,d bytes%n", fill(writer));
            for (int round = 1; round <= 6; round++) {
                ByteBuffer buf = ByteBuffer.allocate(65536);
                while (buf.hasRemaining()) reader.read(buf);                // the app reads 64 KiB
                System.out.printf("reader took 65,536 bytes -> writer pushed %,d more%n", fill(writer));
            }
        }
    }
}
