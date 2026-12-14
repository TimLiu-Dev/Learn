package shop

import kotlin.test.Test
import kotlin.test.assertEquals

class ValidationTest {
    @Test fun aGoodOrderHasNoProblems() {
        assertEquals(emptyList(), validate(Order("ada@example.com", "GB", listOf(Line("MUG-0001", 1, 1250)))))
    }

    @Test fun everyProblemIsReportedAtOnce() {
        val order = Order("ada@", "XX", listOf(Line("mug-1", 0, 1250), Line("PEN-0042", 100, 0)), coupon = "FREE")
        assertEquals(listOf(
            "email 'ada@' is not valid",
            "we don't ship to 'XX'",
            "line 1: SKU 'mug-1' should look like ABC-1234",
            "line 1: quantity 0 is not in 1..99",
            "line 2: quantity 100 is not in 1..99",
            "line 2: price must be positive",
            "coupon 'FREE' is unknown",
        ), validate(order))
    }
}
