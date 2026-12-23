package drills

/**
 * Migrate safely: run the new shared code in the shadow of the legacy code.
 *  - Always return the legacy result.
 *  - When sampled() is true, also run shared() and report a Mismatch if the results differ.
 *  - If shared() throws, report a Mismatch whose shared text is "threw <message>".
 *    The user must never notice. Cancellation still passes through.
 *  - If legacy() throws, behave exactly as before: let it out and skip shared().
 */
class ShadowRunner(private val sampled: () -> Boolean, private val report: (Mismatch) -> Unit) {
    suspend fun <T> run(operation: String, legacy: suspend () -> T, shared: suspend () -> T): T = TODO("Lesson 39")
}
