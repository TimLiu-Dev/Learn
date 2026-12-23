package payvault

// Exercise 4 - Lessons 03 and 12: a new rail must not require a change to Quoter
data class Order(val rail: String, val cents: Long, val vip: Boolean = false)
data class Quote(val fee: Long, val total: Long)
fun interface FeePolicy { fun feeFor(order: Order): Long }

class Quoter(private val policies: Map<String, FeePolicy>) {
    // VIP customers pay no fee. An unknown rail throws IllegalArgumentException.
    fun quote(order: Order): Quote {
        val policy = requireNotNull(policies[order.rail]) { "Unknown rail: ${order.rail}" }
        val fee = if (order.vip) 0 else policy.feeFor(order)
        return Quote(fee, order.cents + fee)
    }
}
