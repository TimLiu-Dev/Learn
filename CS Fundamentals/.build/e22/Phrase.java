import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Phrase {
    // A positional index: term -> doc -> the positions where the term occurs.
    static final class PositionalIndex {
        final List<String> names;
        final Map<String, TreeMap<Integer, List<Integer>>> postings = new HashMap<>();

        PositionalIndex(List<String> names, List<String> texts) {
            this.names = names;
            for (int doc = 0; doc < texts.size(); doc++)
                for (Analyzer.Token t : Analyzer.analyze(texts.get(doc)))
                    postings.computeIfAbsent(t.term(), k -> new TreeMap<>())
                        .computeIfAbsent(doc, k -> new ArrayList<>()).add(t.pos());
        }

        Set<Integer> docs(String term) { return postings.getOrDefault(term, new TreeMap<>()).keySet(); }

        // Phrase: every term at its own offset from the first. Stop words keep their slots, so
        // "the lion and the mouse" means lion at p and mouse at p + 3.
        List<Integer> phrase(String query) {
            List<Analyzer.Token> tokens = Analyzer.analyze(query);
            if (tokens.isEmpty()) return List.of();
            List<TreeMap<Integer, List<Integer>>> lists = new ArrayList<>();
            for (Analyzer.Token t : tokens) {
                if (!postings.containsKey(t.term())) return List.of();
                lists.add(postings.get(t.term()));
            }
            Set<Integer> docs = new TreeSet<>(lists.get(0).keySet());       // AND first: cheap
            for (var l : lists) docs.retainAll(l.keySet());
            List<Integer> out = new ArrayList<>();
            for (int doc : docs) {
                for (int p : lists.get(0).get(doc)) {
                    boolean all = true;
                    for (int i = 0; i < tokens.size() && all; i++)
                        all = lists.get(i).get(doc).contains(p + tokens.get(i).pos() - tokens.get(0).pos());
                    if (all) { out.add(doc); break; }
                }
            }
            return out;
        }

        // Proximity: two terms, either order, at most `slop` positions apart.
        List<Integer> near(String a, String b, int slop) {
            var pa = postings.get(Analyzer.stem(a));
            var pb = postings.get(Analyzer.stem(b));
            if (pa == null || pb == null) return List.of();
            List<Integer> out = new ArrayList<>();
            for (int doc : new TreeSet<>(pa.keySet())) {
                if (!pb.containsKey(doc)) continue;
                boolean close = pa.get(doc).stream().anyMatch(x -> pb.get(doc).stream().anyMatch(y -> Math.abs(x - y) <= slop));
                if (close) out.add(doc);
            }
            return out;
        }
    }

    static PositionalIndex ix;

    static void show(String label, Collection<Integer> docs) {
        System.out.printf("%-34s %3d  %s%n", label, docs.size(),
            docs.stream().limit(3).map(ix.names::get).collect(Collectors.joining(", ")));
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args.length > 0 ? args[0] : "../../projects/m2/corpus");
        List<String> names = new ArrayList<>(), texts = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".txt")).sorted().toList()) {
                names.add(f.getFileName().toString().replaceFirst("\\.txt$", ""));
                texts.add(Files.readString(f));
            }
        }
        ix = new PositionalIndex(names, texts);
        for (String q : List.of("sour grapes", "grapes are sour", "young man", "the lion and the mouse")) {
            Set<Integer> and = new TreeSet<>(ix.docs(Analyzer.terms(q).get(0)));
            for (String t : Analyzer.terms(q)) and.retainAll(ix.docs(t));
            show("AND    " + q, and);
            show("PHRASE \"" + q + "\"", ix.phrase(q));
        }
        show("NEAR   wolf lamb, slop 3", ix.near("wolf", "lamb", 3));
        show("NEAR   wolf lamb, slop 30", ix.near("wolf", "lamb", 30));
    }
}
