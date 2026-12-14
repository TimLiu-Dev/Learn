import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Stream;

// fables index <corpusDir> <indexFile>   build a compressed positional index on disk
// fables search <indexFile> <query>      BM25 over the words; "quoted phrases" must match exactly
// fables eval <indexFile> <queries> <qrels>
public class Fables {
    static void vint(DataOutputStream o, int v) throws IOException {
        while ((v & ~0x7F) != 0) { o.write((v & 0x7F) | 0x80); v >>>= 7; }
        o.write(v);
    }

    static int vint(DataInputStream in) throws IOException {
        int s = 0, r = 0;
        while (true) { int b = in.readUnsignedByte(); r |= (b & 0x7F) << s; if (b < 0x80) return r; s += 7; }
    }

    record Posting(int doc, int[] positions) {}

    static final class DiskIndex {
        final List<String> names;
        final int[] lengths;
        final double avgLength;
        private final Map<String, byte[]> blocks;

        DiskIndex(List<String> names, int[] lengths, Map<String, byte[]> blocks) {
            this.names = names; this.lengths = lengths; this.blocks = blocks;
            avgLength = Arrays.stream(lengths).average().orElse(0);
        }

        // Postings stay compressed in memory until a query asks for that term.
        List<Posting> postings(String term) throws IOException {
            byte[] block = blocks.get(term);
            if (block == null) return List.of();
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(block));
            int n = vint(in), doc = 0;
            List<Posting> out = new ArrayList<>(n);
            for (int k = 0; k < n; k++) {
                doc += vint(in);
                int[] positions = new int[vint(in)];
                int p = 0;
                for (int j = 0; j < positions.length; j++) { p += vint(in); positions[j] = p; }
                out.add(new Posting(doc, positions));
            }
            return out;
        }

        static void build(Path corpus, Path out) throws IOException {
            List<Path> files;
            try (Stream<Path> s = Files.list(corpus)) { files = s.filter(p -> p.toString().endsWith(".txt")).sorted().toList(); }
            TreeMap<String, List<Map.Entry<Integer, List<Integer>>>> index = new TreeMap<>();
            int[] lengths = new int[files.size()];
            for (int doc = 0; doc < files.size(); doc++) {
                List<Analyzer.Token> tokens = Analyzer.analyze(Files.readString(files.get(doc)));
                lengths[doc] = tokens.size();
                for (Analyzer.Token t : tokens) {
                    var list = index.computeIfAbsent(t.term(), k -> new ArrayList<>());
                    if (list.isEmpty() || list.get(list.size() - 1).getKey() != doc) list.add(Map.entry(doc, new ArrayList<>()));
                    list.get(list.size() - 1).getValue().add(t.pos());
                }
            }
            try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(out)))) {
                o.writeInt(0x46424C31);                                         // "FBL1": refuse foreign files
                vint(o, files.size());
                for (int doc = 0; doc < files.size(); doc++) {
                    o.writeUTF(files.get(doc).getFileName().toString().replaceFirst("\\.txt$", ""));
                    vint(o, lengths[doc]);
                }
                vint(o, index.size());
                for (var e : index.entrySet()) {
                    ByteArrayOutputStream block = new ByteArrayOutputStream();
                    DataOutputStream b = new DataOutputStream(block);
                    vint(b, e.getValue().size());
                    int last = 0;
                    for (var posting : e.getValue()) {
                        vint(b, posting.getKey() - last); last = posting.getKey();
                        vint(b, posting.getValue().size());
                        int lp = 0;
                        for (int p : posting.getValue()) { vint(b, p - lp); lp = p; }
                    }
                    o.writeUTF(e.getKey()); vint(o, block.size()); block.writeTo(o);
                }
            }
            System.out.printf("indexed %d fables, %d terms -> %d bytes%n", files.size(), index.size(), Files.size(out));
        }

        static DiskIndex open(Path file) throws IOException {
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
                if (in.readInt() != 0x46424C31) throw new IllegalStateException(file + " is not a fables index");
                int n = vint(in);
                List<String> names = new ArrayList<>();
                int[] lengths = new int[n];
                for (int d = 0; d < n; d++) { names.add(in.readUTF()); lengths[d] = vint(in); }
                Map<String, byte[]> blocks = new HashMap<>();
                int terms = vint(in);
                for (int t = 0; t < terms; t++) {
                    String term = in.readUTF();
                    byte[] block = new byte[vint(in)];
                    in.readFully(block);
                    blocks.put(term, block);
                }
                return new DiskIndex(names, lengths, blocks);
            }
        }
    }

    // Phrase check over the decoded positions of one document.
    static boolean hasPhrase(List<Analyzer.Token> tokens, List<int[]> positions) {
        for (int p : positions.get(0)) {
            boolean all = true;
            for (int i = 0; i < tokens.size() && all; i++) {
                int want = p + tokens.get(i).pos() - tokens.get(0).pos();
                all = Arrays.stream(positions.get(i)).anyMatch(x -> x == want);
            }
            if (all) return true;
        }
        return false;
    }

    static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");

    static List<Map.Entry<Integer, Double>> search(DiskIndex ix, String query, int k) throws IOException {
        double k1 = 1.2, b = 0.75;
        Map<Integer, Double> scores = new HashMap<>();
        for (String term : Analyzer.terms(query.replace("\"", " ")).stream().distinct().toList()) {
            List<Posting> list = ix.postings(term);
            double idf = Math.log(1 + (ix.names.size() - list.size() + 0.5) / (list.size() + 0.5));
            for (Posting p : list) {
                int tf = p.positions().length;
                scores.merge(p.doc(), idf * tf / (k1 * ((1 - b) + b * ix.lengths[p.doc()] / ix.avgLength) + tf), Double::sum);
            }
        }
        Matcher m = QUOTED.matcher(query);
        while (m.find()) {                                                      // a phrase is a filter on top
            List<Analyzer.Token> tokens = Analyzer.analyze(m.group(1));
            if (tokens.isEmpty()) continue;
            List<Map<Integer, int[]>> byTerm = new ArrayList<>();
            for (Analyzer.Token t : tokens) {
                Map<Integer, int[]> docs = new HashMap<>();
                for (Posting p : ix.postings(t.term())) docs.put(p.doc(), p.positions());
                byTerm.add(docs);
            }
            scores.keySet().removeIf(doc -> !(byTerm.stream().allMatch(d -> d.containsKey(doc))
                && hasPhrase(tokens, byTerm.stream().map(d -> d.get(doc)).toList())));
        }
        return scores.entrySet().stream()
            .sorted(Map.Entry.<Integer, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
            .limit(k).toList();
    }

    static double dcg(List<Integer> gains) {
        double s = 0;
        for (int i = 0; i < gains.size(); i++) s += gains.get(i) / (Math.log(i + 2.0) / Math.log(2.0));
        return s;
    }

    public static void main(String[] args) throws IOException {
        String cmd = args.length > 0 ? args[0] : "";
        switch (cmd) {
            case "index" -> DiskIndex.build(Path.of(args[1]), Path.of(args[2]));
            case "search" -> {
                DiskIndex ix = DiskIndex.open(Path.of(args[1]));
                var hits = search(ix, String.join(" ", Arrays.copyOfRange(args, 2, args.length)), 5);
                if (hits.isEmpty()) System.out.println("no matches");
                for (var h : hits) System.out.printf(Locale.ROOT, "%7.3f  %s%n", h.getValue(), ix.names.get(h.getKey()));
            }
            case "eval" -> {
                DiskIndex ix = DiskIndex.open(Path.of(args[1]));
                Map<String, Map<String, Integer>> qrels = new HashMap<>();
                for (String line : Files.readAllLines(Path.of(args[3]))) {
                    if (line.isBlank()) continue;
                    String[] f = line.split(" ");
                    qrels.computeIfAbsent(f[0], x -> new HashMap<>()).put(f[1], Integer.parseInt(f[2]));
                }
                double p1 = 0, p5 = 0, nd = 0;
                int n = 0;
                for (String line : Files.readAllLines(Path.of(args[2]))) {
                    if (line.isBlank()) continue;
                    String[] q = line.split("\t");
                    Map<String, Integer> judged = qrels.get(q[0]);
                    List<String> ranked = search(ix, q[1], 10).stream().map(h -> ix.names.get(h.getKey())).toList();
                    List<Integer> gains = ranked.stream().map(d -> judged.getOrDefault(d, 0)).toList();
                    p1 += gains.stream().limit(1).filter(g -> g > 0).count();
                    p5 += gains.stream().limit(5).filter(g -> g > 0).count() / 5.0;
                    nd += dcg(gains) / dcg(judged.values().stream().sorted(Comparator.reverseOrder()).limit(10).toList());
                    n++;
                    int best = ranked.indexOf(Collections.max(judged.entrySet(), Map.Entry.comparingByValue()).getKey());
                    System.out.printf("%-4s best at %-2s %s%n", q[0], best < 0 ? "-" : String.valueOf(best + 1), q[1]);
                }
                System.out.printf(Locale.ROOT, "BM25 from disk: P@1 %.2f  P@5 %.2f  nDCG@10 %.3f over %d queries%n", p1 / n, p5 / n, nd / n, n);
            }
            default -> {
                System.err.println("usage: fables index <corpus> <file> | search <file> <query> | eval <file> <queries> <qrels>");
                System.exit(2);
            }
        }
    }
}
