import java.util.*;
import java.util.function.BiFunction;
import java.util.stream.*;

// Page replacement: which resident page goes when a new one must come in?
// Each policy returns a trace: H for a hit, M for a miss (a page fault).
public class Replace {
    static String fifo(List<Integer> refs, int frames) {
        ArrayDeque<Integer> mem = new ArrayDeque<>();
        StringBuilder trace = new StringBuilder();
        for (int p : refs) {
            if (mem.contains(p)) { trace.append('H'); continue; }
            if (mem.size() == frames) mem.removeFirst();     // evict the page that came in first
            mem.addLast(p); trace.append('M');
        }
        return trace.toString();
    }

    static String lru(List<Integer> refs, int frames) {
        ArrayDeque<Integer> mem = new ArrayDeque<>();       // front = least recently used
        StringBuilder trace = new StringBuilder();
        for (Integer p : refs) {
            boolean hit = mem.remove(p);                     // remove(Object), not remove(int index)
            if (!hit && mem.size() == frames) mem.removeFirst();
            mem.addLast(p);
            trace.append(hit ? 'H' : 'M');
        }
        return trace.toString();
    }

    static String opt(List<Integer> refs, int frames) {
        List<Integer> mem = new ArrayList<>();
        StringBuilder trace = new StringBuilder();
        for (int i = 0; i < refs.size(); i++) {
            Integer p = refs.get(i);
            if (mem.contains(p)) { trace.append('H'); continue; }
            if (mem.size() == frames) {                      // evict the page needed furthest in the future
                List<Integer> future = refs.subList(i + 1, refs.size());
                Integer victim = Collections.max(mem, Comparator.comparingInt(q -> {
                    int at = future.indexOf(q);
                    return at < 0 ? Integer.MAX_VALUE : at;
                }));
                mem.remove(victim);
            }
            mem.add(p); trace.append('M');
        }
        return trace.toString();
    }

    static String clock(List<Integer> refs, int frames) {
        int[] page = new int[frames];
        Arrays.fill(page, -1);
        boolean[] use = new boolean[frames];
        int hand = 0;
        StringBuilder trace = new StringBuilder();
        for (int p : refs) {
            int slot = -1;
            for (int s = 0; s < frames; s++) if (page[s] == p) slot = s;
            if (slot >= 0) { use[slot] = true; trace.append('H'); continue; }
            while (use[hand]) { use[hand] = false; hand = (hand + 1) % frames; }   // second chance
            page[hand] = p; use[hand] = true; hand = (hand + 1) % frames;
            trace.append('M');
        }
        return trace.toString();
    }

    static long count(String trace, char c) { return trace.chars().filter(x -> x == c).count(); }

    public static void main(String[] args) {
        Map<String, BiFunction<List<Integer>, Integer, String>> policies = new LinkedHashMap<>();
        policies.put("FIFO", Replace::fifo); policies.put("LRU", Replace::lru);
        policies.put("OPT", Replace::opt); policies.put("CLOCK", Replace::clock);
        List<Integer> stream = List.of(0, 1, 2, 0, 1, 3, 0, 3, 1, 2, 1);   // OSTEP ch. 22, 3 frames
        System.out.println("stream " + stream + ", 3 frames");
        policies.forEach((name, f) -> {
            String trace = f.apply(stream, 3);
            System.out.printf("%-5s %s  hits %d/11%n", name, trace, count(trace, 'H'));
        });
        List<Integer> belady = List.of(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5);
        System.out.println("\nBelady's stream, page faults by frame count");
        System.out.println("frames   1  2  3  4  5");
        for (String name : List.of("FIFO", "LRU")) {
            StringBuilder row = new StringBuilder(String.format("%-5s  ", name));
            for (int n = 1; n <= 5; n++) row.append(String.format("%3d", count(policies.get(name).apply(belady, n), 'M')));
            System.out.println(row);
        }
        System.out.println("\nLRU, 4 frames, a loop over k pages repeated 10 times");
        for (int k = 3; k <= 6; k++) {
            final int kk = k;
            List<Integer> loop = IntStream.range(0, 10 * k).map(i -> i % kk).boxed().toList();
            long faults = count(lru(loop, 4), 'M');
            System.out.printf("k=%d  faults %d/%d (%d%%)%n", k, faults, loop.size(), 100 * faults / loop.size());
        }
    }
}
