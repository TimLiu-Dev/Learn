import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Lz77 {
    sealed interface Token permits Lit, Match {}
    record Lit(byte b) implements Token { public String toString() { return String.valueOf((char) (b & 0xFF)); } }
    record Match(int len, int dist) implements Token { public String toString() { return "(" + len + "," + dist + ")"; } }

    static final int WINDOW = 32768;   // DEFLATE's limits (RFC 1951 §2): distances up to 32K,
    static final int MIN_LEN = 3;      // lengths 3..258
    static final int MAX_LEN = 258;
    static final int CHAIN = 64;       // how many earlier positions we try per step

    static int key(byte[] d, int i) { return ((d[i] & 0xFF) << 16) | ((d[i + 1] & 0xFF) << 8) | (d[i + 2] & 0xFF); }

    static void remember(Map<Integer, List<Integer>> chains, byte[] data, int i) {
        if (i + MIN_LEN <= data.length) chains.computeIfAbsent(key(data, i), k -> new ArrayList<>()).add(i);
    }

    // Greedy LZ77 with hash chains, the way RFC 1951 §4 describes zlib: positions indexed by their next 3 bytes.
    static List<Token> compress(byte[] data) {
        Map<Integer, List<Integer>> chains = new HashMap<>();
        List<Token> out = new ArrayList<>();
        int i = 0;
        while (i < data.length) {
            int bestLen = 0, bestDist = 0;
            List<Integer> candidates = i + MIN_LEN <= data.length ? chains.get(key(data, i)) : null;
            if (candidates != null) {
                for (int k = candidates.size() - 1; k >= Math.max(0, candidates.size() - CHAIN); k--) {   // newest first
                    int p = candidates.get(k);
                    if (i - p > WINDOW) break;
                    int len = 0;
                    while (len < MAX_LEN && i + len < data.length && data[p + len] == data[i + len]) len++;
                    if (len > bestLen) { bestLen = len; bestDist = i - p; }
                }
            }
            if (bestLen >= MIN_LEN) {
                out.add(new Match(bestLen, bestDist));
                for (int j = 0; j < bestLen; j++) remember(chains, data, i + j);
                i += bestLen;
            } else {
                out.add(new Lit(data[i]));
                remember(chains, data, i);
                i++;
            }
        }
        return out;
    }

    // Copy byte by byte: a match may overlap the bytes it is producing (RFC 1951 §3.2.3).
    static byte[] decompress(List<Token> tokens) {
        List<Byte> out = new ArrayList<>();
        for (Token t : tokens) {
            switch (t) {
                case Lit l -> out.add(l.b());
                case Match m -> { for (int j = 0; j < m.len(); j++) out.add(out.get(out.size() - m.dist())); }
            }
        }
        byte[] result = new byte[out.size()];
        for (int j = 0; j < result.length; j++) result[j] = out.get(j);
        return result;
    }

    public static void main(String[] args) throws Exception {
        System.out.println(compress("abcabcabcabcX".getBytes()));
        System.out.println(new String(decompress(List.of(new Lit((byte) 'X'), new Lit((byte) 'Y'), new Match(5, 2)))));

        byte[] text = Files.readAllBytes(Path.of(args.length > 0 ? args[0] : "rfc1951.txt"));
        long start = System.nanoTime();
        List<Token> tokens = compress(text);
        long ms = (System.nanoTime() - start) / 1_000_000;
        int matches = 0, covered = 0;
        for (Token t : tokens) if (t instanceof Match m) { matches++; covered += m.len(); }
        System.out.printf("rfc1951.txt: %d bytes -> %d tokens (%d literals, %d matches, avg length %.1f) in %d ms%n",
            text.length, tokens.size(), tokens.size() - matches, matches, (double) covered / matches, ms);
        System.out.printf("bytes covered by matches: %.1f%%%n", 100.0 * covered / text.length);
        System.out.println("round trip ok: " + Arrays.equals(decompress(tokens), text));
    }
}
