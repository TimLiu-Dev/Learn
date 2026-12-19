import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class FreivaldsTest {
    private fun random(n: Int, rnd: Random) = Array(n) { LongArray(n) { rnd.nextInt(21) - 10L } }
    private fun product(a: Array<LongArray>, b: Array<LongArray>) =
        Array(a.size) { i -> LongArray(a.size) { j -> a.indices.sumOf { k -> a[i][k] * b[k][j] } } }

    @Test fun `mulVec multiplies a matrix by a vector`() {
        val m = arrayOf(longArrayOf(1, 2), longArrayOf(3, 4))
        assertArrayEquals(longArrayOf(5, 11), mulVec(m, longArrayOf(1, 2)))
    }

    @Test fun `a true product always passes`() {
        val rnd = Random(35)
        repeat(30) {
            val a = random(12, rnd); val b = random(12, rnd)
            assertTrue("case $it", probablyEqual(a, b, product(a, b), 20, rnd))
        }
    }

    @Test fun `one wrong entry is caught by 30 trials`() {
        val rnd = Random(36)
        repeat(30) {
            val a = random(12, rnd); val b = random(12, rnd); val c = product(a, b)
            c[rnd.nextInt(12)][rnd.nextInt(12)] += 1
            assertFalse("case $it: a wrong C passed 30 trials", probablyEqual(a, b, c, 30, rnd))
        }
    }

    @Test fun `an error that cancels in a row sum is still caught`() {
        val rnd = Random(37)
        val a = random(8, rnd); val b = random(8, rnd); val c = product(a, b)
        c[3][1] += 5; c[3][6] -= 5
        assertFalse("C is wrong in two entries of row 3 that add up to zero", probablyEqual(a, b, c, 30, rnd))
    }

    @Test fun `a single trial misses one wrong entry about half the time`() {
        val rnd = Random(38)
        val a = random(10, rnd); val b = random(10, rnd); val c = product(a, b)
        c[2][7] += 1
        val misses = (1..2000).count { freivaldsOnce(a, b, c, rnd) }
        assertTrue("$misses misses in 2000 single trials; the proof says about 1000", misses in 900..1100)
    }
}
