import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

// An in-memory index with what ranking needs: term frequencies and document lengths.
final class Index {
    final List<String> names;
    final boolean stem;
    final Map<String, List<int[]>> postings = new HashMap<>();  // term -> [docId, tf] pairs, ascending docId
    final int[] lengths;                                        // terms kept per document (stop words don't count)
    final double avgLength;

    Index(List<String> names, List<String> texts, boolean stem) {
        this.names = names;
        this.stem = stem;
        lengths = new int[texts.size()];
        for (int doc = 0; doc < texts.size(); doc++) {
            List<String> terms = Analyzer.terms(texts.get(doc), stem);
            lengths[doc] = terms.size();
            Map<String, Integer> tf = new LinkedHashMap<>();
            for (String t : terms) tf.merge(t, 1, Integer::sum);
            for (var e : tf.entrySet())
                postings.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(new int[] {doc, e.getValue()});
        }
        avgLength = Arrays.stream(lengths).average().orElse(0);
    }

    int size() { return names.size(); }
    int df(String term) { return postings.getOrDefault(term, List.of()).size(); }

    static Index load(Path dir, boolean stem) throws IOException {
        List<String> names = new ArrayList<>(), texts = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".txt")).sorted().toList()) {
                names.add(f.getFileName().toString().replaceFirst("\\.txt$", ""));
                texts.add(Files.readString(f));
            }
        }
        return new Index(names, texts, stem);
    }
}
