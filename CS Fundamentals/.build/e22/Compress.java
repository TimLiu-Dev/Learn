import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Compress {
    // VByte, as Lucene's DataOutput.writeVInt: 7 bits per byte, low bits first, high bit = "more follows".
    static void writeVInt(ByteArrayOutputStream out, int v) {
        while ((v & ~0x7F) != 0) { out.write((v & 0x7F) | 0x80); v >>>= 7; }
        out.write(v);
    }

    static final class Reader {
        private final byte[] bytes;
        int at = 0;
        Reader(byte[] bytes) { this.bytes = bytes; }
        int readVInt() {
            int shift = 0, result = 0;
            while (true) {
                int b = bytes[at++];
                result |= (b & 0x7F) << shift;
                if ((b & 0x80) == 0) return result;
                shift += 7;
            }
        }
    }

    record Posting(int doc, List<Integer> positions) {}

    public static void main(String[] args) throws Exception {
        for (int v : List.of(5, 127, 128, 300, 16384)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            writeVInt(out, v);
            StringJoiner hex = new StringJoiner(" ");
            for (byte b : out.toByteArray()) hex.add(String.format("%02x", b));
            System.out.printf("vint %5d -> %s%n", v, hex);
        }

        // Positional postings for the fables: term -> list of (doc, positions), docs ascending.
        List<Path> files;
        try (Stream<Path> s = Files.list(Path.of(args.length > 0 ? args[0] : "../../projects/m2/corpus"))) {
            files = s.filter(p -> p.toString().endsWith(".txt")).sorted().toList();
        }
        TreeMap<String, List<Posting>> index = new TreeMap<>();
        for (int doc = 0; doc < files.size(); doc++) {
            for (Analyzer.Token t : Analyzer.analyze(Files.readString(files.get(doc)))) {
                List<Posting> list = index.computeIfAbsent(t.term(), k -> new ArrayList<>());
                if (list.isEmpty() || list.get(list.size() - 1).doc() != doc) list.add(new Posting(doc, new ArrayList<>()));
                list.get(list.size() - 1).positions().add(t.pos());
            }
        }
        System.out.println("wolf: " + index.get("wolf").stream().limit(4)
            .map(p -> p.doc() + "" + p.positions()).collect(Collectors.joining(", ")) + " ...");

        // Fixed width: every number is a 4-byte int. Compressed: gaps between neighbours, as VInts.
        long fixed = 0;
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        ByteArrayOutputStream noGaps = new ByteArrayOutputStream();     // VInts of the raw numbers, for comparison
        for (List<Posting> list : index.values()) {
            writeVInt(packed, list.size()); writeVInt(noGaps, list.size()); fixed += 4;
            int lastDoc = 0;
            for (Posting p : list) {
                writeVInt(packed, p.doc() - lastDoc); lastDoc = p.doc();      // doc gap, not doc id
                writeVInt(packed, p.positions().size());
                int lastPos = 0;
                for (int pos : p.positions()) { writeVInt(packed, pos - lastPos); lastPos = pos; }   // position gaps
                writeVInt(noGaps, p.doc()); writeVInt(noGaps, p.positions().size());
                for (int pos : p.positions()) writeVInt(noGaps, pos);
                fixed += 4L * (2 + p.positions().size());
            }
        }
        byte[] bytes = packed.toByteArray();
        System.out.printf(Locale.ROOT, "%d terms: fixed-width %d bytes, vint %d, delta+vint %d (%.1fx smaller)%n",
            index.size(), fixed, noGaps.size(), bytes.length, (double) fixed / bytes.length);

        // Decode everything again and compare: compression that loses a posting is a bug.
        Reader r = new Reader(bytes);
        boolean ok = true;
        for (List<Posting> list : index.values()) {
            ok &= r.readVInt() == list.size();
            int doc = 0;
            for (Posting p : list) {
                doc += r.readVInt();
                ok &= doc == p.doc() && r.readVInt() == p.positions().size();
                int pos = 0;
                for (int expected : p.positions()) { pos += r.readVInt(); ok &= pos == expected; }
            }
        }
        System.out.println("decoded back to the same postings: " + ok + ", " + (r.at == bytes.length));
    }
}
