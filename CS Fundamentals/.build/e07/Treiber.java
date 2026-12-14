import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

public class Treiber {
    // Treiber's stack (IBM, 1986): one AtomicReference to an immutable node; every change is one CAS on top.
    static final class TreiberStack<T> {
        private record Node<T>(T value, Node<T> next) {}
        private final AtomicReference<Node<T>> top = new AtomicReference<>();
        final LongAdder retries = new LongAdder();

        void push(T value) {
            while (true) {
                Node<T> old = top.get();
                if (top.compareAndSet(old, new Node<>(value, old))) return;   // a fresh node each time: no ABA (GC keeps old alive)
                retries.increment();
            }
        }

        T pop() {
            while (true) {
                Node<T> old = top.get();
                if (old == null) return null;
                if (top.compareAndSet(old, old.next())) return old.value();
                retries.increment();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        TreiberStack<Integer> stack = new TreiberStack<>();
        int threads = 4, perThread = 200_000;
        CountDownLatch start = new CountDownLatch(1);
        List<List<Integer>> popped = new ArrayList<>();
        List<Thread> workers = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            List<Integer> mine = new ArrayList<>();
            popped.add(mine);
            final int id = t;
            Thread w = new Thread(() -> {
                try { start.await(); } catch (InterruptedException e) { return; }   // line everyone up, then go at once
                for (int i = 0; i < perThread; i++) {
                    stack.push(id * 1_000_000 + i);
                    if (i % 2 == 1) { Integer v = stack.pop(); if (v != null) mine.add(v); }
                }
            });
            workers.add(w);
            w.start();
        }
        start.countDown();
        for (Thread w : workers) w.join();
        List<Integer> all = new ArrayList<>();
        popped.forEach(all::addAll);
        int during = all.size();
        for (Integer v; (v = stack.pop()) != null; ) all.add(v);
        Set<Integer> expected = new HashSet<>();
        for (int t = 0; t < threads; t++) for (int i = 0; i < perThread; i++) expected.add(t * 1_000_000 + i);
        System.out.println("pushed " + threads * perThread + ", popped during run " + during + ", drained after " + (all.size() - during));
        System.out.println("every value exactly once: " + (all.size() == expected.size() && new HashSet<>(all).equals(expected)));
        System.out.println("CAS retries: " + stack.retries.sum());
    }
}
