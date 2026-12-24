package com.pulseorder.domain

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** WORKED EXAMPLE, layer 1 in Kotlin. Tests may be Java or Kotlin: use what you like in each file. */
class PromoCodeTest {

    @Test
    fun `an unknown code is not accepted`() {
        assertThat(PromoCode.parse("HALFPRICE")).isEmpty()
    }

    // TODO: null, blank and lower case, the discount of each code, and both sides of each spending limit
}
