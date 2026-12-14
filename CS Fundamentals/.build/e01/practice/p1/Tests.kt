import org.junit.Assert.*
import org.junit.Test
import java.util.Random
import kotlin.math.abs

fun build(keys: Iterable<Int>): Node? { var r: Node? = null; for (k in keys) r = insert(r, k); return r }

fun shape(n: Node?): String = when {
    n == null -> "."
    n.left == null && n.right == null -> "${n.key}"
    else -> "(${shape(n.left)} ${n.key} ${shape(n.right)})"
}

// Invariant checker: order, stored heights, balance. Returns the height.
fun verify(n: Node?, lo: Int = Int.MIN_VALUE, hi: Int = Int.MAX_VALUE): Int {
    if (n == null) return 0
    assertTrue("order broken at ${n.key}", n.key in (lo + 1) until hi)
    val hl = verify(n.left, lo, n.key)
    val hr = verify(n.right, n.key, hi)
    assertEquals("stored height at ${n.key}", 1 + maxOf(hl, hr), n.height)
    assertTrue("unbalanced at ${n.key}: left $hl, right $hr in ${shape(n)}", abs(hl - hr) <= 1)
    return n.height
}

class AvlTest {
    @Test fun `the single-rotation cases end as a perfect tree`() {
        assertEquals("LL: insert 3 2 1", "(1 2 3)", shape(build(listOf(3, 2, 1))))
        assertEquals("RR: insert 1 2 3", "(1 2 3)", shape(build(listOf(1, 2, 3))))
    }

    @Test fun `the double-rotation cases end as a perfect tree`() {
        assertEquals("LR: insert 3 1 2", "(1 2 3)", shape(build(listOf(3, 1, 2))))
        assertEquals("RL: insert 1 3 2", "(1 2 3)", shape(build(listOf(1, 3, 2))))
    }

    @Test fun `a double rotation deeper in the tree`() {
        assertEquals("((10 20 25) 30 (. 50 70))", shape(build(listOf(50, 20, 70, 10, 30, 25))))
    }

    @Test fun `1023 sorted keys give height 10`() {
        assertEquals(10, verify(build(1..1023)))
    }

    @Test fun `random inserts keep every invariant`() {
        val rnd = Random(7)
        val root = build(List(2000) { rnd.nextInt(10_000) })
        verify(root)
    }
}
