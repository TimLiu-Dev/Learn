import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class Practice {
    static class Memory {
        final byte[] bytes;
        Memory(int size) { bytes = new byte[size]; }

        // Given: writes the UTF-8 bytes of s, then a terminating 0, as C's "string literal" does
        void putString(int addr, String s) {
            byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
            System.arraycopy(utf8, 0, bytes, addr, utf8.length);
            bytes[addr + utf8.length] = 0;
        }

        // Given: little-endian, least significant byte at the lowest address
        void putInt(int addr, int v) {
            for (int i = 0; i < 4; i++) bytes[addr + i] = (byte) (v >>> (8 * i));
        }

        int elementAddress(int base, int index, int elemSize) { return base + index * elemSize; }

        int readInt(int addr) {
            int v = 0;
            for (int i = 0; i < 4; i++) v |= (bytes[addr + i] & 0xFF) << (8 * i);   // & 0xFF: bytes are signed
            return v;
        }

        int strlen(int addr) {
            int n = 0;
            while (bytes[addr + n] != 0) n++;          // no terminator? the array throws; C keeps reading
            return n;
        }

        String readString(int addr) { return new String(bytes, addr, strlen(addr), StandardCharsets.UTF_8); }
    }

    // CHECKS
    public static void main(String[] args) {
        check("&ints[3] from address 100", 112, () -> new Memory(8).elementAddress(100, 3, 4));
        check("&longs[2] from address 0", 16, () -> new Memory(8).elementAddress(0, 2, 8));
        check("ints 10, 200, -2 read back", "10 200 -2", () -> {
            var m = new Memory(64);
            int[] v = {10, 200, -2};
            for (int i = 0; i < 3; i++) m.putInt(m.elementAddress(16, i, 4), v[i]);
            return m.readInt(16) + " " + m.readInt(20) + " " + m.readInt(24);
        });
        check("strlen(\"naïve\") counts bytes", 6, () -> { var m = new Memory(16); m.putString(0, "naïve"); return m.strlen(0); });
        check("a missing terminator runs into the next string", "cat!dog", () -> {
            var m = new Memory(16); m.putString(0, "cat"); m.putString(4, "dog"); m.bytes[3] = '!';
            return m.readString(0);
        });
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
