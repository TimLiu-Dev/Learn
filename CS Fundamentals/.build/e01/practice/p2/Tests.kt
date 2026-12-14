import org.junit.Assert.*
import org.junit.Test

fun build(keys: List<String>) = Llrb().also { t -> keys.forEach { t.put(it) } }

// Invariant checker. Returns the black height (the height of the 2-3 tree).
fun verify(n: Node?): Int {
    if (n == null) return 0
    assertFalse("red right link at ${n.key}", isRed(n.right))
    assertFalse("two reds in a row at ${n.key}", isRed(n) && isRed(n.left))
    val bl = verify(n.left)
    val br = verify(n.right)
    assertEquals("black links left vs right of ${n.key}", bl, br)
    return bl + if (isRed(n)) 0 else 1
}

fun height(n: Node?): Int = if (n == null) 0 else 1 + maxOf(height(n.left), height(n.right))

// The 2-3 tree, level by level: a red left child joins its parent's node.
fun twoThree(root: Node?): String {
    val levels = mutableListOf<String>()
    var level = listOfNotNull(root)
    while (level.isNotEmpty()) {
        val next = mutableListOf<Node>()
        levels += level.joinToString(" ") { n ->
            val l = n.left
            if (isRed(l)) { next += listOfNotNull(l!!.left, l.right, n.right); "[${l.key} ${n.key}]" }
            else { next += listOfNotNull(n.left, n.right); "[${n.key}]" }
        }
        level = next
    }
    return levels.joinToString(" | ")
}

class LlrbTest {
    @Test fun `two keys make one 3-node`() {
        assertEquals("[A B]", twoThree(build(listOf("A", "B")).root))
    }

    @Test fun `a third key splits the 3-node`() {
        assertEquals("[B] | [A] [C]", twoThree(build(listOf("A", "B", "C")).root))
    }

    @Test fun `descending keys split too`() {
        assertEquals("[B] | [A] [C]", twoThree(build(listOf("C", "B", "A")).root))
    }

    @Test fun `the algs4 trace builds the book's tree`() {
        val t = build("S E A R C H X M P L".split(" "))
        assertEquals("[M] | [E] [R] | [A C] [H L] [P] [S X]", twoThree(t.root))
    }

    @Test fun `sorted inserts keep every invariant`() {
        val keys = (1000..2999).map { "k$it" }                 // 2,000 keys in sorted order
        val t = build(keys)
        val blackHeight = verify(t.root)
        assertTrue("height ${height(t.root)} should be at most 2 x $blackHeight", height(t.root) <= 2 * blackHeight)
    }
}
