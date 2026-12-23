package payvault

// Exercise 1 - Lesson 02: a type that makes wrong money impossible to build
data class Money(val cents: Long, val currency: String) {
    init {
        require(cents >= 0) { "Negative amount: $cents" }
    }

    operator fun plus(other: Money): Money =
        if (currency == other.currency) copy(cents = Math.addExact(cents, other.cents))
        else throw IllegalArgumentException("$currency + ${other.currency}")
}
