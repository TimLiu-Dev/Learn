import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

// returns the scripted numbers in order, whatever the bound
class Script(private vararg val xs: Int) : Random() {
    private var i = 0
    override fun nextInt(bound: Int) = xs[i++]
}

class AllocateTest {
    @Test fun `every ball lands somewhere`() {
        assertEquals(1000, allocate(1000, 100, 2, Random(1)).sum())
    }

    @Test fun `one choice follows the draws`() {
        assertEquals("1 0 2", allocate(3, 3, 1, Script(2, 0, 2)).joinToString(" "))
    }

    @Test fun `two choices pick the lighter bin and ties keep the first draw`() {
        // draws per ball: (1,1) (1,2) (0,1) (2,0)
        assertEquals("1 1 2", allocate(4, 3, 2, Script(1, 1, 1, 2, 0, 1, 2, 0)).joinToString(" "))
    }

    @Test fun `two choices flatten the worst bin`() {
        val one = allocate(100_000, 100_000, 1, Random(5)).max()
        val two = allocate(100_000, 100_000, 2, Random(5)).max()
        assertTrue("max load: one choice $one, two choices $two", two < one && two <= 5)
    }
}
