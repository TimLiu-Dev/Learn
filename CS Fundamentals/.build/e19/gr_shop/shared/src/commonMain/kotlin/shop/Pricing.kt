@file:JvmName("Pricing")

package shop

import kotlin.jvm.JvmName

internal val VAT_PERCENT = mapOf("DE" to 19L, "FR" to 20L, "GB" to 20L, "US" to 0L)
internal val COUPONS = mapOf("WELCOME5" to 500L)        // cents off, after line discounts

/** Prices a valid order. All amounts are in cents, so no floating point anywhere (L2). */
fun quote(order: Order): Quote {
    require(validate(order).isEmpty()) { "invalid order: ${validate(order)}" }
    var subtotal = 0L
    var discount = 0L
    for (line in order.lines) {
        val lineTotal = line.quantity * line.unitCents
        subtotal += lineTotal
        if (line.quantity >= 10) discount += divRoundHalfUp(lineTotal * 10, 100)   // 10% bulk discount
    }
    val coupon = order.coupon?.let { COUPONS.getValue(it) } ?: 0L
    discount += minOf(coupon, subtotal - discount)                                  // never below zero
    val net = subtotal - discount
    val vat = divRoundHalfUp(net * VAT_PERCENT.getValue(order.country), 100)
    return Quote(subtotal, discount, vat, net + vat)
}
