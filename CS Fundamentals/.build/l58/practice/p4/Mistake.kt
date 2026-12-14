sealed interface LoanEvent {
    val copy: String
}
data class Lent(override val copy: String, val member: String) : LoanEvent
data class Returned(override val copy: String, val feeCents: Long) : LoanEvent
data class Withdrawn(override val copy: String) : LoanEvent

fun whoHas(events: List<LoanEvent>): Map<String, String> =
    events.fold(mapOf()) { out, e ->
        when (e) {
            is Lent -> out + (e.copy to e.member)
            is Returned, is Withdrawn -> out - e.copy
        }
    }

// The mistake: look up the borrower in TODAY's state instead of replaying to that moment.
fun feesByMember(events: List<LoanEvent>): Map<String, Long> {
    val now = whoHas(events) + events.filterIsInstance<Lent>().associate { it.copy to it.member }
    return events.filterIsInstance<Returned>()
        .groupBy({ now.getValue(it.copy) }, { it.feeCents })
        .mapValues { (_, fees) -> fees.sum() }
}
