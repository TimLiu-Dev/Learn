package ex06

import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Exercise 6. The code under test: production/src/main/kotlin/ex06/Checkout.kt */
class Ex06CheckoutTest {

    private val tea = CartItem("tea", priceCents = 450, quantity = 2)
    private val payments = mockk<PaymentGateway>()

    // Worked example with MockK. The cart is a mock too, so the test has to describe every call to it,
    // and it cannot ask "is the cart empty now?". A fake is better here: see TODO 1.
    @Test
    fun `an approved payment returns the receipt`() {
        val cart = mockk<CartRepository>()
        every { cart.items() } returns listOf(tea)
        every { cart.clear() } just Runs
        every { payments.charge(any()) } returns PaymentResult.Approved("r-1")

        val result = Checkout(cart, payments).pay("ada@example.com")

        assertThat(result).isEqualTo(CheckoutResult.Paid("r-1"))
    }

    // TODO 1: write `class FakeCart(vararg items: CartItem) : CartRepository` that keeps its items in a list.
    //  Use it in all tests, also in the one above.

    // TODO 2:
    //  - the gateway is called once with the right email and the total of a cart with two different items.
    //    Catch the argument: val request = slot<ChargeRequest>(), then every { payments.charge(capture(request)) }
    //  - after an approved payment the cart is empty
    //  - after a declined payment the reason is returned and the cart still has its items
    //  - an empty cart is never charged: verify(exactly = 0) { payments.charge(any()) }
}
