sealed interface LoanEvent {
    val copy: String
}
data class Lent(override val copy: String, val member: String) : LoanEvent
data class Returned(override val copy: String, val feeCents: Long) : LoanEvent
data class Withdrawn(override val copy: String) : LoanEvent

// State is a left fold over the events: start empty, apply each one in order (L14).
fun whoHas(events: List<LoanEvent>): Map<String, String> =
    events.fold(mapOf()) { out, e ->
        when (e) {
            is Lent -> out + (e.copy to e.member)
            is Returned, is Withdrawn -> out - e.copy
        }
    }

fun feesByMember(events: List<LoanEvent>): Map<String, Long> {
    val holder = mutableMapOf<String, String>()   // the projection needs its own small state
    val fees = mutableMapOf<String, Long>()
    for (e in events) {
        when (e) {
            is Lent -> holder[e.copy] = e.member
            is Returned -> holder.remove(e.copy)?.let { m -> fees[m] = (fees[m] ?: 0) + e.feeCents }
            is Withdrawn -> holder.remove(e.copy)
        }
    }
    return fees
}
