package shop

import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyTest {
    @Test fun formatsCentsWithTwoDigits() {
        assertEquals("12.05", formatCents(1205))
        assertEquals("0.07", formatCents(7))
        assertEquals("-3.50", formatCents(-350))
    }

    @Test fun roundsHalvesUp() {
        assertEquals(3, divRoundHalfUp(5, 2))
        assertEquals(2, divRoundHalfUp(9, 4))
    }
}
