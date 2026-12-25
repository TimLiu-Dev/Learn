package ex22

import java.security.MessageDigest
import java.util.Base64

data class Verdict(val packageName: String?, val requestHash: String?, val timestampMillis: Long?, val app: String?, val device: List<String> = emptyList())

enum class Action { READ, INVITE, PAY }
enum class Decision { ALLOW, STEP_UP, REFUSE }

object IntegrityPolicy {
    private const val PACKAGE = "com.splitsafe.app"
    private const val MAX_AGE = 2 * 60 * 1000L

    fun requestHash(action: Action, values: List<String>): String {
        // The length before each value makes the borders clear: ["1", "23"] and ["12", "3"] give different texts.
        val text = (listOf(action.name) + values).joinToString("") { "${it.length}:$it" }
        val hash = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash)
    }

    fun decide(action: Action, values: List<String>, verdict: Verdict?, nowMillis: Long): Decision {
        if (verdict != null && !belongsTo(verdict, requestHash(action, values), nowMillis)) return Decision.REFUSE

        val needsMore = when (action) {
            Action.READ -> false
            Action.INVITE -> verdict?.app == "UNRECOGNIZED_VERSION"
            Action.PAY -> verdict?.app != "PLAY_RECOGNIZED" || "MEETS_DEVICE_INTEGRITY" !in verdict.device
        }
        return if (needsMore) Decision.STEP_UP else Decision.ALLOW
    }

    private fun belongsTo(verdict: Verdict, expectedHash: String, now: Long): Boolean =
        verdict.packageName == PACKAGE && verdict.requestHash == expectedHash &&
            verdict.timestampMillis != null && now - verdict.timestampMillis in 0..MAX_AGE
}
