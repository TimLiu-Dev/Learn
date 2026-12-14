package libsys.domain

/** An amount of money in whole cents. Never a Double: 4.35 is 435 cents, exactly. */
@JvmInline
value class Money(val cents: Long) : Comparable<Money> {

    operator fun plus(other: Money) = Money(Math.addExact(cents, other.cents))
    operator fun minus(other: Money) = Money(Math.subtractExact(cents, other.cents))
    operator fun times(factor: Long) = Money(Math.multiplyExact(cents, factor))
    operator fun unaryMinus() = Money(-cents)
    override fun compareTo(other: Money) = cents.compareTo(other.cents)

    val isPositive get() = cents > 0

    /** "12.34", "-0.05": the format every report uses. */
    override fun toString(): String {
        val abs = Math.abs(cents)
        return (if (cents < 0) "-" else "") + abs / 100 + "." + (if (abs % 100 < 10) "0" else "") + abs % 100
    }

    companion object {
        val ZERO = Money(0)
        private val AMOUNT = Regex("""\d+(\.\d{1,2})?""")

        /** Parses "12", "12.5" or "12.50" exactly; anything else (signs, 3 decimals, commas) is null. */
        fun parse(text: String): Money? {
            if (!AMOUNT.matches(text)) return null
            val whole = text.substringBefore('.')
            val fraction = text.substringAfter('.', "").padEnd(2, '0')
            return Money(whole.toLong() * 100 + fraction.toLong())
        }
    }
}
