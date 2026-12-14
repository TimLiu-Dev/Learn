import java.util.*;

public class Practice {
    static class MinuteCounter {
        private final int delay;
        private final TreeMap<Integer, Integer> open = new TreeMap<>();   // window start -> count
        private int maxSeen = Integer.MIN_VALUE;
        private int watermark = Integer.MIN_VALUE;
        int dropped = 0;
        MinuteCounter(int delay) { this.delay = delay; }

        List<String> onEvent(int t) {
            int start = t - Math.floorMod(t, 60);
            if (start + 60 <= watermark) { dropped++; return List.of(); }   // its window already fired
            open.merge(start, 1, Integer::sum);
            maxSeen = Math.max(maxSeen, t);
            watermark = maxSeen - delay;
            return fire(watermark);
        }

        List<String> finish() { return fire(Integer.MAX_VALUE); }

        private List<String> fire(int watermark) {
            SortedMap<Integer, Integer> ready = open.headMap(watermark - 60, true);   // start + 60 <= watermark
            List<String> out = new ArrayList<>();
            ready.forEach((start, n) -> out.add(start + "=" + n));
            ready.clear();
            return out;
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("a window waits for the watermark", List.of(List.of(), List.of(), List.of(), List.of("0=2")), () -> {
            MinuteCounter c = new MinuteCounter(10);
            return List.of(c.onEvent(5), c.onEvent(50), c.onEvent(65), c.onEvent(70));
        });
        check("an out-of-order event within the delay still counts", List.of(List.of("0=2"), 0), () -> {
            MinuteCounter c = new MinuteCounter(10);
            c.onEvent(5); c.onEvent(65); c.onEvent(58);
            return List.of(c.onEvent(71), c.dropped);
        });
        check("an event behind a fired window is dropped", List.of(List.of(), 1, List.of("60=1")), () -> {
            MinuteCounter c = new MinuteCounter(10);
            c.onEvent(5); c.onEvent(70);
            List<String> late = c.onEvent(30);
            return List.of(late, c.dropped, c.finish());
        });
        check("one event can fire several windows, oldest first", List.of(List.of("0=1", "60=1"), List.of("180=1")), () -> {
            MinuteCounter c = new MinuteCounter(100);
            c.onEvent(70); c.onEvent(10);
            return List.of(c.onEvent(230), c.finish());
        });
        check("finish fires everything that is left", List.of("0=1", "60=1", "120=1"), () -> {
            MinuteCounter c = new MinuteCounter(100);
            c.onEvent(10); c.onEvent(70); c.onEvent(130);
            return c.finish();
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
