import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Eval {
    // DCG with graded gains (2 = the fable asked for, 1 = partly relevant) and a log2 discount.
    static double dcg(List<Integer> gains) {
        double sum = 0;
        for (int i = 0; i < gains.size(); i++) sum += gains.get(i) / (Math.log(i + 2.0) / Math.log(2.0));
        return sum;
    }

    static double ndcg(List<String> ranked, Map<String, Integer> judged, int k) {
        double ideal = dcg(judged.values().stream().sorted(Comparator.reverseOrder()).limit(k).toList());
        return ideal == 0 ? 0 : dcg(ranked.stream().limit(k).map(d -> judged.getOrDefault(d, 0)).toList()) / ideal;
    }

    static double precision(List<String> ranked, Map<String, Integer> judged, int k) {
        return ranked.stream().limit(k).filter(d -> judged.getOrDefault(d, 0) > 0).count() / (double) k;
    }

    record Run(String name, Index ix, Search.Scorer scorer) {}

    public static void main(String[] args) throws Exception {
        Path corpus = Path.of(args.length > 0 ? args[0] : "../../projects/m2/corpus");
        List<String[]> queries = Files.readAllLines(Path.of("data/queries.txt")).stream()
            .filter(l -> !l.isBlank()).map(l -> l.split("\t")).toList();
        Map<String, Map<String, Integer>> qrels = new HashMap<>();
        for (String line : Files.readAllLines(Path.of("data/qrels.txt"))) {
            if (line.isBlank()) continue;
            String[] f = line.split(" ");
            qrels.computeIfAbsent(f[0], k -> new HashMap<>()).put(f[1], Integer.parseInt(f[2]));
        }
        Index stemmed = Index.load(corpus, true), raw = Index.load(corpus, false);
        List<Run> runs = List.of(new Run("tf-idf (M2)", stemmed, Search.TF_IDF), new Run("BM25", stemmed, Search.bm25()),
            new Run("BM25, b=0", stemmed, Search.bm25(1.2, 0.0)), new Run("BM25, no stem", raw, Search.bm25()));

        System.out.printf("%-14s %5s %5s %8s   rank of the best fable, q1..q10%n", "run", "P@1", "P@5", "nDCG@10");
        for (Run run : runs) {
            double p1 = 0, p5 = 0, nd = 0;
            List<String> ranks = new ArrayList<>();
            for (String[] q : queries) {
                List<String> ranked = Search.search(run.ix(), q[1], run.scorer(), 10).stream()
                    .map(h -> run.ix().names.get(h.doc())).toList();
                Map<String, Integer> judged = qrels.get(q[0]);
                p1 += precision(ranked, judged, 1); p5 += precision(ranked, judged, 5); nd += ndcg(ranked, judged, 10);
                String best = Collections.max(judged.entrySet(), Map.Entry.comparingByValue()).getKey();
                int r = ranked.indexOf(best) + 1;
                ranks.add(r == 0 ? "-" : String.valueOf(r));
            }
            int n = queries.size();
            System.out.printf(Locale.ROOT, "%-14s %5.2f %5.2f %8.3f   %s%n", run.name(), p1 / n, p5 / n, nd / n, String.join(" ", ranks));
        }
    }
}
