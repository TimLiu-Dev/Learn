package ex02

/**
 * Shipping fee in cents.
 *
 * - Standard shipping costs 599.
 * - It is free from a subtotal of 5000. For members it is free from 2500.
 * - Express adds 900, also when standard shipping is free.
 * - A subtotal of 0 or less is an error.
 */
class ShippingFee {

    fun feeCents(subtotalCents: Int, isMember: Boolean, isExpress: Boolean): Int {
        require(subtotalCents > 0) { "subtotal must be positive" }
        val freeFrom = if (isMember) 2500 else 5000
        val standard = if (subtotalCents >= freeFrom) 0 else 599
        return if (isExpress) standard + 900 else standard
    }
}
