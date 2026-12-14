import java.util.*;

public class Practice {
    // A layer is a list of (path, content) entries. Paths look like "etc/motd": no leading slash, no directory entries.
    record Entry(String path, String content) {}

    static SortedMap<String, String> applyLayers(List<List<Entry>> layers) {
        SortedMap<String, String> fs = new TreeMap<>();
        for (List<Entry> layer : layers) for (Entry e : layer) {
            int slash = e.path().lastIndexOf('/');
            String dir = slash < 0 ? "" : e.path().substring(0, slash + 1);     // "etc/" or ""
            String name = e.path().substring(slash + 1);
            if (name.startsWith(".wh.")) {
                String target = dir + name.substring(4);
                fs.keySet().removeIf(k -> k.equals(target) || k.startsWith(target + "/"));   // a file, or a whole directory
            } else {
                fs.put(e.path(), e.content());
            }
        }
        return fs;
    }

    // CHECKS
    public static void main(String[] args) {
        List<Entry> base = List.of(new Entry("bin/hello", "echo hello"), new Entry("etc/motd", "v1"), new Entry("etc/old.conf", "legacy"));
        check("one layer is just its files", Map.of("bin/hello", "echo hello", "etc/motd", "v1", "etc/old.conf", "legacy"),
            () -> applyLayers(List.of(base)));
        check("a later layer replaces a file", "v2", () -> applyLayers(List.of(base, List.of(new Entry("etc/motd", "v2")))).get("etc/motd"));
        check("a whiteout deletes a file from a lower layer", List.of("bin/hello", "etc/motd"),
            () -> new ArrayList<>(applyLayers(List.of(base, List.of(new Entry("etc/.wh.old.conf", "")))).keySet()));
        check("a whiteout of a directory deletes everything under it, and only that", Map.of("etc/conf.dx", "keep"),
            () -> applyLayers(List.of(List.of(new Entry("etc/conf.d/a", "1"), new Entry("etc/conf.d/b/c", "2"), new Entry("etc/conf.dx", "keep")),
                List.of(new Entry("etc/.wh.conf.d", "")))));
        check("a file can come back in a later layer", "v3",
            () -> applyLayers(List.of(base, List.of(new Entry("etc/.wh.motd", "")), List.of(new Entry("etc/motd", "v3")))).get("etc/motd"));
        check("a whiteout at the top level and of a missing file are fine", Map.of("bin/hello", "hi"),
            () -> applyLayers(List.of(List.of(new Entry("top", "x"), new Entry("bin/hello", "hi")),
                List.of(new Entry(".wh.top", ""), new Entry("bin/.wh.nothing", "")))));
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
