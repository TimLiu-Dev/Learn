import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.GZIPOutputStream;
import java.util.zip.Inflater;

public class RealDeflate {
    static byte[] deflate(byte[] data, int level, int strategy) {
        Deflater d = new Deflater(level, true);   // nowrap = raw DEFLATE, no zlib header
        d.setStrategy(strategy);
        d.setInput(data);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();                                  // frees zlib's native memory
        return out.toByteArray();
    }

    static byte[] inflate(byte[] packed, int size) throws DataFormatException {
        Inflater inf = new Inflater(true);
        inf.setInput(packed);
        byte[] out = new byte[size];
        int n = 0;
        while (n < size) n += inf.inflate(out, n, size - n);
        inf.end();
        return out;
    }

    public static void main(String[] args) throws Exception {
        byte[] text = Files.readAllBytes(Path.of(args.length > 0 ? args[0] : "rfc1951.txt"));
        System.out.println("rfc1951.txt: " + text.length + " bytes");
        System.out.println("  Huffman only (no LZ77):  "
            + deflate(text, Deflater.DEFAULT_COMPRESSION, Deflater.HUFFMAN_ONLY).length);
        for (int level : new int[] {Deflater.BEST_SPEED, 6, Deflater.BEST_COMPRESSION}) {
            byte[] packed = deflate(text, level, Deflater.DEFAULT_STRATEGY);
            System.out.println("  LZ77 + Huffman, level " + level + ": " + packed.length
                + "  round trip " + Arrays.equals(inflate(packed, text.length), text));
        }
        ByteArrayOutputStream gz = new ByteArrayOutputStream();
        try (GZIPOutputStream out = new GZIPOutputStream(gz)) { out.write(text); }
        System.out.println("  gzip file (DEFLATE + 18-byte header/trailer): " + gz.size());
    }
}
