import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

// Schema evolution, three ways. Book v1 { uint32 id = 1; string title = 2; }
public class Ex1 {
    static void varint(ByteArrayOutputStream out, long v) {
        while ((v & ~0x7FL) != 0) { out.write((int) ((v & 0x7F) | 0x80)); v >>>= 7; }
        out.write((int) v);
    }
    static void uint(ByteArrayOutputStream out, int field, long v) { varint(out, (long) field << 3); varint(out, v); }
    static void string(ByteArrayOutputStream out, int field, String s) {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        varint(out, (long) field << 3 | 2); varint(out, b.length); out.writeBytes(b);
    }

    // A v1 reader: field 1 is the id, field 2 is the title, anything else is skipped.
    static Map<String, Object> readV1(byte[] b) {
        Map<String, Object> book = new LinkedHashMap<>();
        book.put("id", 0L);                                       // proto3 defaults: 0 and ""
        book.put("title", "");
        int[] pos = {0};
        while (pos[0] < b.length) {
            long tag = readVarint(b, pos);
            int field = (int) (tag >>> 3), wt = (int) (tag & 7);
            if (wt == 0) { long v = readVarint(b, pos); if (field == 1) book.put("id", v); }
            else if (wt == 2) {
                int n = (int) readVarint(b, pos);
                String s = new String(b, pos[0], n, StandardCharsets.UTF_8);
                pos[0] += n;
                if (field == 2) book.put("title", s);
            }
        }
        return book;
    }

    static long readVarint(byte[] b, int[] pos) {
        long result = 0;
        for (int shift = 0; ; shift += 7) {
            int x = b[pos[0]++] & 0xFF;
            result |= (long) (x & 0x7F) << shift;
            if ((x & 0x80) == 0) return result;
        }
    }

    public static void main(String[] args) {
        ByteArrayOutputStream v0 = new ByteArrayOutputStream();          // an old writer that never set the title
        uint(v0, 1, 7);
        System.out.println("field missing     -> " + readV1(v0.toByteArray()));

        ByteArrayOutputStream v2 = new ByteArrayOutputStream();          // v2 added uint32 year = 3
        uint(v2, 1, 7); string(v2, 2, "Dune"); uint(v2, 3, 1965);
        System.out.println("field added (3)   -> " + readV1(v2.toByteArray()));

        ByteArrayOutputStream v3 = new ByteArrayOutputStream();          // v3 deleted title and REUSED 2 for string isbn
        uint(v3, 1, 7); string(v3, 2, "978-0441013593");
        System.out.println("number 2 reused   -> " + readV1(v3.toByteArray()));
    }
}
