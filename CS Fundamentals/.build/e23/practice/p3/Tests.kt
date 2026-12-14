import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PruneTest {
    // ts zone maps of four row groups, written in time order, plus one group of nothing but nulls
    private val groups = listOf(
        Stats(100, 199, 0, 1000), Stats(200, 299, 0, 1000), Stats(300, 399, 5, 1000),
        Stats(0, 0, 1000, 1000), Stats(400, 499, 0, 1000),
    )

    @Test fun `equality reads only the group whose range holds the value`() {
        assertEquals(listOf(1), groupsToRead(groups, "=", 250))
        assertEquals(listOf(0), groupsToRead(groups, "=", 199))
        assertEquals(emptyList<Int>(), groupsToRead(groups, "=", 50))
    }

    @Test fun `a range keeps every group that overlaps it, even partly`() {
        assertEquals(listOf(0, 1), groupsToRead(groups, "<", 250))
        assertEquals(listOf(2, 4), groupsToRead(groups, ">", 350))
    }

    @Test fun `strict and non-strict bounds differ at the edge`() {
        assertEquals(listOf(0), groupsToRead(groups, "<", 200))
        assertEquals(listOf(0, 1), groupsToRead(groups, "<=", 200))
        assertEquals(listOf(4), groupsToRead(groups, ">", 399))
        assertEquals(listOf(2, 4), groupsToRead(groups, ">=", 399))
    }

    @Test fun `a group of only nulls is never read`() {
        assertFalse(mayMatch(Stats(0, 0, 1000, 1000), "=", 0))
        assertTrue("some nulls are fine", mayMatch(Stats(300, 399, 5, 1000), "=", 300))
    }
}
