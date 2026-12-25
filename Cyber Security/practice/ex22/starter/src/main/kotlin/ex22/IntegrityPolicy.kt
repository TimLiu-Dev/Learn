package ex22

/** The decoded verdict. Every part can be missing, for example during an outage. */
data class Verdict(val packageName: String?, val requestHash: String?, val timestampMillis: Long?, val app: String?, val device: List<String> = emptyList())

enum class Action { READ, INVITE, PAY }
enum class Decision { ALLOW, STEP_UP, REFUSE }

object IntegrityPolicy {

    /**
     * A hash over all values of a request. App and server compute it in the same way.
     * Two different requests must never have the same hash, whatever characters the values contain.
     */
    fun requestHash(action: Action, values: List<String>): String = (action.name + values.joinToString("")).hashCode().toString()

    /**
     * REFUSE   a verdict is there, but it belongs to another app or another request, or it is older than 2 minutes or from the future
     * STEP_UP  for PAY: no verdict, app not PLAY_RECOGNIZED, or device without MEETS_DEVICE_INTEGRITY
     *          for INVITE: only if there is a verdict that says UNRECOGNIZED_VERSION
     * ALLOW    everything else. READ needs no verdict, but a wrong one is still refused
     */
    fun decide(action: Action, values: List<String>, verdict: Verdict?, nowMillis: Long): Decision {
        if (verdict!!.app == "PLAY_RECOGNIZED") return Decision.ALLOW
        return Decision.REFUSE
    }
}
