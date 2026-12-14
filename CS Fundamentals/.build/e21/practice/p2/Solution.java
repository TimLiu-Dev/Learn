import java.util.*;

public class Practice {
    static final long INF = Long.MAX_VALUE;

    static class Version {                                        // visible during [begin, end)
        final int value; final long begin; long end;
        Version(int value, long begin, long end) { this.value = value; this.begin = begin; this.end = end; }
        Version(int value, long begin) { this(value, begin, INF); }
    }

    static boolean visible(Version v, long snapshot) { return v.begin <= snapshot && snapshot < v.end; }

    static Integer read(List<Version> chain, long snapshot) {
        for (Version v : chain) if (visible(v, snapshot)) return v.value;
        return null;
    }

    static boolean install(List<Version> chain, int value, long commitTs, long start) {
        Version newest = chain.get(chain.size() - 1);
        if (newest.begin > start) return false;          // someone committed this key after my snapshot
        newest.end = commitTs;                           // the old version stops being current...
        chain.add(new Version(value, commitTs));         // ...exactly when the new one starts
        return true;
    }

    static int vacuum(List<Version> chain, long horizon) {
        int before = chain.size();
        chain.removeIf(v -> v.end <= horizon);           // no snapshot at or after horizon can see these
        return before - chain.size();
    }

    // CHECKS
    static List<Version> chain() { return new ArrayList<>(List.of(new Version(100, 1, 4), new Version(150, 4, 7), new Version(180, 7))); }

    public static void main(String[] args) {
        check("visibility is begin inclusive, end exclusive", "true true false false", () -> {
            Version v = new Version(150, 4, 7);
            return visible(v, 4) + " " + visible(v, 6) + " " + visible(v, 7) + " " + visible(v, 3);
        });
        check("each snapshot reads its own version", "[100, 150, 150, 180] null", () -> {
            List<Version> c = chain();
            return List.of(read(c, 3), read(c, 4), read(c, 6), read(c, 99)) + " " + read(c, 0);
        });
        check("a commit closes the old version and appends the new one", "true 9 200 180", () -> {
            List<Version> c = chain();
            boolean ok = install(c, 200, 9, 8);
            return ok + " " + c.get(2).end + " " + read(c, 9) + " " + read(c, 8);
        });
        check("first committer wins", "false 3 true", () -> {
            List<Version> c = chain();
            boolean ok = install(c, 999, 9, 5);
            return ok + " " + c.size() + " " + (c.get(2).end == INF);
        });
        check("vacuum removes only what no snapshot can see", "1 1 [180]", () -> {
            List<Version> c = chain();
            int a = vacuum(c, 5), b = vacuum(c, 7);
            return a + " " + b + " " + c.stream().map(v -> v.value).toList();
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
