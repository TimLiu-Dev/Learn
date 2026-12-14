package shop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PricingTest {
    private val mug = Line("MUG-0001", 2, 1250)
    private val pens = Line("PEN-0042", 10, 199)

    @Test fun germanVatOnASimpleOrder() {
        assertEquals(Quote(subtotal = 2500, discount = 0, vat = 475, total = 2975),
            quote(Order("ada@example.com", "DE", listOf(mug))))
    }

    @Test fun tenOrMoreGetsTenPercentOffThatLine() {
        // 25.00 + 19.90 = 44.90; 10% off the pens = 1.99; net 42.91; FR VAT 20% = 8.582 -> 8.58
        assertEquals(Quote(subtotal = 4490, discount = 199, vat = 858, total = 5149),
            quote(Order("ada@example.com", "FR", listOf(mug, pens))))
    }

    @Test fun aCouponNeverMakesTheTotalNegative() {
        val cheap = Order("ada@example.com", "US", listOf(Line("PEN-0042", 1, 199)), coupon = "WELCOME5")
        assertEquals(Quote(subtotal = 199, discount = 199, vat = 0, total = 0), quote(cheap))
    }

    @Test fun anInvalidOrderIsRefused() {
        assertFailsWith<IllegalArgumentException> { quote(Order("ada", "DE", listOf(mug))) }
    }
}
