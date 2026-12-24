package ex05

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

/** Exercise 5. The code under test: production/src/main/kotlin/ex05/Order.kt */
class Ex05OrderTest {

    /** Brings a new order into the state you need: orderAfter(OrderEvent.PAY) is a paid order. */
    private fun orderAfter(vararg events: OrderEvent) = Order().apply { events.forEach { handle(it) } }

    // Worked example: one group for one state, with the allowed events and the rejected ones.
    @Nested
    inner class `In the cart` {
        private val order = orderAfter()

        @Test
        fun `can be paid`() {
            order.handle(OrderEvent.PAY)

            assertThat(order.state).isEqualTo(OrderState.PAID)
        }

        @ParameterizedTest
        @EnumSource(names = ["SHIP", "DELIVER"])
        fun rejects(event: OrderEvent) {
            assertThatThrownBy { order.handle(event) }.isInstanceOf(IllegalStateException::class.java)
            assertThat(order.state).isEqualTo(OrderState.CART)
        }

        // TODO: cancelling is allowed here. Is a refund due?
    }

    // TODO: write the groups Paid, Shipped, Delivered and Cancelled. Together the five groups cover
    //  all 5 x 4 = 20 pairs of state and event. Check refundDue where it matters.
}
