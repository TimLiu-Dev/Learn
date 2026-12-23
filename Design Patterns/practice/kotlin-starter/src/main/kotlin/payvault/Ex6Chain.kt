package payvault

// Exercise 6 - Lesson 16: stop at the first rejection, or collect them all
sealed interface Verdict {
    data object Pass : Verdict
    data class Reject(val reason: String) : Verdict
}

fun interface TransferCheck { suspend fun check(cents: Long): Verdict }

class CompliancePipeline(private val checks: List<TransferCheck>) {
    // For expensive checks: later ones must not run after a rejection
    suspend fun firstProblem(cents: Long): Verdict {
        TODO("short-circuit")
    }

    // For form validation: the user wants to see every problem at once
    suspend fun allProblems(cents: Long): List<String> =
        TODO("collect every reason")
}
