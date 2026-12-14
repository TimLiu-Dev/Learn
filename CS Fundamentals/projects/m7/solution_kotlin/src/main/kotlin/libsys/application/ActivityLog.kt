package libsys.application

/**
 * Counts borrows, returns and renewals per member as lines are accepted, so the report is one
 * pass over the members instead of members x history (the legacy's O(n^2)).
 *
 * It keeps the legacy's quirk on purpose: counts come from a naive split of the RAW line,
 * untrimmed and case-sensitive, so " BORROW" or "borrow" lines are processed but never counted.
 */
internal class ActivityLog {
    data class Counts(val borrows: Int, val returns: Int, val renewals: Int)

    private val byMember = HashMap<String, IntArray>()

    fun accepted(rawLine: String) {
        // Java's split(",") drops trailing empty strings; Kotlin's split doesn't. Match Java.
        val p = rawLine.split(",").dropLastWhile { it.isEmpty() }
        if (p.size <= 2) return
        val slot = when (p[1]) {
            "BORROW" -> 0
            "RETURN" -> 1
            "RENEW" -> 2
            else -> return
        }
        byMember.getOrPut(p[2]) { IntArray(3) }[slot]++
    }

    fun of(memberId: String): Counts {
        val c = byMember[memberId] ?: IntArray(3)
        return Counts(c[0], c[1], c[2])
    }
}
