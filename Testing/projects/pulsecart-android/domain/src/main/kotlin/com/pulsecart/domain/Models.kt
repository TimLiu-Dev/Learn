package com.pulsecart.domain

import java.time.Instant
import java.util.Locale

/** Money is always whole cents, never Double: 0.1 + 0.2 is not exactly 0.3 in floating point. */
data class Product(val sku: String, val name: String, val priceCents: Long)

data class CartLine(val product: Product, val quantity: Int) {
    val totalCents: Long get() = product.priceCents * quantity
}

/** A discount that works from [startsAt] (included) until [endsAt] (not included). */
data class Promo(
    val code: String,
    val percentOff: Int,
    val minimumCents: Long,
    val startsAt: Instant,
    val endsAt: Instant,
)

/** What happened to the promo code the user typed. */
sealed interface PromoStatus {
    data object None : PromoStatus
    data object Applied : PromoStatus
    data object Unknown : PromoStatus
    data object NotActive : PromoStatus
    data class BelowMinimum(val minimumCents: Long) : PromoStatus
}

data class Price(
    val subtotalCents: Long = 0,
    val discountCents: Long = 0,
    val promoStatus: PromoStatus = PromoStatus.None,
) {
    val totalCents: Long get() = subtotalCents - discountCents
}

data class OrderItem(val sku: String, val quantity: Int)

data class OrderRequest(val items: List<OrderItem>, val promoCode: String?)

/** Every way a checkout can end. The UI has one message for each failure. */
sealed interface OrderResult {
    data class Placed(val orderId: String, val totalCents: Long) : OrderResult

    sealed interface Failure : OrderResult
    data object EmptyCart : Failure
    data object OutOfStock : Failure
    data object PaymentDeclined : Failure
    data class Invalid(val detail: String) : Failure
    data class RateLimited(val retryAfterSeconds: Long) : Failure
    data object SignedOut : Failure

    /** No connection, a timeout or a server error. The order may or may not exist, so a retry must be safe. */
    data object Unavailable : Failure
}

fun formatCents(cents: Long): String = String.format(Locale.US, "$%d.%02d", cents / 100, cents % 100)
