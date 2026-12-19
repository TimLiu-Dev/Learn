import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

public class Practice {
    record Task(String name, Iterator<String> body) {}

    static class Scheduler {
        private final int quantum;
        private final ArrayDeque<Task> ready = new ArrayDeque<>();
        Scheduler(int quantum) { this.quantum = quantum; }

        void spawn(String name, Iterator<String> body) { ready.addLast(new Task(name, body)); }

        List<String> run() {
            List<String> log = new ArrayList<>();
            while (!ready.isEmpty()) {
                Task t = ready.removeFirst();
                boolean finished = false;
                for (int step = 0; step < quantum; step++) {
                    if (!t.body().hasNext()) { finished = true; break; }
                    log.add(t.name() + ":" + t.body().next());
                }
                if (!finished) ready.addLast(t);                  // a context switch
            }
            return log;
        }
    }

    // CHECKS
    static Iterator<String> steps(int n) { return IntStream.range(0, n).mapToObj(String::valueOf).iterator(); }

    // Java has no sequence builder, so a task is a hand-written state machine: next() runs one step.
    static class Producer implements Iterator<String> {
        final ArrayDeque<Integer> buf; int i = 1;
        Producer(ArrayDeque<Integer> buf) { this.buf = buf; }
        public boolean hasNext() { return i <= 3; }
        public String next() { if (buf.size() == 1) return "full"; buf.addLast(i); return "put " + i++; }
    }

    static class Consumer implements Iterator<String> {
        final ArrayDeque<Integer> buf; int taken = 0;
        Consumer(ArrayDeque<Integer> buf) { this.buf = buf; }
        public boolean hasNext() { return taken < 3; }
        public String next() { if (buf.isEmpty()) return "empty"; taken++; return "took " + buf.removeFirst(); }
    }

    public static void main(String[] args) {
        check("one step per turn", "[A:0, B:0, C:0, A:1, C:1, A:2]", () -> {
            var s = new Scheduler(1); s.spawn("A", steps(3)); s.spawn("B", steps(1)); s.spawn("C", steps(2)); return s.run().toString();
        });
        check("quantum 2", "[A:0, A:1, B:0, C:0, C:1, A:2]", () -> {
            var s = new Scheduler(2); s.spawn("A", steps(3)); s.spawn("B", steps(1)); s.spawn("C", steps(2)); return s.run().toString();
        });
        check("an empty task is dropped", "[A:0]", () -> {
            var s = new Scheduler(1); s.spawn("quiet", steps(0)); s.spawn("A", steps(1)); return s.run().toString();
        });
        check("a buffer without a lock", "[P:put 1, C:took 1, P:put 2, C:took 2, P:put 3, C:took 3]", () -> {
            var buf = new ArrayDeque<Integer>(); var s = new Scheduler(1);
            s.spawn("P", new Producer(buf)); s.spawn("C", new Consumer(buf)); return s.run().toString();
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
