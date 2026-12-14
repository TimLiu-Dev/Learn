import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.zip.Deflater;

public class Entropy {
    // Shannon entropy of the byte distribution, in bits per byte (order 0: each byte on its own).
    static double entropy(byte[] data) {
        if (data.length == 0) return 0.0;
        int[] counts = new int[256];
        for (byte b : data) counts[b & 0xFF]++;
        double h = 0.0;
        for (int c : counts) {
            if (c == 0) continue;
            double p = (double) c / data.length;
            h -= p * Math.log(p) / Math.log(2);   // Java has no Math.log2 (L48)
        }
        return h;
    }

    // The real thing, for comparison: zlib's DEFLATE at its best level, no header.
    static int deflatedSize(byte[] data) {
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION, true);
        d.setInput(data);
        d.finish();
        byte[] buf = new byte[data.length + 1024];
        int total = 0;
        while (!d.finished()) total += d.deflate(buf);
        d.end();
        return total;
    }

    public static void main(String[] args) throws Exception {
        byte[] text = Files.readAllBytes(Path.of(args.length > 0 ? args[0] : "rfc1951.txt"));
        byte[] random = new byte[text.length];
        new Random(42).nextBytes(random);
        String[] names = {"64 x 'a'", "'ab' x 32", "rfc1951.txt", "random bytes"};
        byte[][] inputs = {"a".repeat(64).getBytes(), "ab".repeat(32).getBytes(), text, random};
        System.out.printf("%-13s %6s %9s %10s %8s%n", "input", "bytes", "H bits/B", "H*n/8 (B)", "deflate");
        for (int i = 0; i < inputs.length; i++) {
            double h = entropy(inputs[i]);
            System.out.printf("%-13s %6d %9.3f %10.0f %8d%n",
                names[i], inputs[i].length, h, h * inputs[i].length / 8, deflatedSize(inputs[i]));
        }
    }
}
