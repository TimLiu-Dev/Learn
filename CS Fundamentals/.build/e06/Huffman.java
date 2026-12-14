import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

public class Huffman {
    // A Huffman tree node. Leaves carry a symbol (0..255); `order` breaks weight ties the same way every run.
    record Node(long weight, int order, int symbol, Node left, Node right) {}

    // Greedy (L49): repeatedly merge the two lightest trees, using L20's min-heap.
    static int[] codeLengths(long[] freq) {
        PriorityQueue<Node> heap = new PriorityQueue<>(
            Comparator.comparingLong(Node::weight).thenComparingInt(Node::order));
        for (int s = 0; s < freq.length; s++) if (freq[s] > 0) heap.add(new Node(freq[s], s, s, null, null));
        int[] lengths = new int[freq.length];
        if (heap.size() == 1) { lengths[heap.poll().symbol()] = 1; return lengths; }   // one symbol still needs 1 bit
        int next = freq.length;
        while (heap.size() > 1) {
            Node a = heap.poll(), b = heap.poll();
            heap.add(new Node(a.weight() + b.weight(), next++, -1, a, b));
        }
        walk(heap.poll(), 0, lengths);
        return lengths;
    }

    static void walk(Node n, int depth, int[] lengths) {
        if (n == null) return;
        if (n.symbol() >= 0) lengths[n.symbol()] = depth;
        walk(n.left(), depth + 1, lengths);
        walk(n.right(), depth + 1, lengths);
    }

    // RFC 1951 §3.2.2: the code lengths alone determine every code.
    static int[] canonicalCodes(int[] lengths) {
        int maxLen = Arrays.stream(lengths).max().orElse(0);
        int[] blCount = new int[maxLen + 1];
        for (int len : lengths) if (len > 0) blCount[len]++;
        int[] nextCode = new int[maxLen + 1];
        int code = 0;
        for (int bits = 1; bits <= maxLen; bits++) {
            code = (code + blCount[bits - 1]) << 1;
            nextCode[bits] = code;
        }
        int[] codes = new int[lengths.length];
        for (int n = 0; n < lengths.length; n++) if (lengths[n] != 0) codes[n] = nextCode[lengths[n]]++;
        return codes;
    }

    // Writes bits most-significant first and pads the last byte with zeros.
    static class BitWriter {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private int cur = 0, used = 0;
        void write(int code, int len) {
            for (int i = len - 1; i >= 0; i--) {
                cur = (cur << 1) | ((code >>> i) & 1);
                if (++used == 8) { out.write(cur); cur = 0; used = 0; }
            }
        }
        byte[] toByteArray() {
            if (used > 0) { out.write(cur << (8 - used)); cur = 0; used = 0; }
            return out.toByteArray();
        }
    }

    static class BitReader {
        private final byte[] bytes;
        private int pos = 0;   // bit position
        BitReader(byte[] bytes) { this.bytes = bytes; }
        int readBit() { int bit = (bytes[pos / 8] >>> (7 - pos % 8)) & 1; pos++; return bit; }
    }

    static byte[] encode(byte[] data, int[] lengths) {
        int[] codes = canonicalCodes(lengths);
        BitWriter w = new BitWriter();
        for (byte b : data) { int s = b & 0xFF; w.write(codes[s], lengths[s]); }
        return w.toByteArray();
    }

    record Key(int len, int code) {}

    // Read one bit at a time until (length, code) names a symbol. Prefix-free, so the first hit is the answer.
    static byte[] decode(byte[] bits, int[] lengths, int count) {
        int[] codes = canonicalCodes(lengths);
        Map<Key, Integer> table = new HashMap<>();
        for (int s = 0; s < lengths.length; s++) if (lengths[s] > 0) table.put(new Key(lengths[s], codes[s]), s);
        BitReader r = new BitReader(bits);
        byte[] out = new byte[count];
        for (int i = 0; i < count; i++) {
            int code = 0, len = 0;
            while (true) {
                code = (code << 1) | r.readBit(); len++;
                Integer s = table.get(new Key(len, code));
                if (s != null) { out[i] = (byte) (int) s; break; }
            }
        }
        return out;
    }

    static String bitString(int code, int len) {
        String s = Integer.toBinaryString(code);
        return "0".repeat(len - s.length()) + s;
    }

    public static void main(String[] args) throws Exception {
        // The worked example from RFC 1951 §3.2.2: lengths (3, 3, 3, 3, 3, 2, 4, 4) for A..H.
        int[] rfc = {3, 3, 3, 3, 3, 2, 4, 4};
        int[] rc = canonicalCodes(rfc);
        StringBuilder sb = new StringBuilder("RFC example:");
        for (int i = 0; i < rfc.length; i++) sb.append(" ").append((char) ('A' + i)).append("=").append(bitString(rc[i], rfc[i]));
        System.out.println(sb);

        byte[] word = "abracadabra".getBytes();
        long[] freq = new long[256];
        for (byte b : word) freq[b]++;
        int[] lens = codeLengths(freq);
        int[] codes = canonicalCodes(lens);
        sb = new StringBuilder("abracadabra:");
        for (char c : "abcdr".toCharArray()) sb.append(" ").append(c).append("=").append(bitString(codes[c], lens[c]));
        System.out.println(sb);

        byte[] text = Files.readAllBytes(Path.of(args.length > 0 ? args[0] : "rfc1951.txt"));
        long[] tf = new long[256];
        for (byte b : text) tf[b & 0xFF]++;
        int[] tl = codeLengths(tf);
        byte[] packed = encode(text, tl);
        double h = 0;
        long bits = 0;
        for (int s = 0; s < 256; s++) {
            if (tf[s] == 0) continue;
            double p = (double) tf[s] / text.length;
            h -= p * Math.log(p) / Math.log(2);
            bits += tf[s] * tl[s];
        }
        System.out.printf("rfc1951.txt: %d bytes -> %d bytes, entropy %.3f, Huffman %.3f bits/byte, longest code %d%n",
            text.length, packed.length, h, (double) bits / text.length, Arrays.stream(tl).max().getAsInt());
        System.out.println("round trip ok: " + Arrays.equals(decode(packed, tl, text.length), text));
    }
}
