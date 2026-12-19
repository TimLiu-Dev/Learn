import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    static class Counter2 {
        int value = 2;
        boolean predict() { throw new UnsupportedOperationException("TODO: 2 and 3 mean taken"); }
        void update(boolean taken) { throw new UnsupportedOperationException("TODO: up to 3, down to 0"); }
    }

    static class Gshare {
        private final int mask;
        private final Counter2[] table;
        int history;

        Gshare(int bits) {
            mask = (1 << bits) - 1;
            table = new Counter2[1 << bits];
            for (int i = 0; i < table.length; i++) table[i] = new Counter2();
        }

        boolean predict(int pc) { throw new UnsupportedOperationException("TODO: the counter at (pc ^ history) & mask"); }
        void update(int pc, boolean taken) { throw new UnsupportedOperationException("TODO: update it, then shift history"); }
    }

    // CHECKS
    static int accuracy(Gshare p, int pc, List<Boolean> outcomes) {
        int right = 0;
        for (boolean t : outcomes) { if (p.predict(pc) == t) right++; p.update(pc, t); }
        return right;
    }

    public static void main(String[] args) {
        check("saturating counter", "3 true 0 false", () -> {
            var c = new Counter2();
            for (int i = 0; i < 5; i++) c.update(true);
            int high = c.value; c.update(false); boolean still = c.predict();
            for (int i = 0; i < 5; i++) c.update(false);
            return high + " " + still + " " + c.value + " " + c.predict();
        });
        check("history mask", 0b011, () -> { var g = new Gshare(3); for (boolean t : List.of(true, true, false, true, true)) g.update(5, t); return g.history; });
        check("alternating learned", 200, () -> {
            var g = new Gshare(4); List<Boolean> p = new ArrayList<>(); for (int i = 0; i < 200; i++) p.add(i % 2 == 0);
            accuracy(g, 12, p); return accuracy(g, 12, p);
        });
        check("loop of 4 learned", 500, () -> {
            var g = new Gshare(6); List<Boolean> p = new ArrayList<>();
            for (int i = 0; i < 100; i++) p.addAll(List.of(true, true, true, true, false));
            accuracy(g, 40, p); return accuracy(g, 40, p);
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
