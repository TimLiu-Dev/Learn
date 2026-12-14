package libsys.domain

import java.time.LocalDate

/** A business rule said no. The message is the reason the batch reports, e.g. "item on loan B0001". */
class Rejection(reason: String) : RuntimeException(reason, null, false, false)

/** A member. Setters are internal: only Library changes one, so its rules keep the fields consistent. */
class Member internal constructor(val id: String, val name: String, plan: Plan, val joined: LocalDate) {
    var plan = plan
        internal set
    var balance = Money.ZERO // owed to the library; negative means in credit
        internal set
    var isActive = true
        internal set
    var isSuspended = false
        internal set
    var openLoans = 0
        internal set

    val status get() = when {
        !isActive -> "left"
        isSuspended -> "suspended"
        else -> "active"
    }
}

/** One item out on loan. */
class Loan internal constructor(val item: String, val title: String, val memberId: String, due: LocalDate) {
    var due = due
        private set
    var renewals = 0
        private set

    fun daysLateOn(day: LocalDate) = Plan.daysLate(due, day)

    internal fun renew(newDue: LocalDate) {
        due = newDue
        renewals++
    }
}
