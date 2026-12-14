import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class RankDemo {
    // One term's contribution as tf grows, pretending doc 0 has the given length.
    static double weight(Index ix, Search.Scorer s, int tf, int length) {
        int saved = ix.lengths[0];
        ix.lengths[0] = length;
        double w = s.score(ix, "dog", tf, 0);
        ix.lengths[0] = saved;
        return w;
    }

    static int tfIn(Index ix, String term, int doc) {
        for (int[] p : ix.postings.getOrDefault(term, List.of())) if (p[0] == doc) return p[1];
        return 0;
    }

    public static void main(String[] args) throws Exception {
        Index ix = Index.load(Path.of(args.length > 0 ? args[0] : "../../projects/m2/corpus"), true);
        System.out.printf(Locale.ROOT, "%d fables, average length %.1f terms, df(dog) = %d%n", ix.size(), ix.avgLength, ix.df("dog"));

        Search.Scorer bm = Search.bm25();
        int avg = (int) ix.avgLength;
        System.out.printf("tf   tf-idf   BM25 short(%d) avg(%d) long(%d)%n", avg / 2, avg, avg * 2);
        for (int tf : List.of(1, 2, 4, 8, 16))
            System.out.printf(Locale.ROOT, "%2d %8.2f %11.2f %8.2f %8.2f%n", tf, weight(ix, Search.TF_IDF, tf, avg),
                weight(ix, bm, tf, avg / 2), weight(ix, bm, tf, avg), weight(ix, bm, tf, avg * 2));

        String query = "dog drops his meat chasing its reflection";
        List<String> terms = Analyzer.terms(query);
        System.out.println("query terms: " + terms);
        for (var run : List.of(Map.entry("tf-idf", Search.TF_IDF), Map.entry("BM25", bm))) {
            System.out.println(run.getKey());
            for (Search.Hit h : Search.search(ix, query, run.getValue(), 5)) {
                String tfs = terms.stream().map(t -> t + "=" + tfIn(ix, t, h.doc())).collect(Collectors.joining(" "));
                System.out.printf(Locale.ROOT, "  %6.2f  %-32s len %3d  %s%n", h.score(), ix.names.get(h.doc()), ix.lengths[h.doc()], tfs);
            }
        }
    }
}
