import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.zip.GZIPOutputStream;

public class TinyZip {
    // ---------- Huffman stage (Part 2) ----------
    record Node(long weight, int order, int symbol, Node left, Node right) {}

    static int[] codeLengths(long[] freq) {
        PriorityQueue<Node> heap = new PriorityQueue<>(Comparator.comparingLong(Node::weight).thenComparingInt(Node::order));
        for (int s = 0; s < freq.length; s++) if (freq[s] > 0) heap.add(new Node(freq[s], s, s, null, null));
        int[] lengths = new int[freq.length];
        if (heap.size() == 1) { lengths[heap.poll().symbol()] = 1; return lengths; }
        int next = freq.length;
        while (heap.size() > 1) { Node a = heap.poll(), b = heap.poll(); heap.add(new Node(a.weight() + b.weight(), next++, -1, a, b)); }
        walk(heap.poll(), 0, lengths);
        return lengths;
    }

    static void walk(Node n, int depth, int[] lengths) {
        if (n == null) return;
        if (n.symbol() >= 0) lengths[n.symbol()] = depth;
        walk(n.left(), depth + 1, lengths);
        walk(n.right(), depth + 1, lengths);
    }

    static int[] canonicalCodes(int[] lengths) {
        int maxLen = Arrays.stream(lengths).max().orElse(0);
        if (maxLen > 31) throw new IllegalArgumentException("code length " + maxLen + " does not fit an int; DEFLATE caps lengths at 15");
        int[] blCount = new int[maxLen + 1];
        for (int len : lengths) if (len > 0) blCount[len]++;
        int[] nextCode = new int[maxLen + 1];
        int code = 0;
        for (int bits = 1; bits <= maxLen; bits++) { code = (code + blCount[bits - 1]) << 1; nextCode[bits] = code; }
        int[] codes = new int[lengths.length];
        for (int n = 0; n < lengths.length; n++) if (lengths[n] != 0) codes[n] = nextCode[lengths[n]]++;
        return codes;
    }

    static class BitWriter {
        private final ByteArrayOutputStream out;
        private int cur = 0, used = 0;
        BitWriter(ByteArrayOutputStream out) { this.out = out; }
        void write(int code, int len) {
            for (int i = len - 1; i >= 0; i--) {
                cur = (cur << 1) | ((code >>> i) & 1);
                if (++used == 8) { out.write(cur); cur = 0; used = 0; }
            }
        }
        void flush() { if (used > 0) { out.write(cur << (8 - used)); cur = 0; used = 0; } }
    }

    static class BitReader {
        private final byte[] bytes;
        private int pos;   // counts bits
        BitReader(byte[] bytes, int pos) { this.bytes = bytes; this.pos = pos; }
        int readBit() { int bit = (bytes[pos / 8] >>> (7 - pos % 8)) & 1; pos++; return bit; }
    }

    // ---------- LZ77 stage (Part 3), serialised LZSS-style ----------
    static final int WINDOW = 32768, MIN_LEN = 3, MAX_LEN = 258, CHAIN = 64;

    static int key(byte[] d, int i) { return ((d[i] & 0xFF) << 16) | ((d[i + 1] & 0xFF) << 8) | (d[i + 2] & 0xFF); }

    static void remember(Map<Integer, List<Integer>> chains, byte[] data, int i) {
        if (i + MIN_LEN <= data.length) chains.computeIfAbsent(key(data, i), k -> new ArrayList<>()).add(i);
    }

    // One flag byte per 8 tokens (bit set = match). Literal: 1 byte. Match: len-3 (1 byte), dist-1 (2 bytes).
    static byte[] lzEncode(byte[] data) {
        Map<Integer, List<Integer>> chains = new HashMap<>();
        ByteArrayOutputStream out = new ByteArrayOutputStream(), group = new ByteArrayOutputStream();
        int flags = 0, count = 0, i = 0;
        while (i < data.length) {
            int bestLen = 0, bestDist = 0;
            List<Integer> cands = i + MIN_LEN <= data.length ? chains.get(key(data, i)) : null;
            if (cands != null) for (int k = cands.size() - 1; k >= Math.max(0, cands.size() - CHAIN); k--) {
                int p = cands.get(k);
                if (i - p > WINDOW) break;
                int len = 0;
                while (len < MAX_LEN && i + len < data.length && data[p + len] == data[i + len]) len++;
                if (len > bestLen) { bestLen = len; bestDist = i - p; }
            }
            if (bestLen >= MIN_LEN) {
                flags |= 1 << count;
                group.write(bestLen - MIN_LEN); group.write((bestDist - 1) >>> 8); group.write((bestDist - 1) & 0xFF);
                for (int j = 0; j < bestLen; j++) remember(chains, data, i + j);
                i += bestLen;
            } else {
                group.write(data[i]); remember(chains, data, i); i++;
            }
            if (++count == 8) { out.write(flags); out.writeBytes(group.toByteArray()); group.reset(); flags = 0; count = 0; }
        }
        if (count > 0) { out.write(flags); out.writeBytes(group.toByteArray()); }
        return out.toByteArray();
    }

    static byte[] lzDecode(byte[] enc, int size) {
        byte[] out = new byte[size];
        int o = 0, p = 0;
        while (o < size) {
            int flags = enc[p++];
            for (int bit = 0; bit < 8 && o < size; bit++) {
                if ((flags & (1 << bit)) != 0) {
                    int len = (enc[p] & 0xFF) + MIN_LEN;
                    int dist = (((enc[p + 1] & 0xFF) << 8) | (enc[p + 2] & 0xFF)) + 1;
                    p += 3;
                    for (int j = 0; j < len; j++) { out[o] = out[o - dist]; o++; }   // byte by byte: matches may overlap
                } else out[o++] = enc[p++];
            }
        }
        return out;
    }

    // ---------- the container ----------
    // "TZ", mode (0 = Huffman, 1 = LZ77 + Huffman), original size, Huffman input size, 256 code lengths, bits.
    static byte[] compress(byte[] data, boolean lz77) throws IOException {
        byte[] stage = lz77 ? lzEncode(data) : data;
        long[] freq = new long[256];
        for (byte b : stage) freq[b & 0xFF]++;
        int[] lengths = codeLengths(freq);
        int[] codes = canonicalCodes(lengths);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream head = new DataOutputStream(bytes);
        head.writeBytes("TZ"); head.writeByte(lz77 ? 1 : 0); head.writeInt(data.length); head.writeInt(stage.length);
        for (int len : lengths) head.writeByte(len);
        head.flush();
        BitWriter w = new BitWriter(bytes);
        for (byte b : stage) { int s = b & 0xFF; w.write(codes[s], lengths[s]); }
        w.flush();
        return bytes.toByteArray();
    }

    record Key(int len, int code) {}

    static byte[] decompress(byte[] packed) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(packed));
        if (in.readByte() != 'T' || in.readByte() != 'Z') throw new IllegalStateException("not a TinyZip file");
        boolean lz77 = in.readByte() == 1;
        int size = in.readInt(), stageSize = in.readInt();
        int[] lengths = new int[256];
        for (int s = 0; s < 256; s++) lengths[s] = in.readUnsignedByte();
        int[] codes = canonicalCodes(lengths);
        Map<Key, Integer> table = new HashMap<>();
        for (int s = 0; s < 256; s++) if (lengths[s] > 0) table.put(new Key(lengths[s], codes[s]), s);
        BitReader r = new BitReader(packed, (packed.length - in.available()) * 8);
        byte[] stage = new byte[stageSize];
        for (int i = 0; i < stageSize; i++) {
            int code = 0, len = 0;
            while (true) {
                code = (code << 1) | r.readBit(); len++;
                Integer s = table.get(new Key(len, code));
                if (s != null) { stage[i] = (byte) (int) s; break; }
            }
        }
        return lz77 ? lzDecode(stage, size) : stage;
    }

    // ---------- property tests and the size report ----------
    static byte[] randomInput(Random rnd) {
        int[] alphabets = {1, 2, 4, 16, 256};
        int alphabet = alphabets[rnd.nextInt(alphabets.length)];
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int size = rnd.nextInt(3000);
        while (out.size() < size) {
            byte[] sofar = out.toByteArray();
            if (sofar.length > 4 && rnd.nextBoolean()) {             // repeat an earlier slice, so LZ77 has work
                int from = rnd.nextInt(sofar.length), len = 1 + rnd.nextInt(299);
                for (int k = 0; k < len; k++) out.write(sofar[from + k % (sofar.length - from)]);
            } else out.write(rnd.nextInt(alphabet));
        }
        return out.toByteArray();
    }

    static boolean roundTrips(byte[] data, boolean lz) {
        try { return Arrays.equals(decompress(compress(data, lz)), data); }
        catch (Exception e) { return false; }
    }

    public static void main(String[] args) throws IOException {
        List<byte[]> cases = new ArrayList<>();
        byte[] all = new byte[256];
        for (int i = 0; i < 256; i++) all[i] = (byte) i;
        cases.addAll(List.of(new byte[0], new byte[] {7}, new byte[1000], all, "ab".repeat(500).getBytes()));
        Random rnd = new Random(2026);
        for (int i = 0; i < 500; i++) cases.add(randomInput(rnd));
        int failures = 0;
        for (byte[] data : cases) for (boolean lz : new boolean[] {false, true}) {
            if (!roundTrips(data, lz) && failures++ == 0) System.out.println("first failure: " + data.length + " bytes, lz77=" + lz);
        }
        System.out.println("round trips: " + cases.size() * 2 + " checked, " + failures + " failed");

        List<String> paths = args.length == 0 ? List.of("rfc1951.txt", "/usr/share/dict/words") : List.of(args);
        List<String> names = new ArrayList<>();
        List<byte[]> files = new ArrayList<>();
        for (String p : paths) { names.add(Path.of(p).getFileName().toString()); files.add(Files.readAllBytes(Path.of(p))); }
        byte[] random = new byte[100_000];
        new Random(1).nextBytes(random);
        names.add("random 100 KB"); files.add(random);
        System.out.printf("%-14s %9s %9s %9s %9s%n", "input", "bytes", "huffman", "lz+huff", "gzip");
        for (int i = 0; i < files.size(); i++) {
            byte[] data = files.get(i);
            ByteArrayOutputStream gz = new ByteArrayOutputStream();
            try (GZIPOutputStream out = new GZIPOutputStream(gz)) { out.write(data); }
            System.out.printf("%-14s %9d %9d %9d %9d%n", names.get(i), data.length,
                compress(data, false).length, compress(data, true).length, gz.size());
        }
    }
}
