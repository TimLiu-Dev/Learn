package shop

fun main() {
    val order = Order("ada@example.com", "FR", listOf(Line("MUG-0001", 2, 1250), Line("PEN-0042", 10, 199)))
    val q = quote(order)
    println("$platformName, order ${newOrderId()}")
    println("total ${formatCents(q.total)} (VAT ${formatCents(q.vat)})")
}
