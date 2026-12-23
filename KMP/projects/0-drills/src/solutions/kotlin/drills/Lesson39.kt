package drills

import kotlinx.coroutines.CancellationException

class ShadowRunner(private val sampled: () -> Boolean, private val report: (Mismatch) -> Unit) {
    suspend fun <T> run(operation: String, legacy: suspend () -> T, shared: suspend () -> T): T {
        val expected = legacy()
        if (sampled()) {
            try {
                val actual = shared()
                if (actual != expected) report(Mismatch(operation, expected.toString(), actual.toString()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                report(Mismatch(operation, expected.toString(), "threw ${e.message}"))
            }
        }
        return expected
    }
}
