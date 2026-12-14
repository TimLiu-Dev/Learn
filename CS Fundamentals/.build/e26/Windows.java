// Event-time tumbling windows with a watermark and allowed lateness, compared with
// processing-time windows; then a checkpoint, a crash and a replay.
import java.util.*;
import java.util.function.Consumer;

public class Windows {
    record Event(int time, int arrival) {}                // seconds: when it happened, when it reached us

    static String mmss(int t) { return String.format("%02d:%02d", t / 60, t % 60); }

    // Everything the operator must not lose, plus the input position it belongs to.
    record Snapshot(int position, Map<Integer, Integer> counts, int maxSeen, Set<Integer> fired) {}

    static class WindowCounter {
        final int size, delay, lateness;
        final Map<Integer, Integer> sink;
        final Consumer<String> log;
        private TreeMap<Integer, Integer> counts = new TreeMap<>();   // window start -> count, while open or in lateness
        private int maxSeen = Integer.MIN_VALUE;
        private Set<Integer> fired = new HashSet<>();

        WindowCounter(int size, int delay, int lateness, Map<Integer, Integer> sink, Consumer<String> log) {
            this.size = size; this.delay = delay; this.lateness = lateness; this.sink = sink; this.log = log;
        }

        int watermark() { return maxSeen == Integer.MIN_VALUE ? Integer.MIN_VALUE : maxSeen - delay; }

        void onEvent(int t) {
            int start = t - Math.floorMod(t, size);
            int end = start + size;
            if (end + lateness <= watermark()) { log.accept("late " + mmss(t) + " (watermark " + mmss(watermark()) + ") -> dropped"); return; }
            counts.merge(start, 1, Integer::sum);
            if (fired.contains(start)) emit(start, "late " + mmss(t) + " -> update");   // late but allowed: refine
            maxSeen = Math.max(maxSeen, t);
            advance(watermark());
        }

        void advance(int wm) {
            for (int start : counts.headMap(wm - size, true).keySet())                // every window with end <= wm
                if (fired.add(start)) emit(start, "watermark " + (wm == Integer.MAX_VALUE ? "end" : mmss(wm)) + " -> fire");
            counts.headMap(wm - size - lateness, true).clear();                       // lateness is over: forget it
        }

        private void emit(int start, String why) {
            sink.put(start, counts.get(start));                                       // an upsert: re-emitting is harmless
            log.accept(why + " [" + mmss(start) + ", " + mmss(start + size) + ") = " + counts.get(start));
        }

        Snapshot snapshot(int position) { return new Snapshot(position, new TreeMap<>(counts), maxSeen, new HashSet<>(fired)); }
        void restore(Snapshot s) { counts = new TreeMap<>(s.counts()); maxSeen = s.maxSeen(); fired = new HashSet<>(s.fired()); }
    }

    static Map<String, Integer> named(Map<Integer, Integer> m) {
        Map<String, Integer> out = new LinkedHashMap<>();
        m.forEach((k, v) -> out.put(mmss(k), v));
        return out;
    }

    public static void main(String[] args) {
        List<Event> events = List.of(new Event(10, 12), new Event(25, 26), new Event(40, 41), new Event(63, 63), new Event(55, 70),
                new Event(75, 75), new Event(58, 80), new Event(110, 95), new Event(125, 110), new Event(59, 130), new Event(150, 140));

        Map<Integer, Integer> byArrival = new TreeMap<>();
        for (Event e : events) byArrival.merge(e.arrival() / 60 * 60, 1, Integer::sum);
        System.out.println("processing-time windows (by arrival): " + named(byArrival));

        TreeMap<Integer, Integer> results = new TreeMap<>();
        WindowCounter w = new WindowCounter(60, 10, 30, results, s -> System.out.println("  " + s));
        System.out.println("event-time windows, delay 10 s, allowed lateness 30 s:");
        for (Event e : events) w.onEvent(e.time());
        w.advance(Integer.MAX_VALUE);                                                  // end of input
        System.out.println("results: " + named(results));

        // Checkpoint before input 5, crash before input 8, restore and replay from input 5.
        TreeMap<Integer, Integer> sink = new TreeMap<>();                              // external: survives the crash
        WindowCounter first = new WindowCounter(60, 10, 30, sink, s -> {});
        Snapshot cp = null;
        for (int i = 0; i < events.size(); i++) {
            if (i == 5) cp = first.snapshot(i);
            if (i == 8) break;                                                         // crash: in-memory state is gone
            first.onEvent(events.get(i).time());
        }
        WindowCounter second = new WindowCounter(60, 10, 30, sink, s -> {});
        second.restore(cp);
        for (Event e : events.subList(cp.position(), events.size())) second.onEvent(e.time());
        second.advance(Integer.MAX_VALUE);
        System.out.println("restored at input " + cp.position() + ", replayed " + (events.size() - cp.position())
                + " events; same results: " + sink.equals(results));

        TreeMap<Integer, Integer> lost = new TreeMap<>();
        WindowCounter amnesiac = new WindowCounter(60, 10, 30, lost, s -> {});         // resumes at input 5, but with no state
        for (Event e : events.subList(cp.position(), events.size())) amnesiac.onEvent(e.time());
        amnesiac.advance(Integer.MAX_VALUE);
        System.out.println("resumed at input " + cp.position() + " without the state: " + named(lost));

        int t = 65;
        List<String> starts = new ArrayList<>();
        for (int s = t - Math.floorMod(t, 20); s > t - 60; s -= 20) starts.add(0, mmss(s));    // newest start, back
        System.out.println("sliding 60 s every 20 s: " + mmss(t) + " is in windows starting " + String.join(", ", starts));
    }
}
