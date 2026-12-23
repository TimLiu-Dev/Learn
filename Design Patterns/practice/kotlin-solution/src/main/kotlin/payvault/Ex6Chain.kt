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
        for (check in checks) {
            val verdict = check.check(cents)
            if (verdict is Verdict.Reject) return verdict
        }
        return Verdict.Pass
    }

    // For form validation: the user wants to see every problem at once
    suspend fun allProblems(cents: Long): List<String> =
        checks.map { it.check(cents) }.filterIsInstance<Verdict.Reject>().map { it.reason }
}
