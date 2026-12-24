package ex05

import ex05.OrderEvent.CANCEL
import ex05.OrderEvent.DELIVER
import ex05.OrderEvent.PAY
import ex05.OrderEvent.SHIP
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class Ex05OrderTest {

    private fun orderAfter(vararg events: OrderEvent) = Order().apply { events.forEach { handle(it) } }

    private fun assertRejected(order: Order, event: OrderEvent) {
        val before = order.state

        assertThatThrownBy { order.handle(event) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessage("$before does not accept $event")
        assertThat(order.state).isEqualTo(before)
        assertThat(order.refundDue).isFalse()
    }

    @Nested
    inner class `In the cart` {
        private val order = orderAfter()

        @Test
        fun `can be paid`() {
            order.handle(PAY)
            assertThat(order.state).isEqualTo(OrderState.PAID)
        }

        @Test
        fun `can be cancelled without a refund`() {
            order.handle(CANCEL)
            assertThat(order.state).isEqualTo(OrderState.CANCELLED)
            assertThat(order.refundDue).isFalse()
        }

        @ParameterizedTest
        @EnumSource(names = ["SHIP", "DELIVER"])
        fun rejects(event: OrderEvent) = assertRejected(order, event)
    }

    @Nested
    inner class Paid {
        private val order = orderAfter(PAY)

        @Test
        fun `can be shipped`() {
            order.handle(SHIP)
            assertThat(order.state).isEqualTo(OrderState.SHIPPED)
            assertThat(order.refundDue).isFalse()
        }

        @Test
        fun `can be cancelled with a refund`() {
            order.handle(CANCEL)
            assertThat(order.state).isEqualTo(OrderState.CANCELLED)
            assertThat(order.refundDue).isTrue()
        }

        @ParameterizedTest
        @EnumSource(names = ["PAY", "DELIVER"])
        fun rejects(event: OrderEvent) = assertRejected(order, event)
    }

    @Nested
    inner class Shipped {
        private val order = orderAfter(PAY, SHIP)

        @Test
        fun `can be delivered`() {
            order.handle(DELIVER)
            assertThat(order.state).isEqualTo(OrderState.DELIVERED)
        }

        @ParameterizedTest
        @EnumSource(names = ["DELIVER"], mode = EnumSource.Mode.EXCLUDE)
        fun rejects(event: OrderEvent) = assertRejected(order, event)
    }

    @Nested
    inner class `Delivered or cancelled` {
        @ParameterizedTest
        @EnumSource
        fun `a delivered order rejects`(event: OrderEvent) = assertRejected(orderAfter(PAY, SHIP, DELIVER), event)

        @ParameterizedTest
        @EnumSource
        fun `a cancelled order rejects`(event: OrderEvent) = assertRejected(orderAfter(CANCEL), event)
    }
}
