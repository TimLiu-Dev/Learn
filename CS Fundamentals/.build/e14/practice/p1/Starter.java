import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class Practice {
    static int zigzag(int n) {
        throw new UnsupportedOperationException("TODO: (n << 1) ^ (n >> 31)");
    }

    static int unzigzag(int z) {
        throw new UnsupportedOperationException("TODO: shift right without sign extension, then flip if the low bit was 1");
    }

    static byte[] varint(long v) {
        throw new UnsupportedOperationException("TODO: 7 bits per byte, low bits first, 0x80 on every byte but the last");
    }

    static List<String> records(byte[] b) {
        throw new UnsupportedOperationException("TODO: read tag varints; skip VARINT, I64 (8), LEN (length + bytes), I32 (4)");
    }

    // CHECKS
    public static void main(String[] args) throws Exception {
        check("zigzag interleaves", "[0, 1, 2, 3, 4]", () -> Arrays.toString(new int[]{zigzag(0), zigzag(-1), zigzag(1), zigzag(-2), zigzag(2)}));
        check("zigzag of MIN_VALUE", -1, () -> zigzag(Integer.MIN_VALUE));
        check("round trips", true, () -> { for (int n : new int[]{0, 1, -1, 150, -500, Integer.MAX_VALUE, Integer.MIN_VALUE}) if (unzigzag(zigzag(n)) != n) return false; return true; });
        check("varint 0", "[0]", () -> Arrays.toString(varint(0)));
        check("varint 150", "[-106, 1]", () -> Arrays.toString(varint(150)));
        check("varint 300", "[-84, 2]", () -> Arrays.toString(varint(300)));
        byte[] msg = bytes(0x08, 0x96, 0x01, 0x12, 0x02, 0x68, 0x69, 0x1d, 1, 2, 3, 4, 0x21, 1, 2, 3, 4, 5, 6, 7, 8, 0x28, 0x01);
        check("records skips payloads", List.of("1:VARINT", "2:LEN", "3:I32", "4:I64", "5:VARINT"), () -> records(msg));
        check("two-byte tag", List.of("16:LEN"), () -> records(bytes(0x82, 0x01, 0x01, 0x41)));
    }

    static byte[] bytes(int... xs) {
        byte[] b = new byte[xs.length];
        for (int i = 0; i < xs.length; i++) b[i] = (byte) xs[i];
        return b;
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
