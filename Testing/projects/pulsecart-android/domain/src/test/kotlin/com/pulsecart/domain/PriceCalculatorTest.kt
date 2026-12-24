package com.pulsecart.domain

import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.junit.jupiter.api.Test

/** Worked example: a plain unit test. No Android, no mocks, and a clock that never moves. */
class PriceCalculatorTest {
    private val promo = Promo(
        code = "SAVE10",
        percentOff = 10,
        minimumCents = 2_000,
        startsAt = Instant.parse("2027-03-01T00:00:00Z"),
        endsAt = Instant.parse("2027-04-01T00:00:00Z"),
    )
    private val middleOfMarch = Clock.fixed(Instant.parse("2027-03-15T12:00:00Z"), ZoneOffset.UTC)
    private val calculator = PriceCalculator(middleOfMarch, listOf(promo))

    @Test
    fun `an active promo takes 10 percent off`() {
        // Arrange: two items of $15.00
        val lines = listOf(CartLine(Product("TEA-1", "Green tea", 1_500), quantity = 2))

        // Act
        val price = calculator.price(lines, "SAVE10")

        // Assert
        assertThat(price).isEqualTo(Price(subtotalCents = 3_000, discountCents = 300, promoStatus = PromoStatus.Applied))
        assertThat(price.totalCents).isEqualTo(2_700)
    }
}
