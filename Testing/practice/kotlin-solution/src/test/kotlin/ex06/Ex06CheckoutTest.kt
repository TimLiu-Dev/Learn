package ex06

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** A fake: a small working version that keeps the cart in memory. */
class FakeCart(vararg items: CartItem) : CartRepository {
    private val content = items.toMutableList()
    override fun items() = content.toList()
    override fun add(item: CartItem) { content += item }
    override fun clear() = content.clear()
}

class Ex06CheckoutTest {

    private val tea = CartItem("tea", priceCents = 450, quantity = 2)
    private val cup = CartItem("cup", priceCents = 1200, quantity = 1)
    private val payments = mockk<PaymentGateway>()

    @Test
    fun `charges the total of the cart once`() {
        val request = slot<ChargeRequest>()
        every { payments.charge(capture(request)) } returns PaymentResult.Approved("r-1")

        Checkout(FakeCart(tea, cup), payments).pay("ada@example.com")

        assertThat(request.captured).isEqualTo(ChargeRequest("ada@example.com", amountCents = 2100))
        verify(exactly = 1) { payments.charge(any()) }
    }

    @Test
    fun `an approved payment returns the receipt and empties the cart`() {
        every { payments.charge(any()) } returns PaymentResult.Approved("r-1")
        val cart = FakeCart(tea)

        val result = Checkout(cart, payments).pay("ada@example.com")

        assertThat(result).isEqualTo(CheckoutResult.Paid("r-1"))
        assertThat(cart.items()).isEmpty()
    }

    @Test
    fun `a declined payment returns the reason and keeps the cart`() {
        every { payments.charge(any()) } returns PaymentResult.Declined("card expired")
        val cart = FakeCart(tea)

        val result = Checkout(cart, payments).pay("ada@example.com")

        assertThat(result).isEqualTo(CheckoutResult.PaymentFailed("card expired"))
        assertThat(cart.items()).containsExactly(tea)
    }

    @Test
    fun `an empty cart is never charged`() {
        val result = Checkout(FakeCart(), payments).pay("ada@example.com")

        assertThat(result).isEqualTo(CheckoutResult.EmptyCart)
        verify(exactly = 0) { payments.charge(any()) }
    }
}
