import java.util.*;

public class Practice {
    /** Unsigned LEB128 bytes for n >= 0, each in 0..255. */
    static List<Integer> encode(long n) {
        if (n < 0) throw new IllegalArgumentException("unsigned only: " + n);
        List<Integer> out = new ArrayList<>();
        long rest = n;
        do {
            int low7 = (int) (rest & 0x7f);
            rest >>>= 7;
            out.add(rest != 0 ? low7 | 0x80 : low7);    // more to come? set the top bit
        } while (rest != 0);
        return out;
    }

    /** Reads one number at start. Returns {value, index just after its last byte}. */
    static long[] decode(List<Integer> bytes, int start) {
        long result = 0;
        int shift = 0, i = start;
        while (true) {
            int b = bytes.get(i++);
            result |= (long) (b & 0x7f) << shift;
            if ((b & 0x80) == 0) return new long[] {result, i};
            shift += 7;
        }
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
