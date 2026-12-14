import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class ColumnsTest {
    private val rows = listOf(
        Sale("NZ", "view", 0), Sale("US", "purchase", 500), Sale("NZ", "purchase", 120),
        Sale("DE", "view", 0), Sale("NZ", "purchase", 80), Sale("US", "view", 0),
    )

    @Test fun `codes are given in first-seen order`() {
        val c = toColumns(rows)
        assertEquals(listOf("NZ", "US", "DE"), c.countries)
        assertArrayEquals(intArrayOf(0, 1, 0, 2, 0, 1), c.country)
        assertArrayEquals(intArrayOf(0, 1, 1, 0, 1, 0), c.type)
        assertArrayEquals(longArrayOf(0, 500, 120, 0, 80, 0), c.amount)
    }

    @Test fun `select returns ascending positions`() {
        assertArrayEquals(intArrayOf(0, 2, 4), select(intArrayOf(0, 1, 0, 2, 0, 1), 0))
        assertArrayEquals(intArrayOf(), select(intArrayOf(0, 1), 7))
    }

    @Test fun `refine only looks at the positions it is given`() {
        assertArrayEquals(intArrayOf(2, 4), refine(intArrayOf(0, 1, 1, 0, 1, 0), intArrayOf(0, 2, 4), 1))
    }

    @Test fun `sumWhere adds amount only for rows matching both`() {
        assertEquals(200L, sumWhere(toColumns(rows), "NZ", "purchase"))
        assertEquals(500L, sumWhere(toColumns(rows), "US", "purchase"))
    }

    @Test fun `a value that never occurs matches nothing`() {
        assertEquals(0L, sumWhere(toColumns(rows), "FR", "purchase"))
        assertEquals(0L, sumWhere(toColumns(rows), "NZ", "refund"))
    }
}
