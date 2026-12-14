// The final: a click-stream pipeline over an in-process partitioned log.
// Producer (keyed by user, with retries that duplicate) -> 3 partitions -> a consumer group of two
// members that crash at random -> per-minute event-time windows with a watermark -> an upsert sink.
import java.util.*;

public class ClickPipeline {
    record Click(int id, String user, String page, int time, int arrival) {}

    enum Bug { NONE, NO_DEDUP, OFFSET_WITHOUT_STATE, PROCESSING_TIME }

    static final int PARTITIONS = 3, MINUTE = 60, DELAY = 20, LATENESS = 30;
    static final List<String> PAGES = List.of("/home", "/cart", "/pay", "/search");

    static int partitionFor(String user) { return Math.floorMod(user.hashCode(), PARTITIONS); }
    static String mmss(int t) { return String.format("%02d:%02d", t / 60, t % 60); }

    // One partition's operator state. Copying it is the checkpoint.
    static class State {
        int offset = 0, maxSeen = Integer.MIN_VALUE;
        TreeMap<Integer, TreeMap<String, List<Integer>>> windows = new TreeMap<>();   // start -> page -> click ids
        Set<Integer> fired = new HashSet<>();

        State copy() {
            State s = new State();
            s.offset = offset; s.maxSeen = maxSeen; s.fired = new HashSet<>(fired);
            windows.forEach((start, pages) -> {
                TreeMap<String, List<Integer>> p = new TreeMap<>();
                pages.forEach((page, ids) -> p.put(page, new ArrayList<>(ids)));
                s.windows.put(start, p);
            });
            return s;
        }
        int watermark() { return maxSeen == Integer.MIN_VALUE ? Integer.MIN_VALUE : maxSeen - DELAY; }
    }

    static class Run {
        final Bug bug;
        final Random rnd;
        final List<List<Click>> log = new ArrayList<>();
        final List<Click> clicks = new ArrayList<>();
        final TreeMap<String, Integer> sink = new TreeMap<>();     // "p|start|page" -> count, written by upsert
        final TreeSet<Integer> late = new TreeSet<>();
        int duplicates = 0, crashes = 0, maxDisorder = 0;

        Run(int seed, Bug bug, boolean veryLate) {
            this.bug = bug; this.rnd = new Random(seed);
            for (int p = 0; p < PARTITIONS; p++) log.add(new ArrayList<>());
            produce(veryLate);
            consume();
        }

        void produce(boolean veryLate) {
            for (int i = 0; i < 300; i++) {
                int time = rnd.nextInt(5 * MINUTE);
                String user = "u" + rnd.nextInt(20);
                String page = PAGES.get(rnd.nextInt(PAGES.size()));
                clicks.add(new Click(i, user, page, time, time + rnd.nextInt(DELAY + 1)));
            }
            if (veryLate) clicks.add(new Click(300, "u1", "/home", 5, 5 * MINUTE + 50));
            List<Click> order = new ArrayList<>(clicks);
            order.sort(Comparator.comparingInt(Click::arrival).thenComparingInt(Click::id));   // the order they reach the log
            int maxTime = Integer.MIN_VALUE;
            for (Click c : order) {
                maxDisorder = Math.max(maxDisorder, maxTime - c.time()); maxTime = Math.max(maxTime, c.time());
                log.get(partitionFor(c.user())).add(c);
                if (rnd.nextInt(10) == 0) { log.get(partitionFor(c.user())).add(c); duplicates++; }   // ack lost, resent
            }
        }

        void process(State st, int p, Click c) {
            int t = bug == Bug.PROCESSING_TIME ? c.arrival() : c.time();
            int start = t - Math.floorMod(t, MINUTE);
            if (start + MINUTE + LATENESS <= st.watermark()) { late.add(c.id()); return; }
            List<Integer> ids = st.windows.computeIfAbsent(start, k -> new TreeMap<>()).computeIfAbsent(c.page(), k -> new ArrayList<>());
            if (bug == Bug.NO_DEDUP || !ids.contains(c.id())) ids.add(c.id());        // dedupe inside the window
            if (st.fired.contains(start)) emit(st, p, start);
            st.maxSeen = Math.max(st.maxSeen, t);
            advance(st, p, st.watermark());
        }

        void advance(State st, int p, int wm) {
            for (int start : st.windows.headMap(wm - MINUTE, true).keySet()) if (st.fired.add(start)) emit(st, p, start);
            st.windows.headMap(wm - MINUTE - LATENESS, true).clear();
        }

        void emit(State st, int p, int start) {
            st.windows.get(start).forEach((page, ids) -> sink.put(p + "|" + start + "|" + page, ids.size()));
        }

        void consume() {
            Map<Integer, State> committed = new HashMap<>();   // partition -> checkpoint (offset + state, committed together)
            Map<Integer, State> live = new HashMap<>();        // in-memory state of whoever owns the partition now
            TreeSet<String> members = new TreeSet<>(List.of("c1", "c2"));
            String away = null;
            while (unfinished(committed)) {
                List<String> ms = new ArrayList<>();
                for (String m : members) if (!m.equals(away)) ms.add(m);
                away = null;
                for (int i = 0; i < ms.size(); i++) {
                    String m = ms.get(i);
                    for (int p = 0; p < PARTITIONS; p++) {
                        if (p % ms.size() != i) continue;
                        State st = live.get(p);
                        if (st == null) {                                                 // (re)assigned: restore
                            State cp = committed.getOrDefault(p, new State());
                            if (bug == Bug.OFFSET_WITHOUT_STATE) { st = new State(); st.offset = cp.offset; }
                            else st = cp.copy();
                            live.put(p, st);
                        }
                        for (Click c : log.get(p).subList(st.offset, Math.min(log.get(p).size(), st.offset + 5))) {
                            if (rnd.nextInt(100) < 3) {                                   // crash: m loses its memory
                                crashes++; away = m;
                                for (int q = 0; q < PARTITIONS; q++) if (q % ms.size() == i) live.remove(q);
                                break;
                            }
                            process(st, p, c); st.offset++;
                        }
                        if (m.equals(away)) break;
                        committed.put(p, st.copy());                                      // commit offset + state
                    }
                }
            }
            for (int p = 0; p < PARTITIONS; p++) advance(committed.getOrDefault(p, new State()), p, Integer.MAX_VALUE);   // end of input
        }

        boolean unfinished(Map<Integer, State> committed) {
            for (int p = 0; p < PARTITIONS; p++) if (committed.getOrDefault(p, new State()).offset < log.get(p).size()) return true;
            return false;
        }

        Map<String, Integer> report() {
            TreeMap<String, Integer> out = new TreeMap<>();
            sink.forEach((k, n) -> {
                String[] parts = k.split("\\|");
                out.merge(mmss(Integer.parseInt(parts[1])) + " " + parts[2], n, Integer::sum);
            });
            out.values().removeIf(n -> n <= 0);
            return out;
        }

        Map<String, Integer> truth() {
            TreeMap<String, Integer> out = new TreeMap<>();
            for (Click c : clicks) if (!late.contains(c.id()))
                out.merge(mmss(c.time() - Math.floorMod(c.time(), MINUTE)) + " " + c.page(), 1, Integer::sum);
            return out;
        }
    }

    static Run run(int seed) { return new Run(seed, Bug.NONE, false); }

    public static void main(String[] args) {
        Run r = run(1);
        System.out.println("seed 1: " + r.clicks.size() + " clicks, " + r.duplicates + " duplicated in the log, out of order by up to "
                + r.maxDisorder + " s, " + r.crashes + " crashes");
        List<Integer> sizes = new ArrayList<>();
        for (List<Click> p : r.log) sizes.add(p.size());
        System.out.println("partition sizes: " + sizes);
        Map<String, Integer> first = new TreeMap<>(r.report());
        first.keySet().removeIf(k -> !k.startsWith("00:00"));
        System.out.println("first minute: " + first);
        System.out.println("counts match: " + r.report().equals(r.truth()));

        int ok = 0, crashes = 0;
        for (int s = 1; s <= 200; s++) { Run x = run(s); if (x.report().equals(x.truth())) ok++; crashes += x.crashes; }
        System.out.println("200 seeds: " + ok + " match, crashes in total " + crashes);

        Run l = new Run(1, Bug.NONE, true);
        System.out.println("very late click: side output " + l.late + ", counts match: " + l.report().equals(l.truth()));

        for (Bug bug : List.of(Bug.NO_DEDUP, Bug.OFFSET_WITHOUT_STATE, Bug.PROCESSING_TIME)) {
            int bad = 0;
            for (int s = 1; s <= 200; s++) { Run x = new Run(s, bug, false); if (!x.report().equals(x.truth())) bad++; }
            System.out.println("seeded bug " + bug + ": " + bad + " of 200 seeds give wrong counts");
        }
    }
}
