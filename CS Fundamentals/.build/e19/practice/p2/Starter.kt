/** "12.05" -> 1205; null if the text isn't a plain amount with at most two decimals. */
fun parseCents(text: String): Long? {
    // java.math.BigDecimal would make this easy, but commonMain can't see it.
    TODO("sign, whole part, optional '.' plus one or two digits")
}
