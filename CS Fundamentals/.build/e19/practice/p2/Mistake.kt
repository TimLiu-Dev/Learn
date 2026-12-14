/** Mistake: reads "12.5" as 12 euros and 5 cents. */
fun parseCents(text: String): Long? {
    val m = Regex("(-?)([0-9]+)(?:\\.([0-9]{1,2}))?").matchEntire(text) ?: return null
    val (sign, whole, fraction) = m.destructured
    val cents = whole.toLong() * 100 + (fraction.toLongOrNull() ?: 0)
    return if (sign == "-") -cents else cents
}
