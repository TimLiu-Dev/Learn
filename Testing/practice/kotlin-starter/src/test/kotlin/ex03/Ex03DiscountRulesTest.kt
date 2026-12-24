package ex03

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/**
 * Exercise 3. The code under test: production/src/main/kotlin/ex03/DiscountRules.kt
 *
 * These tests run every line of DiscountRules, so line coverage is 100 percent. They still miss most bugs.
 * TODO: run PIT, open the report and make the tests stronger until no mutant survives.
 *  You may change, split or delete the tests below. Do not change DiscountRules.
 */
class Ex03DiscountRulesTest {

    private val rules = DiscountRules()

    @Test
    fun `gives a discount`() {
        val percent = rules.discountPercent(age = 8, isStudent = true, basketCents = 10_000, coupon = "WELCOME")

        assertThat(percent).isGreaterThan(0)
    }

    @Test
    fun `never gives too much`() {
        val percent = rules.discountPercent(age = 70, isStudent = true, basketCents = 10_000, coupon = "WELCOME")

        assertThat(percent).isLessThanOrEqualTo(100)
    }

    @Test
    fun `works for an adult`() {
        rules.discountPercent(age = 30, isStudent = false, basketCents = 1000)
    }
}
