import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EncodingTest {
    @Test fun `runs of equal neighbours`() {
        assertEquals(listOf(1 to 2, 2 to 3, 1 to 1), rle(intArrayOf(1, 1, 2, 2, 2, 1)))
        assertEquals(emptyList<Pair<Int, Int>>(), rle(intArrayOf()))
    }

    @Test fun `unrle undoes rle`() {
        val column = intArrayOf(3, 3, 3, 0, 7, 7, 3)
        assertArrayEquals(column, unrle(rle(column)))
    }

    @Test fun `sorting turns many runs into few`() {
        val column = intArrayOf(2, 0, 1, 0, 2, 1, 0, 2)
        assertEquals(8, rle(column).size)
        assertEquals(3, rle(column.sortedArray()).size)
    }

    @Test fun `bit widths at the edges`() {
        assertEquals(listOf(0, 1, 2, 8, 9, 17), listOf(0L, 1L, 3L, 255L, 256L, 100_000L).map(::bitsNeeded))
    }

    @Test fun `frame of reference stores offsets from the block minimum`() {
        assertEquals(1000L to 4, frameOfReference(longArrayOf(1000, 1003, 1015, 1007)))
        assertEquals(42L to 0, frameOfReference(longArrayOf(42, 42, 42)))
    }

    @Test fun `packed size counts the header and rounds up`() {
        assertEquals(9L + 2, packedBytes(longArrayOf(1000, 1003, 1015, 1007)))   // 4 values x 4 bits = 2 bytes
        assertEquals(9L, packedBytes(longArrayOf(42, 42, 42)))                    // width 0: no offsets at all
        assertEquals(9L + 1, packedBytes(longArrayOf(5, 6, 5)))                   // 3 bits round up to 1 byte
    }
}
