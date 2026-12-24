package com.pulsecart.domain

import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class ModelPricingTest {
    private val promo = Promo(
        code = "SAVE10",
        percentOff = 10,
        minimumCents = 2_000,
        startsAt = Instant.parse("2027-03-01T00:00:00Z"),
        endsAt = Instant.parse("2027-04-01T00:00:00Z"),
    )

    private fun priceOf(cents: Long, code: String? = "SAVE10", now: String = "2027-03-15T12:00:00Z"): Price {
        val calculator = PriceCalculator(Clock.fixed(Instant.parse(now), ZoneOffset.UTC), listOf(promo))
        return calculator.price(listOf(CartLine(Product("TEA-1", "Green tea", cents), 1)), code)
    }

    @ParameterizedTest(name = "at {0} the promo is active: {1}")
    @CsvSource(
        "2027-02-28T23:59:59.999Z, false",
        "2027-03-01T00:00:00Z, true",
        "2027-03-31T23:59:59.999Z, true",
        "2027-04-01T00:00:00Z, false",
    )
    fun `the start is included and the end is not`(now: String, active: Boolean) {
        val expected = if (active) PromoStatus.Applied else PromoStatus.NotActive
        assertThat(priceOf(3_000, now = now).promoStatus).isEqualTo(expected)
    }

    @ParameterizedTest(name = "a cart of {0} cents gets {1} cents off")
    @CsvSource("1999, 0", "2000, 200", "2001, 200", "2005, 200", "2009, 200", "2010, 201")
    fun `the minimum is included and a part of a cent is dropped`(subtotal: Long, discount: Long) {
        assertThat(priceOf(subtotal).discountCents).isEqualTo(discount)
    }

    @Test
    fun `below the minimum the status says how much is needed`() {
        assertThat(priceOf(1_999).promoStatus).isEqualTo(PromoStatus.BelowMinimum(2_000))
    }

    @ParameterizedTest
    @ValueSource(strings = ["save10", " SAVE10 ", "Save10"])
    fun `capital letters and spaces around a code do not matter`(code: String) {
        assertThat(priceOf(3_000, code).promoStatus).isEqualTo(PromoStatus.Applied)
    }

    @Test
    fun `no code and an unknown code cost the full price`() {
        assertThat(priceOf(3_000, code = null)).isEqualTo(Price(3_000))
        assertThat(priceOf(3_000, code = "  ")).isEqualTo(Price(3_000))
        assertThat(priceOf(3_000, code = "NOPE")).isEqualTo(Price(3_000, promoStatus = PromoStatus.Unknown))
    }

    @Test
    fun `for any cart the total is between zero and the subtotal`() {
        val random = Random(seed = 42) // a fixed seed: a failure can be repeated
        repeat(1_000) {
            val price = priceOf(random.nextLong(0, 1_000_000))
            assertThat(price.totalCents).isAtLeast(0)
            assertThat(price.totalCents).isAtMost(price.subtotalCents)
        }
    }

    @Test
    fun `cents are always written with two digits`() {
        assertThat(formatCents(5)).isEqualTo("$0.05")
        assertThat(formatCents(1_299)).isEqualTo("$12.99")
    }
}
