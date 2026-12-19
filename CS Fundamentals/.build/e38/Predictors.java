import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

// Branch predictors, measured on branch traces recorded from real loops: (branch address, taken?).
public class Predictors {
    interface Predictor { String name(); boolean predict(int pc); void update(int pc, boolean taken); }

    static class AlwaysTaken implements Predictor {
        public String name() { return "always taken"; }
        public boolean predict(int pc) { return true; }
        public void update(int pc, boolean taken) {}
    }

    static class OneBit implements Predictor {            // remembers the last outcome per branch
        private final boolean[] last = new boolean[1 << 10];
        OneBit() { Arrays.fill(last, true); }
        public String name() { return "1-bit"; }
        public boolean predict(int pc) { return last[pc & 1023]; }
        public void update(int pc, boolean taken) { last[pc & 1023] = taken; }
    }

    static int bump(int c, boolean taken) { return taken ? Math.min(3, c + 1) : Math.max(0, c - 1); }

    static class TwoBit implements Predictor {            // saturating counters 0..3; 2 and 3 predict taken
        private final int[] counters = new int[1 << 10];
        TwoBit() { Arrays.fill(counters, 2); }
        public String name() { return "2-bit"; }
        public boolean predict(int pc) { return counters[pc & 1023] >= 2; }
        public void update(int pc, boolean taken) { counters[pc & 1023] = bump(counters[pc & 1023], taken); }
    }

    static class Gshare implements Predictor {            // 2-bit counters indexed by pc XOR global history
        private final int[] counters = new int[1 << 10];
        private int history;                              // the last 10 outcomes of all branches
        Gshare() { Arrays.fill(counters, 2); }
        private int index(int pc) { return (pc ^ history) & 1023; }
        public String name() { return "gshare"; }
        public boolean predict(int pc) { return counters[index(pc)] >= 2; }
        public void update(int pc, boolean taken) {
            int i = index(pc);
            counters[i] = bump(counters[i], taken);
            history = ((history << 1) | (taken ? 1 : 0)) & 1023;
        }
    }

    // Trace recording: each `if` or loop test in the instrumented code calls branch(pc, condition).
    static class Trace {
        final List<int[]> events = new ArrayList<>();
        boolean branch(int pc, boolean c) { events.add(new int[] {pc, c ? 1 : 0}); return c; }
    }

    static Trace innerLoop() {
        Trace t = new Trace();
        for (int i = 0; i < 2000; i++) { int j = 0; while (t.branch(1, j < 4)) j++; }
        return t;
    }

    static Trace dataBranch(boolean sorted) {
        Trace t = new Trace();
        Random rnd = new Random(42);
        int[] data = new int[10_000];
        for (int i = 0; i < data.length; i++) data[i] = rnd.nextInt(256);
        if (sorted) Arrays.sort(data);
        int sum = 0;
        for (int x : data) if (t.branch(2, x >= 128)) sum += x;   // L52's sorted-vs-unsorted branch
        return t;
    }

    static Trace alternating() {
        Trace t = new Trace();
        for (int i = 0; i < 10_000; i++) t.branch(3, i % 2 == 0);
        return t;
    }

    static double accuracy(Predictor p, Trace t) {
        int right = 0;
        for (int[] e : t.events) {
            boolean taken = e[1] == 1;
            if (p.predict(e[0]) == taken) right++;
            p.update(e[0], taken);
        }
        return 100.0 * right / t.events.size();
    }

    public static void main(String[] args) {
        Map<String, Trace> traces = new LinkedHashMap<>();
        traces.put("loop of 4, 2000 times", innerLoop());
        traces.put("x >= 128, random data", dataBranch(false));
        traces.put("x >= 128, sorted data", dataBranch(true));
        traces.put("taken every other time", alternating());
        List<Supplier<Predictor>> makers = List.of(AlwaysTaken::new, OneBit::new, TwoBit::new, Gshare::new);
        System.out.println("prediction accuracy %");
        StringBuilder head = new StringBuilder(String.format("%-26s", "trace"));
        for (var m : makers) head.append(String.format("%14s", m.get().name()));
        System.out.println(head);
        for (var e : traces.entrySet()) {
            StringBuilder row = new StringBuilder(String.format("%-26s", e.getKey()));
            for (var m : makers) row.append(String.format("%14.1f", accuracy(m.get(), e.getValue())));
            System.out.println(row);
        }
    }
}
