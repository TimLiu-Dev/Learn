/** Kotlin side snippet matching M03 BookingService invariants */
data class BookingKt(val id: String, val startEpoch: Long, val endEpoch: Long)

fun findConflictsKt(existing: List<BookingKt>, candidate: BookingKt): List<BookingKt> =
    existing
        .filter { candidate.startEpoch < it.endEpoch && candidate.endEpoch > it.startEpoch }
        .sortedWith(compareBy({ it.startEpoch }, { it.endEpoch }))
