window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0004'] = {
  starter: String.raw`
// State-specific data lives on the state that needs it.
sealed interface OrderState {
    data object Created : OrderState
    data class Paid(val paymentId: String) : OrderState
    data class Shipped(val tracking: String) : OrderState
    data object Delivered : OrderState
    data object Cancelled : OrderState
    data class Refunded(val reason: String) : OrderState
}

sealed interface OrderEvent {
    data class Pay(val paymentId: String) : OrderEvent
    data class Ship(val tracking: String) : OrderEvent
    data object Deliver : OrderEvent
    data object Cancel : OrderEvent
    data class Refund(val reason: String) : OrderEvent
}

// Legal: Created->Paid|Cancelled, Paid->Shipped|Refunded, Shipped->Delivered.
// Illegal event: IllegalStateException. Blank tracking or reason: IllegalArgumentException.
class Order {
    val state: OrderState get() = TODO()
    // log: every state entered, oldest first, starting with Created
    val log: List<OrderState> get() = TODO()
    fun handle(event: OrderEvent) { TODO() }
}
`,
  solution: String.raw`
sealed interface OrderState {
    data object Created : OrderState
    data class Paid(val paymentId: String) : OrderState
    data class Shipped(val tracking: String) : OrderState
    data object Delivered : OrderState
    data object Cancelled : OrderState
    data class Refunded(val reason: String) : OrderState
}

sealed interface OrderEvent {
    data class Pay(val paymentId: String) : OrderEvent
    data class Ship(val tracking: String) : OrderEvent
    data object Deliver : OrderEvent
    data object Cancel : OrderEvent
    data class Refund(val reason: String) : OrderEvent
}

class Order {
    private val visited = mutableListOf<OrderState>(OrderState.Created)
    val state: OrderState get() = visited.last()
    val log: List<OrderState> get() = visited.toList()

    fun handle(event: OrderEvent) {
        visited += next(state, event) // next() throws before anything is recorded
    }

    private fun next(from: OrderState, event: OrderEvent): OrderState = when (from) {
        OrderState.Created -> when (event) {
            is OrderEvent.Pay -> OrderState.Paid(event.paymentId)
            OrderEvent.Cancel -> OrderState.Cancelled
            else -> illegal(from, event)
        }
        is OrderState.Paid -> when (event) {
            is OrderEvent.Ship -> {
                require(event.tracking.isNotBlank()) { "Tracking number required" }
                OrderState.Shipped(event.tracking)
            }
            is OrderEvent.Refund -> {
                require(event.reason.isNotBlank()) { "Refund reason required" }
                OrderState.Refunded(event.reason)
            }
            else -> illegal(from, event)
        }
        is OrderState.Shipped -> if (event == OrderEvent.Deliver) OrderState.Delivered else illegal(from, event)
        OrderState.Delivered, OrderState.Cancelled, is OrderState.Refunded -> illegal(from, event)
    }

    private fun illegal(from: OrderState, event: OrderEvent): Nothing =
        throw IllegalStateException("$event is not legal from $from")
}
`,
  tests: String.raw`
fun main() {
    test("Happy path reaches Delivered") {
        val o = Order()
        o.handle(OrderEvent.Pay("p1")); o.handle(OrderEvent.Ship("1Z")); o.handle(OrderEvent.Deliver)
        expectEquals(OrderState.Delivered, o.state)
        expectEquals(listOf(OrderState.Created, OrderState.Paid("p1"), OrderState.Shipped("1Z"), OrderState.Delivered), o.log)
    }
    test("Skipping a step is illegal") {
        expectThrows<IllegalStateException>("ship before pay") { Order().handle(OrderEvent.Ship("1Z")) }
    }
    test("A failed guard changes nothing") {
        val o = Order(); o.handle(OrderEvent.Pay("p1"))
        expectThrows<IllegalArgumentException>("blank tracking") { o.handle(OrderEvent.Ship(" ")) }
        expectThrows<IllegalArgumentException>("blank reason") { o.handle(OrderEvent.Refund("")) }
        expectEquals(OrderState.Paid("p1"), o.state)
        expectEquals(2, o.log.size)
    }
    test("Terminal states accept nothing") {
        val o = Order(); o.handle(OrderEvent.Cancel)
        expectThrows<IllegalStateException>("pay after cancel") { o.handle(OrderEvent.Pay("p")) }
    }
    test("The log is a snapshot") {
        val o = Order(); val before = o.log
        o.handle(OrderEvent.Pay("p"))
        expectEquals(1, before.size)
    }
}
`
};
