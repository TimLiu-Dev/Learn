import java.util.ArrayDeque
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.random.Random

// ---------- the structure ----------
interface Stack<T> { fun push(v: T): Boolean; fun pop(): T? }

// Lock-free and bounded: each node remembers the stack's size, so one CAS updates value AND size together.
class BoundedStack<T>(private val capacity: Int) : Stack<T> {
    private class Node<T>(val value: T, val next: Node<T>?, val size: Int)
    private val top = AtomicReference<Node<T>?>(null)

    override fun push(v: T): Boolean {
        while (true) {
            val old = top.get()
            val size = old?.size ?: 0
            if (size == capacity) return false                       // full: decided from the same snapshot we CAS against
            if (top.compareAndSet(old, Node(v, old, size + 1))) return true
        }
    }

    override fun pop(): T? {
        while (true) {
            val old = top.get() ?: return null
            if (top.compareAndSet(old, old.next)) return old.value
        }
    }

    fun size() = top.get()?.size ?: 0
}

class LockedStack<T>(private val capacity: Int) : Stack<T> {     // the baseline for the benchmark
    private val items = ArrayDeque<T>()
    @Synchronized override fun push(v: T) = if (items.size == capacity) false else { items.push(v); true }
    @Synchronized override fun pop(): T? = items.pollFirst()
}

// ---------- 1. jcstress-style litmus tests: two actors race, we count every outcome ----------
// Both actors sweep the same array of fresh states at full speed, so they meet on the same state often.
fun <S> litmus(name: String, rounds: Int, setup: () -> S, actor1: (S) -> Any?, actor2: (S) -> Any?,
               observe: (S) -> Any?, acceptable: Set<String>) {
    val outcomes = sortedMapOf<String, Int>()
    repeat(rounds / 10_000) {
        val states = List(10_000) { setup() }
        val r1 = arrayOfNulls<Any>(states.size); val r2 = arrayOfNulls<Any>(states.size)
        val barrier = CyclicBarrier(2)
        val t1 = thread { barrier.await(); for (i in states.indices) r1[i] = actor1(states[i]) }
        val t2 = thread { barrier.await(); for (i in states.indices) r2[i] = actor2(states[i]) }
        t1.join(); t2.join()
        for (i in states.indices) outcomes.merge("${r1[i]}, ${r2[i]}, ${observe(states[i])}", 1, Int::plus)
    }
    println(name)
    for ((o, n) in outcomes) println("  %-24s %7d  %s".format(o, n, if (o in acceptable) "ACCEPTABLE" else "FORBIDDEN"))
}

// ---------- 2. randomized stress: random programs, then check invariants ----------
fun stress(rounds: Int, seed: Long): Int {
    val rnd = Random(seed)
    var failures = 0
    var nextValue = 0
    repeat(rounds) {
        val capacity = rnd.nextInt(1, 9)
        val stack = BoundedStack<Int>(capacity)
        val threads = rnd.nextInt(2, 5)
        val programs = List(threads) { List(rnd.nextInt(1, 50)) { if (rnd.nextBoolean()) nextValue++ else -1 } }  // -1 = pop
        val pushed = List(threads) { ArrayList<Int>() }
        val popped = List(threads) { ArrayList<Int>() }
        val barrier = CyclicBarrier(threads)
        List(threads) { t ->
            thread {
                barrier.await()
                for (op in programs[t]) {
                    if (op >= 0) { if (stack.push(op)) pushed[t] += op } else stack.pop()?.let { popped[t] += it }
                }
            }
        }.forEach { it.join() }
        val sizeField = stack.size()
        val left = generateSequence { stack.pop() }.toList()
        val out = popped.flatten() + left
        val ok = left.size <= capacity && sizeField == left.size &&        // never over capacity; size field honest
            out.size == out.toSet().size &&                                // nothing popped twice
            out.toSet() == pushed.flatten().toSet()                        // nothing lost, nothing invented
        if (!ok) failures++
    }
    return failures
}

// ---------- 3. contention benchmark ----------
fun bench(stack: Stack<Int>, threads: Int): Long {
    val start = System.nanoTime()
    List(threads) { thread { repeat(1_000_000) { stack.push(it); stack.pop() } } }.forEach { it.join() }
    return (System.nanoTime() - start) / 1_000_000
}

fun main() {
    litmus("two pushes race for the last slot (capacity 1): r1, r2, top", 1_000_000,
        { BoundedStack<Int>(1) }, { it.push(1) }, { it.push(2) }, { it.pop() },
        setOf("true, false, 1", "false, true, 2"))
    litmus("pop races push on [0] (capacity 2): popped, pushed, what's left", 1_000_000,
        { BoundedStack<Int>(2).apply { push(0) } }, { it.pop() }, { it.push(5) },
        { s -> "size ${s.size()} " + generateSequence { s.pop() }.toList() }, setOf("0, true, size 1 [5]", "5, true, size 1 [0]"))
    println("randomized stress: 2000 rounds, ${stress(2000, 42)} failed")

    bench(BoundedStack(1024), 4); bench(LockedStack(1024), 4)              // warm-up
    println("threads  lock-free  synchronized   (median ms, threads x 1M push+pop)")
    for (threads in listOf(1, 2, 4, 8)) {
        val lf = List(3) { bench(BoundedStack(1024), threads) }.sorted()[1]
        val lk = List(3) { bench(LockedStack(1024), threads) }.sorted()[1]
        println("%7d  %9d  %12d".format(threads, lf, lk))
    }
}
