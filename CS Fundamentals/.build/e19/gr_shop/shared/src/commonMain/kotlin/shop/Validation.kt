@file:JvmName("Validation")

package shop

import kotlin.jvm.JvmName

private val SKU = Regex("[A-Z]{3}-[0-9]{4}")
private val EMAIL = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

/** Every problem with the order, not just the first, so a form can show them all at once. */
fun validate(order: Order): List<String> = buildList {
    if (!EMAIL.matches(order.email)) add("email '${order.email}' is not valid")
    if (order.country !in VAT_PERCENT) add("we don't ship to '${order.country}'")
    if (order.lines.isEmpty()) add("the order has no lines")
    order.lines.forEachIndexed { i, line ->
        val n = i + 1
        if (!SKU.matches(line.sku)) add("line $n: SKU '${line.sku}' should look like ABC-1234")
        if (line.quantity !in 1..99) add("line $n: quantity ${line.quantity} is not in 1..99")
        if (line.unitCents <= 0) add("line $n: price must be positive")
    }
    if (order.coupon != null && order.coupon !in COUPONS) add("coupon '${order.coupon}' is unknown")
}
