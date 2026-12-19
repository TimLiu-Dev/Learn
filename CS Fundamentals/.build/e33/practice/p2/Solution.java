import java.util.ArrayDeque;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Random;

public class Practice {
    static class TwoStackQueue<T> {
        private final ArrayDeque<T> inbox = new ArrayDeque<>();    // used as stacks: push / pop
        private final ArrayDeque<T> outbox = new ArrayDeque<>();
        long moves = 0;                                            // every push and pop on either stack

        void enqueue(T x) {
            inbox.push(x); moves++;
        }

        T dequeue() {
            if (outbox.isEmpty()) {
                if (inbox.isEmpty()) throw new NoSuchElementException("queue is empty");
                while (!inbox.isEmpty()) { outbox.push(inbox.pop()); moves += 2; }   // each element makes this trip once
            }
            moves++;
            return outbox.pop();
        }

        int size() { return inbox.size() + outbox.size(); }
    }

    // CHECKS
    public static void main(String[] args) {
        check("first in, first out", "a b c d 0", () -> {
            TwoStackQueue<String> q = new TwoStackQueue<>();
            q.enqueue("a"); q.enqueue("b"); q.enqueue("c");
            String first = q.dequeue();
            q.enqueue("d");
            return first + " " + q.dequeue() + " " + q.dequeue() + " " + q.dequeue() + " " + q.size();
        });
        check("an empty queue throws NoSuchElementException", "NoSuchElementException", () -> {
            TwoStackQueue<Integer> q = new TwoStackQueue<>();
            q.enqueue(1); q.dequeue();
            try { q.dequeue(); return "no exception"; } catch (NoSuchElementException e) { return "NoSuchElementException"; }
        });
        check("each element costs exactly 4 moves once it has left", 4000L, () -> {
            TwoStackQueue<Integer> q = new TwoStackQueue<>();
            for (int i = 0; i < 1000; i++) q.enqueue(i);
            for (int i = 0; i < 1000; i++) q.dequeue();
            return q.moves;
        });
        check("moves never exceed 4 per enqueue, on random mixes", "ok", () -> {
            Random rnd = new Random(34);
            TwoStackQueue<Integer> q = new TwoStackQueue<>();
            ArrayDeque<Integer> model = new ArrayDeque<>();
            long enqueues = 0;
            for (int i = 0; i < 20_000; i++) {
                if (model.isEmpty() || rnd.nextInt(3) > 0) { q.enqueue(i); model.addLast(i); enqueues++; }
                else if (!model.removeFirst().equals(q.dequeue())) return "wrong order at op " + i;
                if (q.moves > 4 * enqueues) return q.moves + " moves for " + enqueues + " enqueues at op " + i;
            }
            return "ok";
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
