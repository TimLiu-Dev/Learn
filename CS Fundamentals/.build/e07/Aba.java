import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicStampedReference;

public class Aba {
    // Nodes are reused (think: an object pool), which is what makes ABA possible on the JVM.
    static final class Node {
        final String value;
        Node next;
        Node(String value) { this.value = value; }
    }

    static String show(Node n) {
        StringBuilder sb = new StringBuilder("[");
        for (Node p = n; p != null; p = p.next) sb.append(p.value).append(p.next != null ? ", " : "");
        return sb.append("]").toString();
    }

    static final AtomicReference<Node> top = new AtomicReference<>();
    static Node pop() { while (true) { Node t = top.get(); if (t == null) return null; if (top.compareAndSet(t, t.next)) return t; } }
    static void push(Node n) { while (true) { Node t = top.get(); n.next = t; if (top.compareAndSet(t, n)) return; } }

    static final AtomicStampedReference<Node> stamped = new AtomicStampedReference<>(null, 0);
    static Node spop() {
        int[] h = new int[1];
        while (true) { Node t = stamped.get(h); if (t == null) return null; if (stamped.compareAndSet(t, t.next, h[0], h[0] + 1)) return t; }
    }
    static void spush(Node n) {
        int[] h = new int[1];
        while (true) { Node t = stamped.get(h); n.next = t; if (stamped.compareAndSet(t, n, h[0], h[0] + 1)) return; }
    }

    public static void main(String[] args) {
        Node a = new Node("A"), b = new Node("B"), c = new Node("C");

        // --- Plain AtomicReference: A -> B -> C
        a.next = b; b.next = c; c.next = null;
        top.set(a);
        Node seen = top.get(), seenNext = seen.next;          // thread 1 starts pop(), reads A and B... and is paused
        pop(); pop(); push(a);                                // thread 2: pops A, pops B, pushes A back: A -> C
        boolean ok = top.compareAndSet(seen, seenNext);       // thread 1 resumes: top is A again, so the CAS succeeds
        System.out.println("plain:   thread 1's CAS succeeded: " + ok + ", stack is now " + show(top.get()));

        // --- AtomicStampedReference: the same script, but every change bumps a stamp
        a.next = b; b.next = c; c.next = null;
        stamped.set(a, 0);
        int[] holder = new int[1];
        Node sSeen = stamped.get(holder), sNext = sSeen.next;
        int sStamp = holder[0];                                       // thread 1 reads A, B, stamp 0
        spop(); spop(); spush(a);                                     // thread 2, as before
        boolean sOk = stamped.compareAndSet(sSeen, sNext, sStamp, sStamp + 1);   // same reference, old stamp
        System.out.println("stamped: thread 1's CAS succeeded: " + sOk + " (stamp is now " + stamped.getStamp()
            + "), so it retries and pops " + spop().value + ", leaving " + show(stamped.getReference()));
    }
}
