window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0010'] = {
  starter: String.raw`
class VersionConflict(expected: Long, actual: Long) : IllegalStateException("Expected v$expected, was v$actual")

data class Item(val sku: String, val quantity: Int, val priceCents: Long)

sealed interface OrderEvent {
    data class ItemAdded(val orderId: String, val sku: String) : OrderEvent
    data class OrderPaid(val orderId: String, val totalCents: Long) : OrderEvent
}

// Starts at version 1. Each change adds one to version and records one event.
// A stale expectedVersion throws VersionConflict and changes nothing.
class Order(val id: String) {
    val version: Long get() = TODO()
    val isPaid: Boolean get() = TODO()
    val totalCents: Long get() = TODO()
    // addItem: IllegalStateException once paid
    fun addItem(item: Item, expectedVersion: Long) { TODO() }
    // pay: IllegalStateException if empty or already paid
    fun pay(expectedVersion: Long) { TODO() }
    fun drainEvents(): List<OrderEvent> = TODO()
}
`,
  solution: String.raw`
class VersionConflict(expected: Long, actual: Long) : IllegalStateException("Expected v$expected, was v$actual")

data class Item(val sku: String, val quantity: Int, val priceCents: Long)

sealed interface OrderEvent {
    data class ItemAdded(val orderId: String, val sku: String) : OrderEvent
    data class OrderPaid(val orderId: String, val totalCents: Long) : OrderEvent
}

class Order(val id: String) {
    private val items = mutableListOf<Item>()
    private val outbox = mutableListOf<OrderEvent>()
    var version = 1L
        private set
    var isPaid = false
        private set
    val totalCents: Long get() = items.sumOf { it.quantity * it.priceCents }

    fun addItem(item: Item, expectedVersion: Long) {
        checkVersion(expectedVersion)
        check(!isPaid) { "Order is paid" }
        require(item.quantity > 0 && item.priceCents >= 0) { "Bad item $item" }
        items += item
        record(OrderEvent.ItemAdded(id, item.sku))
    }

    fun pay(expectedVersion: Long) {
        checkVersion(expectedVersion)
        check(!isPaid) { "Already paid" }
        check(items.isNotEmpty()) { "Order is empty" }
        isPaid = true
        record(OrderEvent.OrderPaid(id, totalCents))
    }

    fun drainEvents(): List<OrderEvent> = outbox.toList().also { outbox.clear() }

    private fun record(event: OrderEvent) {
        version++
        outbox += event
    }

    private fun checkVersion(expected: Long) {
        if (expected != version) throw VersionConflict(expected, version)
    }
}
`,
  tests: String.raw`
fun main() {
    test("Changes bump the version and record events") {
        val o = Order("o1")
        o.addItem(Item("sku", 2, 2500), 1); o.pay(2)
        expectEquals(3L, o.version)
        expectEquals(listOf(OrderEvent.ItemAdded("o1", "sku"), OrderEvent.OrderPaid("o1", 5000)), o.drainEvents())
        expectEquals(emptyList<OrderEvent>(), o.drainEvents(), "second drain")
    }
    test("A stale writer is rejected and changes nothing") {
        val o = Order("o1"); o.addItem(Item("a", 1, 100), 1)
        expectThrows<VersionConflict>("stale pay") { o.pay(1) }
        expectEquals(false, o.isPaid); expectEquals(2L, o.version)
        expectEquals(1, o.drainEvents().size)
    }
    test("Empty orders cannot be paid, paid orders cannot change") {
        val o = Order("o1")
        expectThrows<IllegalStateException>("empty") { o.pay(1) }
        o.addItem(Item("a", 1, 100), 1); o.pay(2)
        expectThrows<IllegalStateException>("after pay") { o.addItem(Item("b", 1, 1), 3) }
        expectEquals(100L, o.totalCents)
    }
}
`
};
