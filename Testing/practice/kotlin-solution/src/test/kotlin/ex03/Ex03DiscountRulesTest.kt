package ex03

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class Ex03DiscountRulesTest {

    private val rules = DiscountRules()

    @ParameterizedTest(name = "age {0}: {1} percent")
    @CsvSource("11, 20", "12, 0", "64, 0", "65, 20")
    fun `children and seniors get 20 percent`(age: Int, percent: Int) {
        assertThat(rules.discountPercent(age, isStudent = false, basketCents = 1000)).isEqualTo(percent)
    }

    @ParameterizedTest(name = "student {0}, basket {1}: {2} percent")
    @CsvSource("true, 2999, 0", "true, 3000, 10", "false, 3000, 0")
    fun `students get 10 percent from 3000 cents`(student: Boolean, basket: Int, percent: Int) {
        assertThat(rules.discountPercent(age = 20, student, basket)).isEqualTo(percent)
    }

    @ParameterizedTest(name = "coupon {0}: {1} percent")
    @CsvSource("WELCOME, 15", "OTHER, 0")
    fun `only the WELCOME coupon gives 15 percent`(coupon: String, percent: Int) {
        assertThat(rules.discountPercent(age = 30, isStudent = false, basketCents = 1000, coupon)).isEqualTo(percent)
    }

    @Test
    fun `discounts add up`() {
        assertThat(rules.discountPercent(age = 20, isStudent = true, basketCents = 5000, coupon = "WELCOME")).isEqualTo(25)
    }

    // PIT has no mutant for minOf, so it would not notice if this test were missing. A reviewer would.
    @Test
    fun `the total is never more than 30 percent`() {
        assertThat(rules.discountPercent(age = 10, isStudent = true, basketCents = 5000, coupon = "WELCOME")).isEqualTo(30)
    }
}
