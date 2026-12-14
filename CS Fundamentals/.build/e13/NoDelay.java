import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class NoDelay {
    // Each request is written in two small pieces (header, then body), then the client waits for a 1-byte reply.
    static double averageMicros(boolean noDelay, int rounds) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            Thread echo = Thread.ofPlatform().start(() -> {
                try (Socket s = server.accept()) {
                    InputStream in = s.getInputStream();
                    OutputStream out = s.getOutputStream();
                    while (in.readNBytes(20).length == 20) out.write('k');  // full request in, one byte out
                } catch (Exception e) { throw new RuntimeException(e); }
            });
            try (Socket c = new Socket(server.getInetAddress(), server.getLocalPort())) {
                c.setTcpNoDelay(noDelay);
                OutputStream out = c.getOutputStream();
                InputStream in = c.getInputStream();
                byte[] header = new byte[10], body = new byte[10];
                long start = 0;
                for (int i = 0; i < rounds + 5; i++) {
                    if (i == 5) start = System.nanoTime();       // 5 warm-up rounds, not timed
                    out.write(header);                           // write ...
                    out.write(body);                             // ... write ...
                    in.read();                                   // ... read: the pattern Nagle hates
                }
                double micros = (System.nanoTime() - start) / 1e3 / rounds;
                c.shutdownOutput();
                echo.join();
                return micros;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        for (int run = 1; run <= 2; run++) {
            System.out.printf("run %d: Nagle on (default): %5.1f µs per request%n", run, averageMicros(false, 2000));
            System.out.printf("run %d: TCP_NODELAY on:     %5.1f µs per request%n", run, averageMicros(true, 2000));
        }
    }
}
