package libsys.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * The aggregate: members, their loans and the money between them. Every rule the batch applies
 * is a method here, and each checks its conditions in the order the legacy did, because the
 * first failed check decides the error a member sees.
 *
 * Iteration order is part of the contract: members in join order, loans in borrow order
 * (LinkedHashMap keeps insertion order; renewing a loan doesn't move it).
 */
class Library {
    private val membersById = LinkedHashMap<String, Member>()
    private val loansByItem = LinkedHashMap<String, Loan>()
    private val billedMonths = HashSet<YearMonth>()
    private var fines = Money.ZERO
    private var payments = Money.ZERO
    private var fees = Money.ZERO
    private var replacements = Money.ZERO
    private var waived = Money.ZERO

    data class Joined(val member: Member, val firstMonth: Money)
    data class Returned(val loan: Loan, val daysLate: Long, val fine: Money, val balance: Money)
    data class Lost(val loan: Loan, val charge: Money, val fine: Money, val balance: Money)
    data class Paid(val member: Member, val amount: Money, val reinstated: Boolean)
    data class Waived(val member: Member, val amount: Money)
    data class PlanChanged(val member: Member, val from: Plan, val to: Plan)
    data class Bill(val member: Member, val fee: Money, val suspendedNow: Boolean)
    data class BillingRun(val month: YearMonth, val bills: List<Bill>, val total: Money)
    data class Totals(val fines: Money, val payments: Money, val fees: Money, val replacements: Money, val waived: Money)

    /** In join order. */
    val members: Collection<Member> get() = membersById.values

    /** In borrow order. */
    val loans: Collection<Loan> get() = loansByItem.values

    val totals get() = Totals(fines, payments, fees, replacements, waived)

    fun join(id: String, name: String, planText: String, day: LocalDate): Joined {
        if (id in membersById) throw Rejection("member exists $id")
        val plan = Plan.parse(planText) ?: throw Rejection("bad plan '$planText'")
        val m = Member(id, name, plan, day)
        val first = plan.firstMonthFee(day)
        m.balance += first
        fees += first
        membersById[id] = m
        return Joined(m, first)
    }

    fun borrow(memberId: String, item: String, title: String, day: LocalDate): Loan {
        val m = member(memberId)
        when {
            !m.isActive -> throw Rejection("member left $memberId")
            m.isSuspended -> throw Rejection("member suspended $memberId")
            m.balance > BORROWING_LIMIT -> throw Rejection("member owes $memberId ${m.balance}")
            m.openLoans >= m.plan.maxLoans -> throw Rejection("limit reached $memberId ${m.plan.maxLoans}")
            item in loansByItem -> throw Rejection("item on loan $item")
        }
        val loan = Loan(item, title, memberId, m.plan.dueDateFrom(day))
        loansByItem[item] = loan
        m.openLoans++
        return loan
    }

    fun giveBack(memberId: String, item: String, day: LocalDate): Returned {
        val m = member(memberId)
        val loan = loanOf(m, item)
        val late = loan.daysLateOn(day)
        val fine = m.plan.fineFor(late)
        m.balance += fine
        fines += fine
        close(m, loan)
        return Returned(loan, late, fine, m.balance)
    }

    fun reportLost(memberId: String, item: String, day: LocalDate): Lost {
        val m = member(memberId)
        val loan = loanOf(m, item)
        val fine = m.plan.fineFor(loan.daysLateOn(day))
        m.balance += REPLACEMENT_COST + fine
        fines += fine
        replacements += REPLACEMENT_COST
        close(m, loan)
        return Lost(loan, REPLACEMENT_COST, fine, m.balance)
    }

    fun renew(memberId: String, item: String, day: LocalDate): Loan {
        val m = member(memberId)
        val loan = loanOf(m, item)
        val max = m.plan.maxRenewals // FAMILY gets 3: the edge case extractions lose
        when {
            m.isSuspended -> throw Rejection("member suspended $memberId")
            day.isAfter(loan.due) -> throw Rejection("overdue $item") // renewing ON the due date is allowed
            loan.renewals >= max -> throw Rejection("renew limit $item $max")
        }
        loan.renew(m.plan.dueDateFrom(day))
        return loan
    }

    fun pay(memberId: String, amountText: String): Paid {
        val m = member(memberId)
        val amount = Money.parse(amountText)?.takeIf { it.isPositive } ?: throw Rejection("bad amount '$amountText'")
        m.balance -= amount
        payments += amount
        val reinstated = m.isSuspended && !m.balance.isPositive
        if (reinstated) m.isSuspended = false
        return Paid(m, amount, reinstated)
    }

    /** Forgives part of a debt. Unlike PAY, it never lifts a suspension (legacy behaviour, kept). */
    fun waive(memberId: String, amountText: String): Waived {
        val m = member(memberId)
        val asked = Money.parse(amountText)?.takeIf { it.isPositive } ?: throw Rejection("bad amount '$amountText'")
        if (!m.balance.isPositive) throw Rejection("nothing to waive $memberId")
        val amount = minOf(asked, m.balance)
        m.balance -= amount
        waived += amount
        return Waived(m, amount)
    }

    fun changePlan(memberId: String, planText: String): PlanChanged {
        val m = member(memberId)
        if (!m.isActive) throw Rejection("member left $memberId")
        val to = Plan.parse(planText) ?: throw Rejection("bad plan '$planText'")
        val from = m.plan
        if (to == from) throw Rejection("same plan $memberId")
        if (m.openLoans > to.maxLoans) throw Rejection("too many loans $memberId ${m.openLoans}")
        m.plan = to
        return PlanChanged(m, from, to)
    }

    fun leave(memberId: String): Member {
        val m = member(memberId)
        if (!m.isActive) throw Rejection("member left $memberId")
        if (m.openLoans > 0) throw Rejection("has loans $memberId ${m.openLoans}")
        m.isActive = false
        return m
    }

    /** Monthly billing: once per month, active members only, skipping those charged pro rata this month. */
    fun bill(day: LocalDate): BillingRun {
        val month = YearMonth.from(day)
        if (!billedMonths.add(month)) throw Rejection("already billed $month")
        val bills = membersById.values
            .filter { it.isActive && YearMonth.from(it.joined) != month }
            .map { m ->
                m.balance += m.plan.monthlyFee
                val suspendNow = m.balance > SUSPENSION_LIMIT && !m.isSuspended
                if (suspendNow) m.isSuspended = true
                Bill(m, m.plan.monthlyFee, suspendNow)
            }
        val total = bills.fold(Money.ZERO) { sum, b -> sum + b.fee }
        fees += total
        return BillingRun(month, bills, total)
    }

    fun member(id: String): Member = membersById[id] ?: throw Rejection("no such member $id")

    private fun loanOf(m: Member, item: String): Loan {
        val loan = loansByItem[item] ?: throw Rejection("not on loan $item")
        if (loan.memberId != m.id) throw Rejection("wrong member $item")
        return loan
    }

    private fun close(m: Member, loan: Loan) {
        loansByItem.remove(loan.item)
        m.openLoans--
    }

    companion object {
        /** A member who owes more than this can't borrow. */
        val BORROWING_LIMIT = Money(1000)
        /** Billing suspends a member who owes more than this. */
        val SUSPENSION_LIMIT = Money(2500)
        val REPLACEMENT_COST = Money(2000)
    }
}
