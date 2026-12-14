import org.junit.Assert.assertEquals
import org.junit.Test

class OrSetTest {
    private fun synced(vararg items: String): Pair<OrSet, OrSet> {
        val a = OrSet("A"); items.forEach(a::add)
        val b = OrSet("B"); b.merge(a)
        return a to b
    }

    @Test fun `add, remove and add again on one phone`() {
        val a = OrSet("A")
        a.add("milk"); assertEquals(true, a.contains("milk"))
        a.remove("milk"); assertEquals(false, a.contains("milk"))
        a.add("milk"); assertEquals("a removed item can come back", true, a.contains("milk"))
    }

    @Test fun `a remove on one phone reaches the other`() {
        val (a, b) = synced("eggs")
        a.remove("eggs")
        b.merge(a)
        assertEquals("the merge must not resurrect eggs", false, b.contains("eggs"))
        a.merge(b)
        assertEquals(false, a.contains("eggs"))
    }

    @Test fun `concurrent add and remove - the add wins on both phones`() {
        val (a, b) = synced("milk")
        a.remove("milk")
        b.add("milk")
        a.merge(b); b.merge(a)
        assertEquals(true, a.contains("milk"))
        assertEquals(true, b.contains("milk"))
    }

    @Test fun `tags are unique per replica`() {
        val a = OrSet("A")
        a.add("tea"); a.add("tea")
        assertEquals(setOf("A:1", "A:2"), a.adds["tea"])
    }

    @Test fun `merging twice changes nothing`() {
        val (a, b) = synced("milk", "tea")
        b.remove("tea")
        a.merge(b)
        val once = a.adds.toMap() to a.tombstones.toSet()
        a.merge(b)
        assertEquals(once, a.adds.toMap() to a.tombstones.toSet())
    }
}
