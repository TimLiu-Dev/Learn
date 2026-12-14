package katas;

import java.util.*;

// Top-k heavy hitters (CS168 §2.7): count-min estimates, plus a min-heap of the k best keys so far.
public class HeavyHitters {
    private final int k;
    private final CountMin cm;
    private final Map<String, Integer> best = new HashMap<>();   // key -> its estimate when last seen
    private final PriorityQueue<String> heap =                    // smallest on top
        new PriorityQueue<>(Comparator.<String>comparingInt(best::get).thenComparing(Comparator.naturalOrder()));

    public HeavyHitters(int k) { this(k, 0.0005, 0.01); }

    public HeavyHitters(int k, double epsilon, double delta) { this.k = k; cm = new CountMin(epsilon, delta); }

    int heapSize() { return heap.size(); }

    public void add(String key) {
        cm.add(key);
        int est = cm.estimate(key);
        if (best.containsKey(key)) {
            heap.remove(key);                                     // re-sift: O(k), fine for small k
            best.put(key, est);
            heap.add(key);
        } else if (heap.size() < k) {
            best.put(key, est);
            heap.add(key);
        } else if (est > best.get(heap.peek())) {                 // beats the weakest of the top k: swap them
            best.remove(heap.poll());
            best.put(key, est);
            heap.add(key);
        }
    }

    public List<Map.Entry<String, Integer>> top() {
        List<Map.Entry<String, Integer>> out = new ArrayList<>(best.entrySet());
        out.sort(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        return out;
    }
}
