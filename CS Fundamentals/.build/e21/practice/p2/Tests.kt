import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionChainTest {
    private fun chain() = mutableListOf(Version(100, 1, 4), Version(150, 4, 7), Version(180, 7))

    @Test fun `visibility is begin inclusive, end exclusive`() {
        val v = Version(150, 4, 7)
        assertTrue("a snapshot at 4 sees what committed at 4", visible(v, 4))
        assertTrue("snapshot 6", visible(v, 6))
        assertFalse("at 7 it has been replaced", visible(v, 7))
        assertFalse("at 3 it didn't exist yet", visible(v, 3))
    }

    @Test fun `each snapshot reads its own version`() {
        val c = chain()
        assertEquals(listOf(100, 150, 150, 180), listOf(3L, 4L, 6L, 99L).map { read(c, it) })
        assertNull("before the first commit", read(c, 0))
    }

    @Test fun `a commit closes the old version and appends the new one`() {
        val c = chain()
        assertTrue(install(c, 200, commitTs = 9, start = 8))
        assertEquals("old version now ends at 9", 9L, c[2].end)
        assertEquals(200, read(c, 9))
        assertEquals("a snapshot at 8 still sees 180", 180, read(c, 8))
    }

    @Test fun `first committer wins`() {
        val c = chain()
        assertFalse("180 was committed at 7, after my start at 5", install(c, 999, commitTs = 9, start = 5))
        assertEquals("nothing changed", 3, c.size)
        assertEquals(INF, c[2].end)
    }

    @Test fun `vacuum removes only what no snapshot can see`() {
        val c = chain()
        assertEquals("horizon 5: only 100 is dead", 1, vacuum(c, 5))
        assertEquals("horizon 7: 150 is dead too", 1, vacuum(c, 7))
        assertEquals("the current version always survives", listOf(180), c.map { it.value })
    }
}
