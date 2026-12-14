import org.junit.Assert.*
import org.junit.Test
import java.util.Random

fun shape(n: Node?): String = when {
    n == null -> "."
    n.left == null && n.right == null -> "${n.key}"
    else -> "(${shape(n.left)} ${n.key} ${shape(n.right)})"
}
fun height(n: Node?): Int = if (n == null) 0 else 1 + maxOf(height(n.left), height(n.right))

// Invariant checker: BST order on keys, min-heap order on priorities.
fun verify(n: Node?, lo: Int = Int.MIN_VALUE, hi: Int = Int.MAX_VALUE) {
    if (n == null) return
    assertTrue("order broken at ${n.key}", n.key in (lo + 1) until hi)
    n.left?.let { assertTrue("heap broken: ${it.key} sits below ${n.key}", it.priority >= n.priority) }
    n.right?.let { assertTrue("heap broken: ${it.key} sits below ${n.key}", it.priority >= n.priority) }
    verify(n.left, lo, n.key); verify(n.right, n.key, hi)
}

fun build(pairs: List<Pair<Int, Int>>): Node? { var r: Node? = null; for ((k, p) in pairs) r = insert(r, k, p); return r }

class TreapTest {
    @Test fun `the smallest priority ends at the root`() {
        val root = build(listOf(1 to 50, 2 to 30, 3 to 10))
        assertEquals("((1 2 .) 3 .)", shape(root))
        verify(root)
    }

    @Test fun `a left child is rotated up too`() {
        val root = build(listOf(3 to 50, 2 to 30, 1 to 10))
        assertEquals("(. 1 (. 2 3))", shape(root))
    }

    @Test fun `the shape is the BST built in priority order`() {
        val root = build(listOf(1 to 40, 2 to 70, 3 to 20, 4 to 10, 5 to 60, 6 to 30, 7 to 50))
        assertEquals("(((. 1 2) 3 .) 4 (5 6 7))", shape(root))
    }

    @Test fun `sorted keys with random priorities stay shallow`() {
        val rnd = Random(42)
        val root = build((1..2000).map { it to rnd.nextInt() })
        verify(root)
        assertTrue("height ${height(root)} for 2000 sorted keys", height(root) < 40)
    }
}
