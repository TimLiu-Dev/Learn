sealed interface LoanEvent {
    val copy: String
}
data class Lent(override val copy: String, val member: String) : LoanEvent
data class Returned(override val copy: String, val feeCents: Long) : LoanEvent
data class Withdrawn(override val copy: String) : LoanEvent

fun whoHas(events: List<LoanEvent>): Map<String, String> =
    TODO("replay the events in order: copy -> member, for copies out right now")

fun feesByMember(events: List<LoanEvent>): Map<String, Long> =
    TODO("charge each Returned fee to whoever had that copy")
