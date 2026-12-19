import org.junit.Assert.assertEquals
import org.junit.Test

class MasterTest {
    @Test fun `direct follows the recurrence`() {
        assertEquals("mergesort-shaped 2T(n/2) + n at n = 8", 32L, direct(2, 2, 1, 8))
        assertEquals("binary-search-shaped T(n/2) + 1 at n = 1024", 11L, direct(1, 2, 0, 1024))
        assertEquals("3T(n/3) + n^2 at n = 9", 9L * 9 + 3 * 9 + 9, direct(3, 3, 2, 9))
    }

    @Test fun `the level sum equals the recurrence`() {
        for ((a, b, d) in listOf(Triple(2, 2, 1), Triple(3, 2, 1), Triple(7, 2, 2), Triple(1, 2, 1), Triple(4, 2, 2), Triple(9, 3, 2), Triple(1, 3, 0))) {
            var n = 1L
            repeat(9) {
                assertEquals("a=$a b=$b d=$d n=$n", direct(a, b, d, n), levelSum(a, b, d, n))
                n *= b
            }
        }
    }

    @Test fun `the three cases`() {
        assertEquals("2T(n/2) + n^2", "root", masterCase(2, 2, 2))
        assertEquals("2T(n/2) + n, mergesort", "equal", masterCase(2, 2, 1))
        assertEquals("7T(n/2) + n^2, Strassen", "leaves", masterCase(7, 2, 2))
        assertEquals("T(n/2) + 1, binary search", "equal", masterCase(1, 2, 0))
    }

    @Test fun `exact ties are spotted even where logarithms round`() {
        assertEquals("9T(n/3) + n^2: 9 = 3^2", "equal", masterCase(9, 3, 2))
        assertEquals("1000T(n/10) + n^3: 1000 = 10^3", "equal", masterCase(1000, 10, 3))
        assertEquals("27T(n/3) + n^3: 27 = 3^3", "equal", masterCase(27, 3, 3))
    }
}
