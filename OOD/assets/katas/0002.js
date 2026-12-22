window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0002'] = {
  starter: String.raw`
data class OrderContext(val tier: String, val itemCount: Int, val subtotalCents: Long)
data class Quote(val discountCents: Long, val payableCents: Long, val appliedRules: List<String>)

interface DiscountRule {
    val id: String
    val priority: Int
    fun appliesTo(ctx: OrderContext): Boolean
    fun discount(runningCents: Long, ctx: OrderContext): Long
}

// VIP_DISCOUNT: priority 10, 15% of the running subtotal for tier "VIP". Integer math only.
class VipDiscount : DiscountRule {
    override val id = "VIP_DISCOUNT"
    override val priority = 10
    override fun appliesTo(ctx: OrderContext): Boolean = TODO()
    override fun discount(runningCents: Long, ctx: OrderContext): Long = TODO()
}

// Rejects duplicate ids (IllegalArgumentException).
// Applies matching rules by priority, then id, each against the running subtotal. Never below zero.
class PricingEngine(rules: List<DiscountRule>) {
    fun quote(ctx: OrderContext): Quote = TODO()
}
`,
  solution: String.raw`
data class OrderContext(val tier: String, val itemCount: Int, val subtotalCents: Long)
data class Quote(val discountCents: Long, val payableCents: Long, val appliedRules: List<String>)

interface DiscountRule {
    val id: String
    val priority: Int
    fun appliesTo(ctx: OrderContext): Boolean
    fun discount(runningCents: Long, ctx: OrderContext): Long
}

class VipDiscount : DiscountRule {
    override val id = "VIP_DISCOUNT"
    override val priority = 10
    override fun appliesTo(ctx: OrderContext) = ctx.tier == "VIP"
    override fun discount(runningCents: Long, ctx: OrderContext) = runningCents * 15 / 100
}

class PricingEngine(rules: List<DiscountRule>) {
    private val ordered = rules.sortedWith(compareBy({ it.priority }, { it.id }))

    init { require(rules.distinctBy { it.id }.size == rules.size) { "Duplicate rule id" } }

    fun quote(ctx: OrderContext): Quote {
        var running = ctx.subtotalCents
        val applied = mutableListOf<String>()
        for (rule in ordered.filter { it.appliesTo(ctx) }) {
            running -= rule.discount(running, ctx).coerceIn(0L, running)
            applied += rule.id
        }
        return Quote(ctx.subtotalCents - running, running, applied)
    }
}
`,
  tests: String.raw`
class Flat(override val id: String, override val priority: Int, val cents: Long) : DiscountRule {
    override fun appliesTo(ctx: OrderContext) = true
    override fun discount(runningCents: Long, ctx: OrderContext) = cents
}

fun main() {
    test("VIP rule applies 15% only to VIP orders") {
        val engine = PricingEngine(listOf(VipDiscount()))
        expectEquals(Quote(1500, 8500, listOf("VIP_DISCOUNT")), engine.quote(OrderContext("VIP", 1, 10_000)))
        expectEquals(Quote(0, 10_000, emptyList()), engine.quote(OrderContext("REGULAR", 1, 10_000)))
    }
    test("Priority decides the order, not the list") {
        val engine = PricingEngine(listOf(Flat("BULK", 20, 1000), VipDiscount()))
        expectEquals(Quote(4000, 16_000, listOf("VIP_DISCOUNT", "BULK")), engine.quote(OrderContext("VIP", 6, 20_000)))
    }
    test("Equal priorities fall back to id") {
        val engine = PricingEngine(listOf(Flat("b", 5, 1), Flat("a", 5, 1)))
        expectEquals(listOf("a", "b"), engine.quote(OrderContext("REGULAR", 1, 100)).appliedRules)
    }
    test("Payable never drops below zero") {
        expectEquals(Quote(600, 0, listOf("BIG")), PricingEngine(listOf(Flat("BIG", 1, 1000))).quote(OrderContext("REGULAR", 1, 600)))
    }
    test("Duplicate rule ids are rejected") {
        expectThrows<IllegalArgumentException>("duplicate id") { PricingEngine(listOf(Flat("x", 1, 1), Flat("x", 2, 1))) }
    }
}
`
};
