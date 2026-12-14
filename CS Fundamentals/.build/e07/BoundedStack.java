import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

public class BoundedStack {
    // ---------- the structure ----------
    interface Stack<T> { boolean push(T v); T pop(); }

    // Lock-free and bounded: each node remembers the stack's size, so one CAS updates value AND size together.
    static final class LockFree<T> implements Stack<T> {
        private record Node<T>(T value, Node<T> next, int size) {}
        private final AtomicReference<Node<T>> top = new AtomicReference<>();
        private final int capacity;
        LockFree(int capacity) { this.capacity = capacity; }

        public boolean push(T v) {
            while (true) {
                Node<T> old = top.get();
                int size = old == null ? 0 : old.size();
                if (size == capacity) return false;                    // full: decided from the same snapshot we CAS against
                if (top.compareAndSet(old, new Node<>(v, old, size + 1))) return true;
            }
        }

        public T pop() {
            while (true) {
                Node<T> old = top.get();
                if (old == null) return null;
                if (top.compareAndSet(old, old.next())) return old.value();
            }
        }

        int size() { Node<T> t = top.get(); return t == null ? 0 : t.size(); }
    }

    static final class Locked<T> implements Stack<T> {          // the baseline for the benchmark
        private final ArrayDeque<T> items = new ArrayDeque<>();
        private final int capacity;
        Locked(int capacity) { this.capacity = capacity; }
        public synchronized boolean push(T v) { if (items.size() == capacity) return false; items.push(v); return true; }
        public synchronized T pop() { return items.pollFirst(); }
    }

    static List<Integer> drain(LockFree<Integer> s) {
        List<Integer> out = new ArrayList<>();
        for (Integer v; (v = s.pop()) != null; ) out.add(v);
        return out;
    }

    static void await(CyclicBarrier b) {
        try { b.await(); } catch (Exception e) { throw new RuntimeException(e); }
    }

    // ---------- 1. jcstress-style litmus tests: two actors race, we count every outcome ----------
    // Both actors sweep the same array of fresh states at full speed, so they meet on the same state often.
    static <S> void litmus(String name, int rounds, Supplier<S> setup, Function<S, Object> actor1, Function<S, Object> actor2,
                           Function<S, Object> observe, Set<String> acceptable) throws InterruptedException {
        Map<String, Integer> outcomes = new TreeMap<>();
        for (int batch = 0; batch < rounds / 10_000; batch++) {
            List<S> states = new ArrayList<>();
            for (int i = 0; i < 10_000; i++) states.add(setup.get());
            Object[] r1 = new Object[states.size()], r2 = new Object[states.size()];
            CyclicBarrier barrier = new CyclicBarrier(2);
            Thread t1 = new Thread(() -> { await(barrier); for (int i = 0; i < states.size(); i++) r1[i] = actor1.apply(states.get(i)); });
            Thread t2 = new Thread(() -> { await(barrier); for (int i = 0; i < states.size(); i++) r2[i] = actor2.apply(states.get(i)); });
            t1.start(); t2.start(); t1.join(); t2.join();
            for (int i = 0; i < states.size(); i++) outcomes.merge(r1[i] + ", " + r2[i] + ", " + observe.apply(states.get(i)), 1, Integer::sum);
        }
        System.out.println(name);
        outcomes.forEach((o, n) -> System.out.printf("  %-24s %7d  %s%n", o, n, acceptable.contains(o) ? "ACCEPTABLE" : "FORBIDDEN"));
    }

    // ---------- 2. randomized stress: random programs, then check invariants ----------
    static int stress(int rounds, long seed) throws InterruptedException {
        Random rnd = new Random(seed);
        int failures = 0, nextValue = 0;
        for (int round = 0; round < rounds; round++) {
            int capacity = 1 + rnd.nextInt(8);
            LockFree<Integer> stack = new LockFree<>(capacity);
            int threads = 2 + rnd.nextInt(3);
            List<int[]> programs = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                int[] ops = new int[1 + rnd.nextInt(49)];
                for (int k = 0; k < ops.length; k++) ops[k] = rnd.nextBoolean() ? nextValue++ : -1;   // -1 = pop
                programs.add(ops);
            }
            List<List<Integer>> pushed = new ArrayList<>(), popped = new ArrayList<>();
            List<Thread> workers = new ArrayList<>();
            CyclicBarrier barrier = new CyclicBarrier(threads);
            for (int t = 0; t < threads; t++) {
                List<Integer> myPushed = new ArrayList<>(), myPopped = new ArrayList<>();
                pushed.add(myPushed); popped.add(myPopped);
                int[] ops = programs.get(t);
                Thread w = new Thread(() -> {
                    await(barrier);
                    for (int op : ops) {
                        if (op >= 0) { if (stack.push(op)) myPushed.add(op); }
                        else { Integer v = stack.pop(); if (v != null) myPopped.add(v); }
                    }
                });
                workers.add(w); w.start();
            }
            for (Thread w : workers) w.join();
            int sizeField = stack.size();
            List<Integer> left = drain(stack);
            List<Integer> out = new ArrayList<>(left);
            popped.forEach(out::addAll);
            Set<Integer> pushedAll = new HashSet<>();
            pushed.forEach(pushedAll::addAll);
            boolean ok = left.size() <= capacity && sizeField == left.size()     // never over capacity; size field honest
                && out.size() == new HashSet<>(out).size()                         // nothing popped twice
                && new HashSet<>(out).equals(pushedAll);                           // nothing lost, nothing invented
            if (!ok) failures++;
        }
        return failures;
    }

    // ---------- 3. contention benchmark ----------
    static long bench(Stack<Integer> stack, int threads) throws InterruptedException {
        List<Thread> ts = new ArrayList<>();
        for (int t = 0; t < threads; t++) ts.add(new Thread(() -> { for (int i = 0; i < 1_000_000; i++) { stack.push(i); stack.pop(); } }));
        long start = System.nanoTime();
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
        return (System.nanoTime() - start) / 1_000_000;
    }

    static long median3(Supplier<Stack<Integer>> make, int threads) throws InterruptedException {
        long[] r = {bench(make.get(), threads), bench(make.get(), threads), bench(make.get(), threads)};
        java.util.Arrays.sort(r);
        return r[1];
    }

    public static void main(String[] args) throws InterruptedException {
        litmus("two pushes race for the last slot (capacity 1): r1, r2, top", 1_000_000,
            () -> new LockFree<Integer>(1), s -> s.push(1), s -> s.push(2), s -> s.pop(),
            Set.of("true, false, 1", "false, true, 2"));
        litmus("pop races push on [0] (capacity 2): popped, pushed, what's left", 1_000_000,
            () -> { LockFree<Integer> s = new LockFree<>(2); s.push(0); return s; }, s -> s.pop(), s -> s.push(5),
            s -> "size " + s.size() + " " + drain(s), Set.of("0, true, size 1 [5]", "5, true, size 1 [0]"));
        System.out.println("randomized stress: 2000 rounds, " + stress(2000, 42) + " failed");

        bench(new LockFree<>(1024), 4); bench(new Locked<>(1024), 4);          // warm-up
        System.out.println("threads  lock-free  synchronized   (median ms, threads x 1M push+pop)");
        for (int threads : new int[] {1, 2, 4, 8}) {
            System.out.printf("%7d  %9d  %12d%n", threads, median3(() -> new LockFree<>(1024), threads), median3(() -> new Locked<>(1024), threads));
        }
    }
}
