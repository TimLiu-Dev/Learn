package ex05

enum class OrderState { CART, PAID, SHIPPED, DELIVERED, CANCELLED }

enum class OrderEvent { PAY, SHIP, DELIVER, CANCEL }

/**
 * CART -> PAID -> SHIPPED -> DELIVERED.
 * CART and PAID can also be cancelled. Cancelling a paid order means the customer gets a refund.
 * Every other event throws IllegalStateException and leaves the order as it was.
 */
class Order {
    var state = OrderState.CART
        private set
    var refundDue = false
        private set

    fun handle(event: OrderEvent) {
        val next = nextState(event) ?: throw IllegalStateException("$state does not accept $event")
        if (state == OrderState.PAID && next == OrderState.CANCELLED) refundDue = true
        state = next
    }

    private fun nextState(event: OrderEvent): OrderState? = when (event) {
        OrderEvent.PAY -> if (state == OrderState.CART) OrderState.PAID else null
        OrderEvent.SHIP -> if (state == OrderState.PAID) OrderState.SHIPPED else null
        OrderEvent.DELIVER -> if (state == OrderState.SHIPPED) OrderState.DELIVERED else null
        OrderEvent.CANCEL ->
            if (state == OrderState.CART || state == OrderState.PAID) OrderState.CANCELLED else null
    }
}
