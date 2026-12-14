package libsys.application

import java.time.Clock
import java.time.LocalDate
import libsys.domain.Library
import libsys.domain.Rejection

/**
 * The use case: run one batch file through the library and report on it.
 * It knows nothing about files, consoles or the system clock; those come in through ports.
 */
class BatchService(private val out: Output, clock: Clock) {
    private val library = Library()
    private val activity = ActivityLog()
    private val today: LocalDate = LocalDate.now(clock)
    private val reports = Reports(library, activity, out)
    private var lines = 0
    private var events = 0
    private var errors = 0

    /** Runs the whole batch and returns the exit code: 0, or 1 if any line was rejected. */
    fun run(source: EventSource, inputName: String): Int {
        out.line("LIBSYS BATCH $VERSION")
        out.line("Run date: $today")
        out.line("Input: $inputName")
        source.forEach(::handle)
        reports.summary(today, lines, events, errors)
        return if (errors > 0) 1 else 0
    }

    private fun handle(event: Event) {
        lines++
        try {
            execute(Command.parse(event.fields, today))
            events++
            activity.accepted(event.raw)
        } catch (r: Rejection) {
            errors++
            out.line("ERR line ${event.lineNumber}: ${r.message}")
        }
    }

    private fun execute(c: Command) {
        when (c) {
            is Command.Join -> library.join(c.memberId, c.name, c.plan, c.day).let { (m, first) ->
                out.line("OK join ${m.id} ${m.name} ${m.plan} first month $first")
            }
            is Command.Borrow -> library.borrow(c.memberId, c.item, c.title, c.day).let {
                out.line("OK borrow ${c.memberId} ${c.item} due ${it.due}")
            }
            is Command.Return -> library.giveBack(c.memberId, c.item, c.day).let { r ->
                out.line(
                    if (r.daysLate > 0) "OK return ${c.memberId} ${c.item} late ${r.daysLate} fine ${r.fine} balance ${r.balance}"
                    else "OK return ${c.memberId} ${c.item} on time"
                )
            }
            is Command.Lost -> library.reportLost(c.memberId, c.item, c.day).let { l ->
                out.line("OK lost ${c.memberId} ${c.item} charge ${l.charge} fine ${l.fine} balance ${l.balance}")
            }
            is Command.Renew -> library.renew(c.memberId, c.item, c.day).let {
                out.line("OK renew ${c.memberId} ${c.item} due ${it.due} renewal ${it.renewals}")
            }
            is Command.Pay -> library.pay(c.memberId, c.amount).let { p ->
                out.line("OK pay ${p.member.id} ${p.amount} balance ${p.member.balance}" + if (p.reinstated) " reinstated" else "")
            }
            is Command.Waive -> library.waive(c.memberId, c.amount).let { w ->
                out.line("OK waive ${w.member.id} ${w.amount} balance ${w.member.balance}")
            }
            is Command.Upgrade -> library.changePlan(c.memberId, c.plan).let { p ->
                out.line("OK upgrade ${p.member.id} ${p.from} -> ${p.to}")
            }
            is Command.Leave -> library.leave(c.memberId).let { m -> out.line("OK leave ${m.id} balance ${m.balance}") }
            is Command.Statement -> reports.statement(c.memberId)
            is Command.Bill -> library.bill(c.day).let { run ->
                for (b in run.bills) {
                    out.line("BILL ${b.member.id} ${b.fee} balance ${b.member.balance}")
                    if (b.suspendedNow) out.line("SUSPEND ${b.member.id} owes ${b.member.balance}")
                }
                out.line("BILL ${run.month} members ${run.bills.size} total ${run.total}")
            }
            is Command.Report -> when (c.kind) {
                Command.ReportKind.OVERDUE -> reports.overdue(c.day)
                Command.ReportKind.BALANCES -> reports.balances(c.day)
                Command.ReportKind.ACTIVITY -> reports.activity(c.day)
                Command.ReportKind.PLANS -> reports.plans(c.day)
            }
        }
    }

    companion object {
        const val VERSION = "2.3"
    }
}
