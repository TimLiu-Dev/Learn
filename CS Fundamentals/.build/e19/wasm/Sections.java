import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Sections {
    static final List<String> NAMES = List.of("custom", "type", "import", "function", "table", "memory", "global",
                                              "export", "start", "element", "code", "data", "data count", "tag");
    static byte[] bytes;
    static int pos;

    static int u8() { return bytes[pos++] & 0xff; }           // Java bytes are signed

    /** Unsigned LEB128: 7 bits per byte, low bits first; a set top bit means "more follows". */
    static long leb() {
        long result = 0;
        int shift = 0;
        while (true) {
            int b = u8();
            result |= (long) (b & 0x7f) << shift;
            if ((b & 0x80) == 0) return result;
            shift += 7;
        }
    }

    public static void main(String[] args) throws Exception {
        bytes = Files.readAllBytes(Path.of(args[0]));
        if (u8() != 0x00 || u8() != 0x61 || u8() != 0x73 || u8() != 0x6d) throw new IllegalStateException("not a wasm module");
        int version = u8(); pos += 3;
        System.out.println(Path.of(args[0]).getFileName() + ": version " + version);
        while (pos < bytes.length) {
            int id = u8();
            long size = leb();
            int start = pos;
            String count = (id >= 1 && id <= 13 && id != 8 && id != 12) ? String.valueOf(leb()) : "-";
            System.out.printf("  %-10s %9d bytes  %6s items%n", NAMES.get(id), size, count);
            pos = start + (int) size;
        }
    }
}
