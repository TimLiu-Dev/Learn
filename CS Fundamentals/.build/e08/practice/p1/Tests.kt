import org.junit.Assert.*
import org.junit.Test

fun build(vararg ks: Int): Node? { var r: Node? = null; for (k in ks) r = insert(r, k); return r }

class PathCopyTest {
    @Test fun `the new version has the key and the old one does not`() {
        val v1 = build(50, 30, 70)
        val v2 = insert(v1, 40)
        assertEquals(listOf(30, 50, 70), keys(v1))
        assertEquals(listOf(30, 40, 50, 70), keys(v2))
    }

    @Test fun `the untouched subtree is shared, not copied`() {
        val v1 = build(50, 30, 70, 60, 80)
        val v2 = insert(v1, 20)
        assertNotSame("the root is on the path, so it must be a new node", v1, v2)
        assertSame("50's right subtree wasn't touched, so v2 should reuse it", v1!!.right, v2.right)
    }

    @Test fun `only the path is new`() {
        val v1 = build(50, 30, 70, 20, 40, 60, 80)
        val v2 = insert(v1, 45)                                  // path: 50 -> 30 -> 40
        assertSame("20 is off the path", v1!!.left!!.left, v2.left!!.left)
        assertNotSame("40 is on the path", v1.left!!.right, v2.left!!.right)
        assertSame("70's whole subtree is off the path", v1.right, v2.right)
    }

    @Test fun `inserting a key that is already there changes nothing`() {
        val v1 = build(50, 30, 70)
        assertSame(v1, insert(v1, 30))
    }
}
