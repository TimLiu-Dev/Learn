import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

// The protobuf wire format by hand: a tiny writer, a tiny reader, checked against protobuf.dev's examples.
public class Proto {
    static final int VARINT = 0, I64 = 1, LEN = 2, I32 = 5;

    static class Writer {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        Writer varint(long v) {                          // 7 bits per byte, low bits first, top bit = "more"
            while ((v & ~0x7FL) != 0) { out.write((int) ((v & 0x7F) | 0x80)); v >>>= 7; }
            out.write((int) v);
            return this;
        }
        Writer tag(int field, int wireType) { return varint((long) field << 3 | wireType); }
        Writer int32(int field, int v) { return tag(field, VARINT).varint(v); }            // negative: sign-extended to 64 bits
        Writer sint32(int field, int v) { return tag(field, VARINT).varint(Integer.toUnsignedLong((v << 1) ^ (v >> 31))); } // ZigZag
        Writer bytes(int field, byte[] b) { tag(field, LEN).varint(b.length); out.writeBytes(b); return this; }
        Writer string(int field, String s) { return bytes(field, s.getBytes(StandardCharsets.UTF_8)); }
        Writer packed(int field, int... vs) {
            Writer inner = new Writer();
            for (int v : vs) inner.varint(v);
            return bytes(field, inner.toBytes());
        }
        byte[] toBytes() { return out.toByteArray(); }
    }

    record Field(int number, int wireType, long varint, byte[] bytes) {}

    static List<Field> read(byte[] b) {                  // every record, known or not: the wire type says how to skip it
        List<Field> fields = new ArrayList<>();
        int[] pos = {0};
        while (pos[0] < b.length) {
            long tag = readVarint(b, pos);
            int number = (int) (tag >>> 3), wt = (int) (tag & 7);
            switch (wt) {
                case VARINT -> fields.add(new Field(number, wt, readVarint(b, pos), null));
                case LEN -> {
                    int n = (int) readVarint(b, pos);
                    fields.add(new Field(number, wt, 0, java.util.Arrays.copyOfRange(b, pos[0], pos[0] + n)));
                    pos[0] += n;
                }
                case I64, I32 -> {
                    int n = wt == I64 ? 8 : 4;
                    fields.add(new Field(number, wt, 0, java.util.Arrays.copyOfRange(b, pos[0], pos[0] + n)));
                    pos[0] += n;
                }
                default -> throw new IllegalArgumentException("unsupported wire type " + wt);
            }
        }
        return fields;
    }

    static long readVarint(byte[] b, int[] pos) {
        long result = 0;
        for (int shift = 0; ; shift += 7) {
            int x = b[pos[0]++] & 0xFF;
            result |= (long) (x & 0x7F) << shift;
            if ((x & 0x80) == 0) return result;
        }
    }

    static String hex(byte[] b) { return HexFormat.ofDelimiter(" ").formatHex(b); }

    static void show(String label, byte[] b, String docs) {
        System.out.printf("%-33s %-36s %s%n", label, hex(b), hex(b).replace(" ", "").equals(docs) ? "= protobuf.dev" : "DIFFERS from " + docs);
    }

    public static void main(String[] args) {
        show("Test1 { a: 150 }", new Writer().int32(1, 150).toBytes(), "089601");
        show("Test2 { b: \"testing\" }", new Writer().string(2, "testing").toBytes(), "120774657374696e67");
        show("Test3 { c: { a: 150 } }", new Writer().bytes(3, new Writer().int32(1, 150).toBytes()).toBytes(), "1a03089601");
        show("Test4 { d: \"hello\", e: [1,2,3] }", new Writer().string(4, "hello").packed(5, 1, 2, 3).toBytes(), "220568656c6c6f2a03010203");
        System.out.println("int32  -2 -> " + hex(new Writer().varint(-2).toBytes()));
        System.out.println("sint32 -2 -> " + hex(new Writer().sint32(1, -2).toBytes()) + "   (tag 08, then ZigZag(-2) = 3)");

        // A newer server added field 3. An older reader that only knows fields 1 and 2 still parses it.
        byte[] fromNewServer = new Writer().int32(1, 7).string(2, "Dune").int32(3, 1965).toBytes();
        System.out.println("v2 bytes: " + hex(fromNewServer));
        for (Field f : read(fromNewServer)) {
            String known = switch (f.number()) {
                case 1 -> "id = " + f.varint();
                case 2 -> "title = " + new String(f.bytes(), StandardCharsets.UTF_8);
                default -> "unknown field " + f.number() + " (wire type " + f.wireType() + "), kept, value " + f.varint();
            };
            System.out.println("  v1 reader: " + known);
        }
    }
}
