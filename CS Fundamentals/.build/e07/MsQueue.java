import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

public class MsQueue {
    // Michael & Scott (PODC 1996): a linked list with a dummy node; head and tail are both CAS'd.
    static final class Queue<T> {
        private static final class Node<T> {
            final T value;
            final AtomicReference<Node<T>> next = new AtomicReference<>();
            Node(T value) { this.value = value; }
        }
        private final AtomicReference<Node<T>> head, tail;
        final LongAdder helps = new LongAdder();     // times a thread finished someone else's enqueue

        Queue() { Node<T> dummy = new Node<>(null); head = new AtomicReference<>(dummy); tail = new AtomicReference<>(dummy); }

        void offer(T value) {
            Node<T> node = new Node<>(value);
            while (true) {
                Node<T> last = tail.get();
                Node<T> next = last.next.get();
                if (next == null) {
                    if (last.next.compareAndSet(null, node)) {   // step 1: link the node (this is the real enqueue)
                        tail.compareAndSet(last, node);          // step 2: swing tail; fine if someone else already did
                        return;
                    }
                } else {
                    tail.compareAndSet(last, next);              // tail is lagging: help, then retry
                    helps.increment();
                }
            }
        }

        T poll() {
            while (true) {
                Node<T> first = head.get(), last = tail.get(), next = first.next.get();
                if (next == null) return null;                   // only the dummy: empty
                if (first == last) { tail.compareAndSet(last, next); helps.increment(); continue; }   // never let head pass tail
                if (head.compareAndSet(first, next)) return next.value;   // next becomes the new dummy
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Queue<Integer> q = new Queue<>();
        int perProducer = 300_000;
        AtomicInteger consumed = new AtomicInteger();
        List<Thread> threads = new ArrayList<>();
        for (int p = 0; p < 2; p++) {
            final int id = p;
            threads.add(new Thread(() -> { for (int i = 0; i < perProducer; i++) q.offer(id * 1_000_000 + i); }));
        }
        List<List<Integer>> seen = List.of(new ArrayList<>(), new ArrayList<>());
        for (List<Integer> mine : seen) {
            threads.add(new Thread(() -> {
                while (consumed.get() < 2 * perProducer) {
                    Integer v = q.poll();
                    if (v == null) continue;
                    mine.add(v); consumed.incrementAndGet();
                }
            }));
        }
        threads.forEach(Thread::start);
        for (Thread t : threads) t.join();
        // FIFO per producer: each consumer must see each producer's values in increasing order.
        boolean inOrder = true;
        List<Integer> all = new ArrayList<>();
        for (List<Integer> list : seen) {
            int[] last = {-1, -1};
            for (int v : list) { int p = v / 1_000_000; if (v <= last[p]) inOrder = false; last[p] = v; }
            all.addAll(list);
        }
        System.out.println("consumed " + all.size() + " of " + 2 * perProducer + ", all distinct: "
            + (new HashSet<>(all).size() == all.size()) + ", per-producer FIFO: " + inOrder);
        System.out.println("helping steps: " + q.helps.sum());
    }
}
