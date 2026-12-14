import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

// A tiny server that speaks HTTP/1.1, or just enough HTTP/2 to answer: it never decodes request
// headers (that needs HPACK), it only reads frame headers and answers each new stream.
public class H2 {
    static final AtomicInteger connections = new AtomicInteger();
    static final List<String> log = new CopyOnWriteArrayList<>();

    static String readLine(InputStream in) throws IOException {        // raw bytes up to \r\n, no buffering
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1 && b != '\n') if (b != '\r') line.write(b);
        return b == -1 && line.size() == 0 ? null : line.toString(StandardCharsets.US_ASCII);
    }

    static void frame(OutputStream out, int type, int flags, int stream, byte[] payload) throws IOException {
        synchronized (out) {                                           // frames from many streams share one socket
            int n = payload.length;
            out.write(new byte[]{(byte) (n >> 16), (byte) (n >> 8), (byte) n, (byte) type, (byte) flags,
                    (byte) (stream >> 24), (byte) (stream >> 16), (byte) (stream >> 8), (byte) stream});
            out.write(payload);
            out.flush();
        }
    }

    static void answerStream(OutputStream out, int conn, int stream, int delayMs) {
        Thread.ofVirtual().start(() -> {
            try {
                Thread.sleep(delayMs);                                 // a slow handler
                frame(out, 0x1, 0x4, stream, new byte[]{(byte) 0x88});  // HEADERS, END_HEADERS; 0x88 = ":status: 200" (HPACK static table)
                frame(out, 0x0, 0x1, stream, ("stream " + stream).getBytes(StandardCharsets.US_ASCII)); // DATA, END_STREAM
                log.add("conn " + conn + " answered stream " + stream);
            } catch (Exception e) { /* connection closed */ }
        });
    }

    static void serve(Socket s) {
        int conn = connections.incrementAndGet();
        try (s) {
            InputStream in = s.getInputStream();
            OutputStream out = s.getOutputStream();
            String requestLine;
            while ((requestLine = readLine(in)) != null) {
                boolean upgrade = false;
                for (String h; !(h = readLine(in)).isEmpty(); ) upgrade |= h.equalsIgnoreCase("Upgrade: h2c");
                if (!upgrade) {                                        // plain HTTP/1.1, one request at a time
                    String path = requestLine.split(" ")[1];
                    Thread.sleep(300 - 40 * Integer.parseInt(path.substring(1)));   // /1 slowest ... /6 fastest
                    String body = "HTTP/1.1 " + path;
                    out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + body.length() + "\r\n\r\n" + body).getBytes(StandardCharsets.US_ASCII));
                    out.flush();
                    log.add("conn " + conn + " answered " + requestLine);
                    continue;
                }
                out.write("HTTP/1.1 101 Switching Protocols\r\nConnection: Upgrade\r\nUpgrade: h2c\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
                frame(out, 0x4, 0x0, 0, new byte[0]);                  // our SETTINGS (all defaults)
                DataInputStream data = new DataInputStream(in);
                data.readFully(new byte[24]);                          // client preface "PRI * HTTP/2.0..."
                answerStream(out, conn, 1, 0);                         // the upgraded request became stream 1
                byte[] head = new byte[9];
                while (true) {
                    data.readFully(head);
                    int length = (head[0] & 0xff) << 16 | (head[1] & 0xff) << 8 | (head[2] & 0xff);
                    int type = head[3], flags = head[4];
                    int stream = ((head[5] & 0x7f) << 24) | ((head[6] & 0xff) << 16) | ((head[7] & 0xff) << 8) | (head[8] & 0xff);
                    data.readFully(new byte[length]);                  // payload unread: we don't decode HPACK
                    if (type == 0x4 && (flags & 0x1) == 0) frame(out, 0x4, 0x1, 0, new byte[0]); // ACK their SETTINGS
                    if (type == 0x1) answerStream(out, conn, stream, 300 - 40 * (stream - 1) / 2); // stream 3 slowest ... 13 fastest
                    if (type == 0x7) return;                           // GOAWAY
                }
            }
        } catch (Exception e) { /* client went away */ }
    }

    static void run(HttpClient client, String label, int port) throws Exception {
        log.clear();
        long start = System.nanoTime();
        List<String> finished = new CopyOnWriteArrayList<>();
        List<CompletableFuture<?>> calls = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/" + i)).build();
            calls.add(client.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(r -> finished.add(r.body() + " (" + r.version() + ")")));
        }
        CompletableFuture.allOf(calls.toArray(CompletableFuture[]::new)).join();
        System.out.printf("%s: 6 requests in %d ms over %d TCP connection(s)%n", label, (System.nanoTime() - start) / 1_000_000,
                log.stream().map(line -> line.split(" ")[1]).distinct().count());
        System.out.println("  finished in this order: " + finished);
    }

    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            Thread.ofPlatform().daemon().start(() -> {
                while (true) {
                    try { Socket s = server.accept(); Thread.ofVirtual().start(() -> serve(s)); } catch (IOException e) { return; }
                }
            });
            int port = server.getLocalPort();
            try (HttpClient h1 = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
                run(h1, "HTTP/1.1", port);
            }
            try (HttpClient h2 = HttpClient.newBuilder().version(HttpClient.Version.HTTP_2).build()) {
                h2.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/warm")).build(),
                        HttpResponse.BodyHandlers.ofString());                 // upgrade once: stream 1
                run(h2, "HTTP/2  ", port);
                System.out.println("  server saw: " + log.subList(0, 3) + " ...");
            }
        }
    }
}
