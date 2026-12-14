import java.util.*;

public class Practice {
    static Map<String, Integer> edges(List<String> path) {
        throw new UnsupportedOperationException("TODO: count each consecutive pair as \"from>to\"");
    }

    static int bucket(int count) {
        throw new UnsupportedOperationException("TODO: 1, 2, 3, 4-7, 8-15, 16-31, 32-127, 128+ -> 1..8");
    }

    static class CoverageMap {
        private final Set<String> seen = new HashSet<>();      // "edge#bucket" pairs seen so far

        boolean interesting(List<String> path) {
            throw new UnsupportedOperationException("TODO: true if any edge has a bucket not seen before for it");
        }
    }

    // CHECKS
    static List<String> path(String s) { return List.of(s.split(" ")); }

    public static void main(String[] args) {
        check("edges counts each step between locations", List.of(Map.of("A>B", 2, "B>C", 1, "C>A", 1), Map.of()),
                () -> List.of(edges(path("A B C A B")), edges(path("A"))));
        check("hit counts fall into AFL's eight buckets", List.of(1, 2, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8), () -> {
            List<Integer> out = new ArrayList<>();
            for (int c : new int[] {1, 2, 3, 4, 7, 8, 15, 16, 31, 32, 127, 128, 5000}) out.add(bucket(c));
            return out;
        });
        check("a new edge is interesting, the same path again is not", List.of(true, false, true), () -> {
            CoverageMap cov = new CoverageMap();
            return List.of(cov.interesting(path("A B C D E")), cov.interesting(path("A B C D E")), cov.interesting(path("A B C A E")));
        });
        check("running an edge more often can be interesting", true, () -> {
            CoverageMap cov = new CoverageMap();
            cov.interesting(path("A B C D E")); cov.interesting(path("A B C A E"));
            return cov.interesting(path("A B C A B C A B C D E"));
        });
        check("a loop going from 47 to 48 rounds is not interesting", false, () -> {
            CoverageMap cov = new CoverageMap();
            cov.interesting(Collections.nCopies(48, "L"));
            return cov.interesting(Collections.nCopies(49, "L"));
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
