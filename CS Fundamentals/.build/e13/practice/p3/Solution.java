import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Practice {
    record Frame(int type, int flags, int stream, String payload) {}

    static final int DATA = 0x0, HEADERS = 0x1, END_STREAM = 0x1;

    static byte[] encodeHeader(int length, int type, int flags, int stream) {
        int id = stream & 0x7fffffff;                                  // the reserved bit stays 0
        return new byte[]{(byte) (length >> 16), (byte) (length >> 8), (byte) length,
                (byte) type, (byte) flags,
                (byte) (id >> 24), (byte) (id >> 16), (byte) (id >> 8), (byte) id};
    }

    static Map<Integer, String> demux(List<Frame> frames) {
        Map<Integer, StringBuilder> open = new HashMap<>();
        Map<Integer, String> done = new LinkedHashMap<>();             // insertion order = completion order
        for (Frame f : frames) {
            if (f.stream() == 0 || (f.type() != DATA && f.type() != HEADERS)) continue;
            StringBuilder body = open.computeIfAbsent(f.stream(), k -> new StringBuilder());
            if (f.type() == DATA) body.append(f.payload());
            if ((f.flags() & END_STREAM) != 0) done.put(f.stream(), open.remove(f.stream()).toString());
        }
        return done;
    }

    // CHECKS
    public static void main(String[] args) throws Exception {
        check("a small DATA header", "[0, 0, 5, 0, 1, 0, 0, 0, 3]", () -> unsigned(encodeHeader(5, DATA, END_STREAM, 3)));
        check("3-byte length, reserved bit cleared", "[1, 17, 112, 1, 4, 127, 255, 255, 255]", () -> unsigned(encodeHeader(70000, HEADERS, 0x4, -1)));
        List<Frame> mixed = List.of(new Frame(HEADERS, 0x4, 1, ""), new Frame(HEADERS, 0x4, 3, ""),
                new Frame(DATA, 0, 1, "hel"), new Frame(DATA, 0, 3, "wor"),
                new Frame(DATA, END_STREAM, 3, "ld"), new Frame(DATA, END_STREAM, 1, "lo"));
        check("interleaved streams come apart", "{3=world, 1=hello}", () -> demux(mixed).toString());
        check("stream 0 ignored, HEADERS can end a stream", "{5=}",
                () -> demux(List.of(new Frame(0x4, 0, 0, "settings"), new Frame(HEADERS, 0x4 | END_STREAM, 5, ""))).toString());
        check("unfinished stream not returned", "{9=ok}",
                () -> demux(List.of(new Frame(DATA, 0, 7, "partial"), new Frame(DATA, END_STREAM, 9, "ok"))).toString());
    }

    static String unsigned(byte[] b) {
        int[] u = new int[b.length];
        for (int i = 0; i < b.length; i++) u[i] = b[i] & 0xff;
        return Arrays.toString(u);
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
