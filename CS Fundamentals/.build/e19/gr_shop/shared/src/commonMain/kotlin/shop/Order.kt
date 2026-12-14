package shop

data class Line(val sku: String, val quantity: Int, val unitCents: Long)

data class Order(
    val email: String,
    val country: String,
    val lines: List<Line>,
    val coupon: String? = null,
)

data class Quote(val subtotal: Long, val discount: Long, val vat: Long, val total: Long)
