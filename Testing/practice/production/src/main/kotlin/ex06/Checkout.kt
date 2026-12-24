package ex06

data class CartItem(val sku: String, val priceCents: Int, val quantity: Int)

interface CartRepository {
    fun items(): List<CartItem>
    fun add(item: CartItem)
    fun clear()
}

data class ChargeRequest(val email: String, val amountCents: Int)

sealed interface PaymentResult {
    data class Approved(val receiptId: String) : PaymentResult
    data class Declined(val reason: String) : PaymentResult
}

/** In the real app this talks to a payment company over the network. */
interface PaymentGateway {
    fun charge(request: ChargeRequest): PaymentResult
}

sealed interface CheckoutResult {
    data object EmptyCart : CheckoutResult
    data class Paid(val receiptId: String) : CheckoutResult
    data class PaymentFailed(val reason: String) : CheckoutResult
}

/** Charges the whole cart once. The cart is emptied only when the payment was approved. */
class Checkout(private val cart: CartRepository, private val payments: PaymentGateway) {

    fun pay(email: String): CheckoutResult {
        val items = cart.items()
        if (items.isEmpty()) return CheckoutResult.EmptyCart

        val total = items.sumOf { it.priceCents * it.quantity }
        return when (val result = payments.charge(ChargeRequest(email, total))) {
            is PaymentResult.Approved -> {
                cart.clear()
                CheckoutResult.Paid(result.receiptId)
            }
            is PaymentResult.Declined -> CheckoutResult.PaymentFailed(result.reason)
        }
    }
}
