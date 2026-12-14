import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.AtomicStampedReference

// Nodes are reused (think: an object pool), which is what makes ABA possible on the JVM.
class Node(val value: String) { var next: Node? = null }

fun show(n: Node?): String = generateSequence(n) { it.next }.joinToString(", ", "[", "]") { it.value }

fun main() {
    val a = Node("A"); val b = Node("B"); val c = Node("C")

    // --- Plain AtomicReference: A -> B -> C
    a.next = b; b.next = c; c.next = null
    val top = AtomicReference<Node?>(a)
    fun pop(): Node? { while (true) { val t = top.get() ?: return null; if (top.compareAndSet(t, t.next)) return t } }
    fun push(n: Node) { while (true) { val t = top.get(); n.next = t; if (top.compareAndSet(t, n)) return } }

    val seen = top.get()!!; val seenNext = seen.next      // thread 1 starts pop(), reads A and B... and is paused
    pop(); pop(); push(a)                                 // thread 2: pops A, pops B, pushes A back: A -> C
    val ok = top.compareAndSet(seen, seenNext)            // thread 1 resumes: top is A again, so the CAS succeeds
    println("plain:   thread 1's CAS succeeded: $ok, stack is now ${show(top.get())}")

    // --- AtomicStampedReference: the same script, but every change bumps a stamp
    a.next = b; b.next = c; c.next = null
    val stamped = AtomicStampedReference<Node?>(a, 0)
    fun spop(): Node? {
        val h = IntArray(1)
        while (true) { val t = stamped.get(h) ?: return null; if (stamped.compareAndSet(t, t.next, h[0], h[0] + 1)) return t }
    }
    fun spush(n: Node) {
        val h = IntArray(1)
        while (true) { val t = stamped.get(h); n.next = t; if (stamped.compareAndSet(t, n, h[0], h[0] + 1)) return }
    }
    val holder = IntArray(1)
    val sSeen = stamped.get(holder)!!; val sNext = sSeen.next; val sStamp = holder[0]   // thread 1 reads A, B, stamp 0
    spop(); spop(); spush(a)                                                          // thread 2, as before
    val sOk = stamped.compareAndSet(sSeen, sNext, sStamp, sStamp + 1)                 // same reference, old stamp
    println("stamped: thread 1's CAS succeeded: $sOk (stamp is now ${stamped.stamp}), so it retries and pops ${spop()!!.value}, leaving ${show(stamped.reference)}")
}
