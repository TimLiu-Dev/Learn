import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartitionTest {
    @Test fun `the same key always lands in the same partition`() {
        assertEquals(partitionFor("ana", 3), partitionFor("ana", 3))
        assertEquals("ana has hashCode ${"ana".hashCode()}", Math.floorMod("ana".hashCode(), 3), partitionFor("ana", 3))
    }

    @Test fun `negative hash codes still give a valid partition`() {
        for (key in listOf("polygenelubricants", "zzzzzzzz", "ana", "")) {
            val p = partitionFor(key, 3)
            assertTrue("\"$key\" (hashCode ${key.hashCode()}) went to partition $p", p in 0 until 3)
        }
    }

    @Test fun `partitions go round-robin over sorted members`() {
        assertEquals(mapOf("c1" to listOf(0, 2), "c2" to listOf(1)), assign(3, listOf("c2", "c1")))
    }

    @Test fun `a member with nothing to do still appears`() {
        assertEquals(mapOf("a" to listOf(0), "b" to listOf(1), "c" to emptyList<Int>()), assign(2, listOf("c", "b", "a")))
    }

    @Test fun `every partition has exactly one owner`() {
        val owned = assign(7, listOf("x", "y", "z")).values.flatten().sorted()
        assertEquals((0 until 7).toList(), owned)
    }
}
