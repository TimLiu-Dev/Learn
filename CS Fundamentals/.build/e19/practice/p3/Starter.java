import java.util.*;

public class Practice {
    /** Unsigned LEB128 bytes for n >= 0, each in 0..255. */
    static List<Integer> encode(long n) {
        throw new UnsupportedOperationException("TODO: 7 bits at a time, low first; 0x80 on all but the last");
    }

    /** Reads one number at start. Returns {value, index just after its last byte}. */
    static long[] decode(List<Integer> bytes, int start) {
        throw new UnsupportedOperationException("TODO: accumulate 7 bits per byte until the top bit is clear");
    }

    // CHECKS
    public static void main(String[] args) {
        check("0 is one byte", List.of(0), () -> encode(0));
        check("127 is one byte", List.of(0x7f), () -> encode(127));
        check("128 needs two", List.of(0x80, 0x01), () -> encode(128));
        check("624485", List.of(0xE5, 0x8E, 0x26), () -> encode(624485));
        check("decode a section size", List.of(85062L, 4L), () -> {
            List<Integer> bytes = new ArrayList<>(List.of(10));
            bytes.addAll(encode(85062)); bytes.add(0x99);
            return List.of(decode(bytes, 1)[0], decode(bytes, 1)[1]);
        });
        for (long n : new long[] {0, 1, 63, 64, 127, 128, 16383, 16384, 1L << 35, Long.MAX_VALUE}) {
            check("round trip " + n, List.of(n, (long) encode(n).size()), () -> {
                long[] r = decode(encode(n), 0);
                return List.of(r[0], r[1]);
            });
        }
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
