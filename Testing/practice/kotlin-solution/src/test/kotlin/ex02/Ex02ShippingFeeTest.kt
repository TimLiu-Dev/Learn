package ex02

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class Ex02ShippingFeeTest {

    private val shipping = ShippingFee()

    // Boundary values: the last amount that pays and the first that does not.
    @ParameterizedTest(name = "subtotal {0}, member {1}: {2}")
    @CsvSource(
        "   1, false, 599",
        "4999, false, 599",
        "5000, false,   0",
        "2499, true,  599",
        "2500, true,    0",
    )
    fun `standard shipping is free from the limit`(subtotal: Int, member: Boolean, fee: Int) {
        assertThat(shipping.feeCents(subtotal, member, isExpress = false)).isEqualTo(fee)
    }

    // Decision table: every combination of the three yes/no conditions.
    @ParameterizedTest(name = "big order {0}, member {1}, express {2}: {3}")
    @CsvSource(
        "false, false, false,  599",
        "false, false, true,  1499",
        "false, true,  false,  599",
        "false, true,  true,  1499",
        "true,  false, false,    0",
        "true,  false, true,   900",
        "true,  true,  false,    0",
        "true,  true,  true,   900",
    )
    fun `follows the decision table`(bigOrder: Boolean, member: Boolean, express: Boolean, fee: Int) {
        val subtotal = if (bigOrder) 6000 else 1000

        assertThat(shipping.feeCents(subtotal, member, express)).isEqualTo(fee)
    }

    @Test
    fun `a subtotal between the two limits is free for members only`() {
        assertThat(shipping.feeCents(3000, isMember = true, isExpress = false)).isEqualTo(0)
        assertThat(shipping.feeCents(3000, isMember = false, isExpress = false)).isEqualTo(599)
    }

    @ParameterizedTest
    @CsvSource("0", "-1")
    fun `rejects a subtotal of zero or less`(subtotal: Int) {
        assertThatThrownBy { shipping.feeCents(subtotal, isMember = false, isExpress = false) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
