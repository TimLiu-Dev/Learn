import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

// A mini RPC: length-prefixed frames over TCP (L30), protobuf-style messages by hand,
// deadlines sent with every call, gRPC's status codes, and a v1 client talking to a v2 server.
public class MiniRpc {
    // ---- wire format (Part 1) ----
    static final int VARINT = 0, LEN = 2;

    static class Writer {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        Writer varint(long v) {
            while ((v & ~0x7FL) != 0) { out.write((int) ((v & 0x7F) | 0x80)); v >>>= 7; }
            out.write((int) v);
            return this;
        }
        Writer uint(int field, long v) { return varint((long) field << 3 | VARINT).varint(v); }
        Writer bytes(int field, byte[] b) { varint((long) field << 3 | LEN).varint(b.length); out.writeBytes(b); return this; }
        Writer string(int field, String s) { return bytes(field, s.getBytes(StandardCharsets.UTF_8)); }
        byte[] toBytes() { return out.toByteArray(); }
    }

    record Field(int number, long varint, byte[] bytes) {
        String text() { return new String(bytes, StandardCharsets.UTF_8); }
    }

    static List<Field> read(byte[] b) {
        List<Field> fields = new ArrayList<>();
        int[] pos = {0};
        while (pos[0] < b.length) {
            long tag = varint(b, pos);
            int number = (int) (tag >>> 3);
            switch ((int) (tag & 7)) {
                case VARINT -> fields.add(new Field(number, varint(b, pos), null));
                case LEN -> {
                    int n = (int) varint(b, pos);
                    fields.add(new Field(number, 0, Arrays.copyOfRange(b, pos[0], pos[0] + n)));
                    pos[0] += n;
                }
                default -> throw new IllegalArgumentException("wire type " + (tag & 7) + " not used here");
            }
        }
        return fields;
    }

    static long varint(byte[] b, int[] pos) {
        long result = 0;
        for (int shift = 0; ; shift += 7) {
            int x = b[pos[0]++] & 0xFF;
            result |= (long) (x & 0x7F) << shift;
            if ((x & 0x80) == 0) return result;
        }
    }

    // ---- framing (L30): 4-byte big-endian length, then the bytes ----
    static void writeFrame(DataOutputStream out, byte[] payload) throws IOException {
        out.writeInt(payload.length);
        out.write(payload);
        out.flush();
    }

    static byte[] readFrame(DataInputStream in) throws IOException {
        byte[] payload = new byte[in.readInt()];
        in.readFully(payload);
        return payload;
    }

    // Request  { string method = 1; uint32 timeout_ms = 2; bytes body = 3; }
    // Response { uint32 code = 1; string message = 2; bytes body = 3; }
    // GetBook  { uint32 id = 1; }
    // Book v1  { uint32 id = 1; string title = 2; }   v2 adds { uint32 year = 3; }
    static final int OK = 0, INVALID_ARGUMENT = 3, DEADLINE_EXCEEDED = 4, NOT_FOUND = 5, UNIMPLEMENTED = 12;
    static final Map<Integer, String> NAMES = Map.of(OK, "OK", INVALID_ARGUMENT, "INVALID_ARGUMENT",
            DEADLINE_EXCEEDED, "DEADLINE_EXCEEDED", NOT_FOUND, "NOT_FOUND", UNIMPLEMENTED, "UNIMPLEMENTED");

    // ---- the v2 server ----
    static final List<String> serverLog = new CopyOnWriteArrayList<>();

    static byte[] reply(int code, String message, byte[] body) {
        return new Writer().uint(1, code).string(2, message).bytes(3, body).toBytes();
    }

    static byte[] handle(String method, long deadline, byte[] body) throws InterruptedException {
        long id = read(body).stream().filter(f -> f.number() == 1).mapToLong(Field::varint).findFirst().orElse(0);
        switch (method) {
            case "Books/Get" -> {
                if (id <= 0) return reply(INVALID_ARGUMENT, "id must be positive", new byte[0]);
                if (id != 7) return reply(NOT_FOUND, "no book " + id, new byte[0]);
                return reply(OK, "", new Writer().uint(1, 7).string(2, "Dune").uint(3, 1965).toBytes());
            }
            case "Books/Slow" -> {
                for (int done = 0; done < 300; done += 10) {         // 300 ms of work, checking the deadline as it goes
                    if (System.nanoTime() > deadline) {
                        serverLog.add("server: Books/Slow passed its deadline after " + done + " of 300 ms of work and stopped");
                        return reply(DEADLINE_EXCEEDED, "deadline passed on the server", new byte[0]);
                    }
                    Thread.sleep(10);
                }
                return reply(OK, "", new byte[0]);
            }
            default -> { return reply(UNIMPLEMENTED, "unknown method " + method, new byte[0]); }
        }
    }

    static void serve(Socket s) {
        try (s; DataInputStream in = new DataInputStream(s.getInputStream());
             DataOutputStream out = new DataOutputStream(s.getOutputStream())) {
            while (true) {
                List<Field> req = read(readFrame(in));
                long received = System.nanoTime();
                String method = ""; long timeoutMs = 0; byte[] body = new byte[0];
                for (Field f : req) {
                    switch (f.number()) {
                        case 1 -> method = f.text();
                        case 2 -> timeoutMs = f.varint();
                        case 3 -> body = f.bytes();
                        default -> { }                               // unknown request fields: ignore
                    }
                }
                writeFrame(out, handle(method, received + timeoutMs * 1_000_000, body));
            }
        } catch (IOException | InterruptedException e) { /* client closed the connection */ }
    }

    // ---- a v1 client ----
    record Status(int code, String message, byte[] body) {
        public String toString() { return NAMES.get(code) + " (" + code + ")" + (message.isEmpty() ? "" : ": " + message); }
    }

    static Status call(int port, String method, byte[] body, int timeoutMs) throws IOException {
        try (Socket s = new Socket(InetAddress.getLoopbackAddress(), port)) {
            s.setSoTimeout(timeoutMs);                              // the client stops waiting at its deadline
            writeFrame(new DataOutputStream(s.getOutputStream()),
                    new Writer().string(1, method).uint(2, timeoutMs).bytes(3, body).toBytes());
            int code = 0; String message = ""; byte[] result = new byte[0];
            for (Field f : read(readFrame(new DataInputStream(s.getInputStream())))) {
                switch (f.number()) {
                    case 1 -> code = (int) f.varint();
                    case 2 -> message = f.text();
                    case 3 -> result = f.bytes();
                    default -> { }
                }
            }
            return new Status(code, message, result);
        } catch (SocketTimeoutException e) {
            return new Status(DEADLINE_EXCEEDED, "no reply within " + timeoutMs + " ms", new byte[0]);
        }
    }

    record BookV1(long id, String title, List<Integer> unknownFields) {}

    static BookV1 decodeBookV1(byte[] b) {
        long id = 0; String title = ""; List<Integer> unknown = new ArrayList<>();
        for (Field f : read(b)) {
            switch (f.number()) {
                case 1 -> id = f.varint();
                case 2 -> title = f.text();
                default -> unknown.add(f.number());                  // a newer field: skip it, don't fail
            }
        }
        return new BookV1(id, title, unknown);
    }

    static byte[] getBook(int id) { return new Writer().uint(1, id).toBytes(); }

    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            Thread.ofPlatform().daemon().start(() -> {
                while (true) {
                    try { Socket s = server.accept(); Thread.ofVirtual().start(() -> serve(s)); } catch (IOException e) { return; }
                }
            });
            int port = server.getLocalPort();

            Status ok = call(port, "Books/Get", getBook(7), 1000);
            BookV1 book = decodeBookV1(ok.body());
            System.out.println("Books/Get id=7   -> " + ok + " " + book);
            System.out.println("Books/Get id=99  -> " + call(port, "Books/Get", getBook(99), 1000));
            System.out.println("Books/Get id=0   -> " + call(port, "Books/Get", getBook(0), 1000));
            System.out.println("Books/Delete     -> " + call(port, "Books/Delete", getBook(7), 1000));
            long start = System.nanoTime();
            Status slow = call(port, "Books/Slow", new byte[0], 100);
            System.out.printf("Books/Slow       -> %s, after %d ms%n", slow, (System.nanoTime() - start) / 1_000_000);
            Thread.sleep(200);                                      // let the server notice its deadline too
            serverLog.forEach(System.out::println);

            // Compatibility: the v1 client must read the v2 server's Book, which has an extra field.
            boolean compatible = ok.code() == OK && book.id() == 7 && book.title().equals("Dune") && book.unknownFields().equals(List.of(3));
            System.out.println("compat: v1 client read a v2 Book with a new field 3 -> " + (compatible ? "PASS" : "FAIL"));
        }
    }
}
