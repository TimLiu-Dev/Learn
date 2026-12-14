import java.util.*;

final class Search {
    // Each scorer answers: how much does one query term add to this document's score?
    interface Scorer { double score(Index ix, String term, int tf, int doc); }

    record Hit(int doc, double score) {}

    // M2's tf-idf: raw tf times smoothed idf. No notion of document length.
    static final Scorer TF_IDF = (ix, term, tf, doc) -> tf * (Math.log((ix.size() + 1.0) / (ix.df(term) + 1.0)) + 1);

    // BM25, Robertson & Zaragoza (2009) eq. 3.15, with Lucene's idf (never negative).
    static Scorer bm25(double k1, double b) {
        return (ix, term, tf, doc) -> {
            double n = ix.df(term);
            double idf = Math.log(1 + (ix.size() - n + 0.5) / (n + 0.5));
            double lengthNorm = (1 - b) + b * ix.lengths[doc] / ix.avgLength;   // B in eq. 3.12
            return idf * tf / (k1 * lengthNorm + tf);                          // saturates: never above idf
        };
    }

    static Scorer bm25() { return bm25(1.2, 0.75); }

    // OR query: every document with at least one query term, summed over the (distinct) query terms.
    static List<Hit> search(Index ix, String query, Scorer scorer, int k) {
        Map<Integer, Double> scores = new HashMap<>();
        for (String term : Analyzer.terms(query, ix.stem).stream().distinct().toList())
            for (int[] p : ix.postings.getOrDefault(term, List.of()))
                scores.merge(p[0], scorer.score(ix, term, p[1], p[0]), Double::sum);
        return scores.entrySet().stream().map(e -> new Hit(e.getKey(), e.getValue()))
            .sorted(Comparator.comparingDouble(Hit::score).reversed().thenComparingInt(Hit::doc))
            .limit(k).toList();
    }
}
