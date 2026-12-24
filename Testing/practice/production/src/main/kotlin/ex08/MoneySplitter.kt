package ex08

/**
 * Splits an amount into parts without losing a cent. 100 cents in 3 parts is [34, 33, 33]:
 * the cents that are left over go to the first parts, one each.
 */
class MoneySplitter {

    fun split(totalCents: Long, parts: Int): List<Long> {
        require(totalCents >= 0) { "total must not be negative" }
        require(parts >= 1) { "at least one part is needed" }
        val base = totalCents / parts
        val leftOver = totalCents % parts
        return List(parts) { index -> if (index < leftOver) base + 1 else base }
    }
}
