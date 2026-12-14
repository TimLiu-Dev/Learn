import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;

// colstore gen <csv> <rows>                      write a seeded CSV of events
// colstore load <csv> <file>                     encode it into one column file (a Parquet-shaped toy)
// colstore query <file> <country|event_type> [fromTs toTs]
//     SELECT g, COUNT(*), SUM(amount) WHERE ts BETWEEN from AND to GROUP BY g ORDER BY g
// File: "CST1" | column chunks, row group by row group | footer | footer length (int) | "CST1"
public class ColStore {
    static final int MAGIC = 0x43535431;                                // "CST1"
    static final List<String> COLUMNS = List.of("ts", "user_id", "country", "event_type", "amount");
    static final List<String> DICT_COLUMNS = List.of("country", "event_type");
    static final int GROUP = 65_536;                                    // rows per row group

    // One chunk: base value, bit width, bit-packed offsets. ts stores deltas from the previous row instead.
    static void writeChunk(DataOutputStream out, long[] values, boolean delta) throws IOException {
        long[] offsets = new long[values.length];
        long base;
        if (delta) {
            base = values[0];
            for (int i = 1; i < values.length; i++) offsets[i] = values[i] - values[i - 1];
        } else {
            base = Arrays.stream(values).min().getAsLong();
            for (int i = 0; i < values.length; i++) offsets[i] = values[i] - base;
        }
        int bits = Codecs.width(Arrays.stream(offsets).max().getAsLong());
        long[] words = Codecs.pack(offsets, bits);
        out.writeLong(base); out.writeByte(bits); out.writeInt(words.length);
        for (long w : words) out.writeLong(w);
    }

    static long[] readChunk(ByteBuffer buf, int n, boolean delta) {
        long base = buf.getLong();
        int bits = buf.get();
        long[] words = new long[buf.getInt()];
        for (int i = 0; i < words.length; i++) words[i] = buf.getLong();
        long[] out = new long[n];
        long prev = base;
        for (int i = 0; i < n; i++) {
            long x = Codecs.get(words, bits, i);
            if (delta) { out[i] = i == 0 ? base : prev + x; prev = out[i]; }
            else out[i] = base + x;
        }
        return out;
    }

    record ChunkMeta(long offset, int length, long min, long max) {}

    record Footer(int rows, Map<String, List<String>> dicts, List<List<ChunkMeta>> chunks) {   // [rowGroup][column]
        void write(DataOutputStream out) throws IOException {
            out.writeInt(rows);
            for (String c : DICT_COLUMNS) {
                out.writeInt(dicts.get(c).size());
                for (String s : dicts.get(c)) out.writeUTF(s);
            }
            out.writeInt(chunks.size());
            for (List<ChunkMeta> group : chunks)
                for (ChunkMeta m : group) { out.writeLong(m.offset()); out.writeInt(m.length()); out.writeLong(m.min()); out.writeLong(m.max()); }
        }

        static Footer read(DataInputStream in) throws IOException {
            int rows = in.readInt();
            Map<String, List<String>> dicts = new HashMap<>();
            for (String c : DICT_COLUMNS) {
                List<String> d = new ArrayList<>();
                int n = in.readInt();
                for (int i = 0; i < n; i++) d.add(in.readUTF());
                dicts.put(c, d);
            }
            List<List<ChunkMeta>> chunks = new ArrayList<>();
            int groups = in.readInt();
            for (int g = 0; g < groups; g++) {
                List<ChunkMeta> cols = new ArrayList<>();
                for (int c = 0; c < COLUMNS.size(); c++) cols.add(new ChunkMeta(in.readLong(), in.readInt(), in.readLong(), in.readLong()));
                chunks.add(cols);
            }
            return new Footer(rows, dicts, chunks);
        }
    }

    static void gen(Path csv, int rows) throws IOException {
        Events e = new Events(rows);
        try (BufferedWriter w = Files.newBufferedWriter(csv)) {
            w.write("ts,user_id,country,event_type,amount\n");
            for (int i = 0; i < rows; i++)
                w.write(e.ts[i] + "," + e.user[i] + "," + Events.COUNTRIES.get(e.country[i]) + "," + Events.TYPES.get(e.type[i]) + "," + e.amount[i] + "\n");
        }
        System.out.printf(Locale.ROOT, "wrote %,d rows, %,d bytes%n", rows, Files.size(csv));
    }

    static void load(Path csv, Path file) throws IOException {
        long t0 = System.nanoTime();
        List<LongArrayList> cols = new ArrayList<>();
        for (int c = 0; c < COLUMNS.size(); c++) cols.add(new LongArrayList());
        Map<String, Map<String, Long>> dicts = new HashMap<>();
        for (String c : DICT_COLUMNS) dicts.put(c, new LinkedHashMap<>());
        try (BufferedReader r = Files.newBufferedReader(csv)) {
            r.readLine();                                                // header
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                String[] f = line.split(",");
                cols.get(0).add(Long.parseLong(f[0])); cols.get(1).add(Long.parseLong(f[1]));
                Map<String, Long> country = dicts.get("country"), type = dicts.get("event_type");
                cols.get(2).add(country.computeIfAbsent(f[2], k -> (long) country.size()));   // dictionary code
                cols.get(3).add(type.computeIfAbsent(f[3], k -> (long) type.size()));
                cols.get(4).add(Long.parseLong(f[4]));
            }
        }
        int rows = cols.get(0).size();
        List<List<ChunkMeta>> meta = new ArrayList<>();
        CountingStream counter = new CountingStream(new BufferedOutputStream(Files.newOutputStream(file)));
        try (DataOutputStream out = new DataOutputStream(counter)) {
            out.writeInt(MAGIC);
            for (int from = 0; from < rows; from += GROUP) {
                int to = Math.min(rows, from + GROUP);
                List<ChunkMeta> group = new ArrayList<>();
                for (int c = 0; c < COLUMNS.size(); c++) {
                    long[] values = cols.get(c).slice(from, to);
                    long start = counter.count;
                    writeChunk(out, values, c == 0);
                    group.add(new ChunkMeta(start, (int) (counter.count - start),         // the zone map
                        Arrays.stream(values).min().getAsLong(), Arrays.stream(values).max().getAsLong()));
                }
                meta.add(group);
            }
            long footerStart = counter.count;
            Map<String, List<String>> names = new HashMap<>();
            for (String c : DICT_COLUMNS) names.put(c, new ArrayList<>(dicts.get(c).keySet()));
            new Footer(rows, names, meta).write(out);
            out.writeInt((int) (counter.count - footerStart));
            out.writeInt(MAGIC);
        }
        System.out.printf(Locale.ROOT, "loaded %,d rows into %d row groups: %,d bytes (CSV %,d) in %d ms%n",
            rows, meta.size(), Files.size(file), Files.size(csv), (System.nanoTime() - t0) / 1_000_000);
    }

    static String stats;

    static List<String> query(Path file, String groupBy, long from, long to) throws IOException {
        try (FileChannel ch = FileChannel.open(file, StandardOpenOption.READ)) {
            ByteBuffer tail = ByteBuffer.allocate(8);
            ch.read(tail, ch.size() - 8);
            tail.flip();
            int footerLen = tail.getInt();
            if (tail.getInt() != MAGIC) throw new IllegalStateException(file + " is not a colstore file");
            ByteBuffer fb = ByteBuffer.allocate(footerLen);
            ch.read(fb, ch.size() - 8 - footerLen);
            Footer footer = Footer.read(new DataInputStream(new ByteArrayInputStream(fb.array())));
            int g = COLUMNS.indexOf(groupBy);
            List<String> names = footer.dicts().get(groupBy);
            long[] count = new long[names.size()], sum = new long[names.size()];
            int groupsRead = 0;
            long bytesRead = 0;
            for (int rg = 0; rg < footer.chunks().size(); rg++) {
                List<ChunkMeta> cols = footer.chunks().get(rg);
                if (cols.get(0).max() < from || cols.get(0).min() > to) continue;  // zone map: skip the row group
                groupsRead++;
                int n = Math.min(GROUP, footer.rows() - rg * GROUP);
                long[][] read = new long[COLUMNS.size()][];
                for (int c : new int[] {0, g, 4}) {                          // read only the chunks we need
                    ByteBuffer buf = ByteBuffer.allocate(cols.get(c).length());
                    ch.read(buf, cols.get(c).offset());
                    buf.flip();
                    bytesRead += cols.get(c).length();
                    read[c] = readChunk(buf, n, c == 0);
                }
                for (int i = 0; i < n; i++)
                    if (read[0][i] >= from && read[0][i] <= to) { int k = (int) read[g][i]; count[k]++; sum[k] += read[4][i]; }
            }
            List<String> rows = new ArrayList<>();
            List<Integer> order = new ArrayList<>();
            for (int k = 0; k < names.size(); k++) if (count[k] > 0) order.add(k);
            order.sort(Comparator.comparing(names::get));
            for (int k : order) rows.add(names.get(k) + "|" + count[k] + "|" + sum[k]);
            stats = String.format(Locale.ROOT, "row groups read %d of %d, %,d of %,d bytes", groupsRead, footer.chunks().size(), bytesRead, ch.size());
            return rows;
        }
    }

    public static void main(String[] args) throws IOException {
        switch (args.length > 0 ? args[0] : "") {
            case "gen" -> gen(Path.of(args[1]), Integer.parseInt(args[2]));
            case "load" -> load(Path.of(args[1]), Path.of(args[2]));
            case "query" -> {
                long from = args.length > 3 ? Long.parseLong(args[3]) : Long.MIN_VALUE;
                long to = args.length > 4 ? Long.parseLong(args[4]) : Long.MAX_VALUE;
                List<Double> times = new ArrayList<>();
                List<String> result = List.of();
                for (int run = 0; run < 5; run++) {
                    long t = System.nanoTime();
                    result = query(Path.of(args[1]), args[2], from, to);
                    times.add((System.nanoTime() - t) / 1e6);
                }
                result.forEach(System.out::println);
                System.out.printf(Locale.ROOT, "%s; first run %.1f ms, best of 5 %.1f ms%n", stats, times.get(0), Collections.min(times));
            }
            default -> {
                System.err.println("usage: colstore gen <csv> <rows> | load <csv> <file> | query <file> <country|event_type> [from to]");
                System.exit(2);
            }
        }
    }

    // Small helpers: a growable primitive list, and a stream that counts bytes so chunks know their offsets.
    static final class LongArrayList {
        private long[] a = new long[1024];
        private int size = 0;
        void add(long v) { if (size == a.length) a = Arrays.copyOf(a, size * 2); a[size++] = v; }
        int size() { return size; }
        long[] slice(int from, int to) { return Arrays.copyOfRange(a, from, to); }
    }

    static final class CountingStream extends FilterOutputStream {
        long count = 0;
        CountingStream(OutputStream target) { super(target); }
        @Override public void write(int b) throws IOException { out.write(b); count++; }
        @Override public void write(byte[] b, int off, int len) throws IOException { out.write(b, off, len); count += len; }
    }
}
