package payvault

// Exercise 1 - Lesson 02: a type that makes wrong money impossible to build
data class Money(val cents: Long, val currency: String) {
    init {
        // TODO: reject negative amounts
    }

    operator fun plus(other: Money): Money =
        TODO("refuse to add two different currencies")
}
