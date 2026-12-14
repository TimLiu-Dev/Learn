package libsys.application

import java.time.LocalDate
import libsys.domain.Library
import libsys.domain.Member
import libsys.domain.Money
import libsys.domain.Plan

/** The read side: every report the batch prints. Formats are the batch's output contract. */
internal class Reports(private val library: Library, private val activity: ActivityLog, private val out: Output) {

    fun overdue(asOf: LocalDate) {
        out.line("REPORT OVERDUE $asOf")
        // sortedByDescending is stable: equal lateness keeps borrow order.
        // (sortedBy { late }.reversed() would flip the ties: one of the seeded bugs.)
        val rows = library.loans
            .map { it to it.daysLateOn(asOf) }
            .filter { (_, late) -> late > 0 }
            .sortedByDescending { (_, late) -> late }
        if (rows.isEmpty()) out.line("  (none)")
        for ((l, late) in rows) {
            val fine = library.member(l.memberId).plan.fineFor(late)
            out.line("  ${l.memberId} ${l.item} ${l.title} due ${l.due} late $late fine $fine")
        }
        out.line("  overdue ${rows.size}")
    }

    fun balances(asOf: LocalDate) {
        out.line("REPORT BALANCES $asOf")
        val owing = library.members
            .filter { it.balance != Money.ZERO }
            .sortedWith(compareByDescending<Member> { it.balance }.thenBy { it.id })
        if (owing.isEmpty()) out.line("  (none)")
        var owed = Money.ZERO
        var credit = Money.ZERO
        for (m in owing) {
            if (m.balance.isPositive) {
                out.line("  ${m.id} ${m.name} owes ${m.balance}")
                owed += m.balance
            } else {
                out.line("  ${m.id} ${m.name} in credit ${-m.balance}")
                credit += -m.balance
            }
        }
        out.line("  owed $owed credit $credit")
    }

    fun activity(asOf: LocalDate) {
        out.line("REPORT ACTIVITY $asOf")
        for (m in library.members) {
            val c = activity.of(m.id)
            out.line("  ${m.id} borrows ${c.borrows} returns ${c.returns} renewals ${c.renewals}")
        }
        out.line("  members ${library.members.size}")
    }

    fun plans(asOf: LocalDate) {
        out.line("REPORT PLANS $asOf")
        for (p in Plan.entries) {
            val count = library.members.count { it.isActive && it.plan == p }.toLong()
            out.line("  $p $count members ${p.monthlyFee * count}/month")
        }
    }

    fun statement(memberId: String) {
        val m = library.member(memberId)
        out.line("STATEMENT ${m.id} ${m.name}")
        out.line("  plan ${m.plan} since ${m.joined}")
        // Ordered by the string due + item, as the legacy's TreeMap key did: "B10" before "B9".
        library.loans.filter { it.memberId == m.id }
            .sortedBy { "${it.due}${it.item}" }
            .forEach { out.line("  ${it.item} ${it.title} due ${it.due} renewals ${it.renewals}") }
        out.line("  balance ${m.balance} status ${m.status}")
    }

    fun summary(today: LocalDate, lines: Int, events: Int, errors: Int) {
        val members = library.members
        out.line("== SUMMARY ==")
        out.line("lines $lines, events $events, errors $errors")
        val active = members.count { it.isActive }
        val suspended = members.count { it.isActive && it.isSuspended }
        out.line("members $active active, ${members.size - active} left, $suspended suspended")
        val overdue = library.loans.count { today.isAfter(it.due) }
        out.line("loans open ${library.loans.size}, overdue $overdue")
        val t = library.totals
        out.line("fines ${t.fines}, payments ${t.payments}, fees ${t.fees}, lost ${t.replacements}, waived ${t.waived}")
        val owed = members.filter { it.balance.isPositive }.fold(Money.ZERO) { s, m -> s + m.balance }
        val credit = members.filter { !it.balance.isPositive }.fold(Money.ZERO) { s, m -> s - m.balance }
        out.line("balance owed $owed, credit $credit")
    }
}
