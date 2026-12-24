package com.pulseorder.solution.domain

import com.pulseorder.domain.PromoCode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource

class PromoCodeSolutionTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["", "   "])
    fun `no code means no discount`(code: String?) {
        assertThat(PromoCode.parse(code)).contains(PromoCode.NONE)
    }

    @ParameterizedTest
    @ValueSource(strings = ["SAVE10", "save10", " Save10 "])
    fun `case and surrounding spaces do not matter`(code: String) {
        assertThat(PromoCode.parse(code)).contains(PromoCode.SAVE10)
    }

    @ParameterizedTest
    @ValueSource(strings = ["SAVE", "NONE"])
    fun `other texts are not a code`(code: String) {
        assertThat(PromoCode.parse(code)).isEmpty()
    }

    @ParameterizedTest(name = "{0} on {1} cents saves {2}")
    @CsvSource(
        "NONE, 5000, 0",
        "SAVE10, 1999, 0",
        "SAVE10, 2000, 200",
        "SAVE10, 2009, 200", // rounded down
        "FIVEOFF, 2999, 0",
        "FIVEOFF, 3000, 500",
        "FIVEOFF, 3001, 500",
    )
    fun `each code has its own discount`(code: PromoCode, subtotal: Long, expected: Long) {
        assertThat(code.discountCents(subtotal)).isEqualTo(expected)
    }
}
