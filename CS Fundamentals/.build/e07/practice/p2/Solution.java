import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public class Practice {
    static final class LockFreeStack<T> {
        private record Node<T>(T value, Node<T> next) {}
        private final AtomicReference<Node<T>> top = new AtomicReference<>();

        void push(T value) {
            while (true) {
                Node<T> old = top.get();
                if (top.compareAndSet(old, new Node<>(value, old))) return;
            }
        }

        T pop() {
            while (true) {
                Node<T> old = top.get();
                if (old == null) return null;                     // empty: nothing to pop
                if (top.compareAndSet(old, old.next())) return old.value();
            }
        }
    }

    // CHECKS
    static List<Integer> drain(LockFreeStack<Integer> s) {
        List<Integer> out = new ArrayList<>();
        for (Integer v; (v = s.pop()) != null; ) out.add(v);
        return out;
    }

    static List<Integer> pushFromTwoThreads(LockFreeStack<Integer> s, int each) throws InterruptedException {
        Thread a = new Thread(() -> { for (int i = 0; i < each; i++) s.push(i); });
        Thread b = new Thread(() -> { for (int i = 0; i < each; i++) s.push(100_000 + i); });
        a.start(); b.start(); a.join(); b.join();
        return drain(s);
    }

    public static void main(String[] args) {
        check("last in, first out", "c b a", () -> {
            LockFreeStack<String> s = new LockFreeStack<>();
            s.push("a"); s.push("b"); s.push("c");
            return s.pop() + " " + s.pop() + " " + s.pop();
        });
        check("pop on an empty stack returns null", "null null", () -> {
            LockFreeStack<Integer> s = new LockFreeStack<>();
            Integer first = s.pop();
            s.push(1); s.pop();
            return first + " " + s.pop();
        });
        check("two threads pushing lose nothing", "40000 40000", () -> {
            List<Integer> all = pushFromTwoThreads(new LockFreeStack<>(), 20_000);
            return all.size() + " " + new HashSet<>(all).size();
        });
        check("each thread's own values come out newest first", true, () -> {
            List<Integer> all = pushFromTwoThreads(new LockFreeStack<>(), 10_000);
            int[] last = {Integer.MAX_VALUE, Integer.MAX_VALUE};
            for (int v : all) { int t = v / 100_000; if (v >= last[t]) return false; last[t] = v; }
            return true;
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
