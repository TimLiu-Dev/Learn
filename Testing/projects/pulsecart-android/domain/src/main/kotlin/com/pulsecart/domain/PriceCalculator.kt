package com.pulsecart.domain

import java.time.Clock

/** The [clock] is passed in so a test can choose what "now" is. */
class PriceCalculator(private val clock: Clock, private val promos: List<Promo>) {

    fun price(lines: List<CartLine>, promoCode: String?): Price {
        val subtotal = lines.sumOf { it.totalCents }
        val code = promoCode?.trim().orEmpty()
        if (code.isEmpty()) return Price(subtotal)

        val promo = promos.find { it.code.equals(code, ignoreCase = true) }
            ?: return Price(subtotal, promoStatus = PromoStatus.Unknown)
        val now = clock.instant()
        if (now < promo.startsAt || now >= promo.endsAt) {
            return Price(subtotal, promoStatus = PromoStatus.NotActive)
        }
        if (subtotal < promo.minimumCents) {
            return Price(subtotal, promoStatus = PromoStatus.BelowMinimum(promo.minimumCents))
        }
        // Whole-number division drops the part of a cent: 10% of $9.99 is 99 cents, not 99.9.
        val discount = subtotal * promo.percentOff / 100
        return Price(subtotal, discount, PromoStatus.Applied)
    }
}
