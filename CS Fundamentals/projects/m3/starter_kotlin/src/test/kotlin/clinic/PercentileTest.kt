package clinic

import kotlin.test.Test
import kotlin.test.assertEquals

class PercentileTest {

    @Test
    fun `nearest rank picks the value at rank ceil(p times n over 100)`() {
        val values = listOf(50, 10, 40, 20, 30) // sorted: 10 20 30 40 50

        assertEquals(30, percentile(values, 50)) // rank ceil(2.5) = 3
        assertEquals(50, percentile(values, 95)) // rank ceil(4.75) = 5
    }

    @Test
    fun `when p times n is a multiple of 100 the rank is exact`() {
        assertEquals(10, percentile(listOf(20, 10), 50)) // rank 1, not 2
    }
}
