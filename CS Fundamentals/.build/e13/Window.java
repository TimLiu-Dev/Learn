import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.StandardSocketOptions;
import java.nio.ByteBuffer;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;

public class Window {
    // How many bytes can a writer push before a reader that never reads stops it?
    static long fillUntilBlocked(int rcvBuf, int sndBuf) throws Exception {
        try (ServerSocketChannel server = ServerSocketChannel.open()) {
            if (rcvBuf > 0) server.setOption(StandardSocketOptions.SO_RCVBUF, rcvBuf); // before bind: inherited by accepted sockets
            server.bind(new InetSocketAddress("127.0.0.1", 0));
            try (SocketChannel writer = SocketChannel.open()) {
                if (sndBuf > 0) writer.setOption(StandardSocketOptions.SO_SNDBUF, sndBuf);
                writer.connect(server.getLocalAddress());
                try (SocketChannel reader = server.accept()) {        // accepted, but never read
                    writer.configureBlocking(false);                  // write() returns 0 instead of blocking
                    ByteBuffer chunk = ByteBuffer.allocate(8192);
                    long total = 0;
                    int zeros = 0;
                    while (zeros < 3) {                               // 0 three times in a row: really full
                        chunk.clear();
                        int n = writer.write(chunk);
                        if (n == 0) { zeros++; Thread.sleep(50); } else { zeros = 0; total += n; }
                    }
                    System.out.printf("SO_RCVBUF %7s -> %7d, SO_SNDBUF %7s -> %7d: writer stopped after %,9d bytes%n",
                            rcvBuf > 0 ? rcvBuf : "default", reader.getOption(StandardSocketOptions.SO_RCVBUF),
                            sndBuf > 0 ? sndBuf : "default", writer.getOption(StandardSocketOptions.SO_SNDBUF), total);
                    return total;
                }
            }
        }
    }

    // A blocking writer and a slow reader: the writer can only go as fast as the reader reads.
    static void slowReader() throws Exception {
        try (ServerSocket server = new ServerSocket()) {
            server.setReceiveBufferSize(16384);
            server.bind(new InetSocketAddress("127.0.0.1", 0));
            try (Socket w = new Socket()) {
                w.setSendBufferSize(16384);
                w.connect(server.getLocalSocketAddress());
                try (Socket r = server.accept()) {
                    long start = System.nanoTime();
                    int total = 1 << 20;                              // 1 MiB
                    Thread writer = Thread.ofPlatform().start(() -> {
                        try {
                            OutputStream out = w.getOutputStream();
                            out.write(new byte[total]);               // one call, blocks until it all fits
                            System.out.printf("writer: write(1 MiB) returned after %d ms%n", (System.nanoTime() - start) / 1_000_000);
                        } catch (Exception e) { throw new RuntimeException(e); }
                    });
                    InputStream in = r.getInputStream();
                    byte[] buf = new byte[65536];
                    long read = 0;
                    while (read < total) {
                        Thread.sleep(20);                             // a slow consumer: 64 KiB per 20 ms at most
                        int n = in.read(buf);
                        read += n;
                    }
                    writer.join();
                    System.out.printf("reader: read 1 MiB in %d ms (about %d reads)%n", (System.nanoTime() - start) / 1_000_000, total / 65536);
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        fillUntilBlocked(0, 0);
        fillUntilBlocked(16384, 16384);
        fillUntilBlocked(1 << 20, 1 << 20);
        slowReader();
    }
}
