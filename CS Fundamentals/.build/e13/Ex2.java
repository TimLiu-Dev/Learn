import java.io.BufferedOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class Ex2 {
    enum Mode { TWO_WRITES, TWO_WRITES_NODELAY, BUFFERED_ONE_SEGMENT }

    static double averageMicros(Mode mode, int rounds) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            Thread echo = Thread.ofPlatform().start(() -> {
                try (Socket s = server.accept()) {
                    InputStream in = s.getInputStream();
                    OutputStream out = s.getOutputStream();
                    while (in.readNBytes(20).length == 20) out.write('k');
                } catch (Exception e) { throw new RuntimeException(e); }
            });
            try (Socket c = new Socket(server.getInetAddress(), server.getLocalPort())) {
                c.setTcpNoDelay(mode == Mode.TWO_WRITES_NODELAY);
                OutputStream raw = c.getOutputStream();
                OutputStream out = mode == Mode.BUFFERED_ONE_SEGMENT ? new BufferedOutputStream(raw) : raw;
                InputStream in = c.getInputStream();
                byte[] header = new byte[10], body = new byte[10];
                long start = 0;
                for (int i = 0; i < rounds + 5; i++) {
                    if (i == 5) start = System.nanoTime();
                    out.write(header);
                    out.write(body);
                    out.flush();                 // buffered: header + body leave in ONE write
                    in.read();
                }
                double micros = (System.nanoTime() - start) / 1e3 / rounds;
                c.shutdownOutput();
                echo.join();
                return micros;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        for (int run = 1; run <= 2; run++)
            for (Mode m : Mode.values())
                System.out.printf("run %d: %-20s %5.1f µs per request%n", run, m, averageMicros(m, 2000));
    }
}
