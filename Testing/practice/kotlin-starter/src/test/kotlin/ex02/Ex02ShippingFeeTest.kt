package ex02

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

/** Exercise 2. The code under test: production/src/main/kotlin/ex02/ShippingFee.kt */
class Ex02ShippingFeeTest {

    private val shipping = ShippingFee()

    // Worked example: one test method, run once for each line of the table.
    // The amounts are far away from the limits. That is why they find so little.
    @ParameterizedTest(name = "subtotal {0}, member {1}: {2}")
    @CsvSource(
        "1000, false, 599",
        "9000, false,   0",
    )
    fun `standard shipping is free for big orders`(subtotal: Int, member: Boolean, fee: Int) {
        assertThat(shipping.feeCents(subtotal, member, isExpress = false)).isEqualTo(fee)
    }

    // TODO 1, boundary values: for each limit test the last amount before it and the first amount on it.
    //  The limits are 5000, 2500 (members) and the smallest allowed subtotal.

    // TODO 2, decision table: three yes/no conditions (big order, member, express) give 8 combinations.
    //  Write all 8 as lines of one @CsvSource, with the fee you expect from the rules in the comment
    //  of ShippingFee. Do not run the code to find out the answers.

    // TODO 3: a subtotal of 0 or less is rejected.
}
