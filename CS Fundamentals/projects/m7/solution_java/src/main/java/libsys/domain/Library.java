package libsys.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The aggregate: members, their loans and the money between them. Every rule the batch applies
 * is a method here, and each checks its conditions in the order the legacy did, because the
 * first failed check decides the error a member sees.
 *
 * Iteration order is part of the contract: members in join order, loans in borrow order
 * (LinkedHashMap keeps insertion order; renewing a loan doesn't move it).
 */
public final class Library {

    /** A member who owes more than this can't borrow. */
    static final Money BORROWING_LIMIT = Money.ofCents(1000);
    /** Billing suspends a member who owes more than this. */
    static final Money SUSPENSION_LIMIT = Money.ofCents(2500);
    static final Money REPLACEMENT_COST = Money.ofCents(2000);

    private final Map<String, Member> members = new LinkedHashMap<>();
    private final Map<String, Loan> loans = new LinkedHashMap<>();
    private final Set<YearMonth> billedMonths = new HashSet<>();
    private Money fines = Money.ZERO;
    private Money payments = Money.ZERO;
    private Money fees = Money.ZERO;
    private Money replacements = Money.ZERO;
    private Money waived = Money.ZERO;

    public record Joined(Member member, Money firstMonth) {}
    public record Returned(Loan loan, long daysLate, Money fine, Money balance) {}
    public record Lost(Loan loan, Money charge, Money fine, Money balance) {}
    public record Paid(Member member, Money amount, boolean reinstated) {}
    public record Waived(Member member, Money amount) {}
    public record PlanChanged(Member member, Plan from, Plan to) {}
    public record Bill(Member member, Money fee, boolean suspendedNow) {}
    public record BillingRun(YearMonth month, List<Bill> bills, Money total) {}
    public record Totals(Money fines, Money payments, Money fees, Money replacements, Money waived) {}

    // ---- commands -----------------------------------------------------------------

    public Joined join(String id, String name, String planText, LocalDate day) {
        if (members.containsKey(id)) {
            throw new Rejection("member exists " + id);
        }
        Plan plan = Plan.parse(planText).orElseThrow(() -> new Rejection("bad plan '" + planText + "'"));
        Member m = new Member(id, name, plan, day);
        Money first = plan.firstMonthFee(day);
        m.charge(first);
        fees = fees.plus(first);
        members.put(id, m);
        return new Joined(m, first);
    }

    public Loan borrow(String memberId, String item, String title, LocalDate day) {
        Member m = existing(memberId);
        if (!m.isActive()) {
            throw new Rejection("member left " + memberId);
        }
        if (m.isSuspended()) {
            throw new Rejection("member suspended " + memberId);
        }
        if (m.balance().isGreaterThan(BORROWING_LIMIT)) {
            throw new Rejection("member owes " + memberId + " " + m.balance());
        }
        if (m.openLoans() >= m.plan().maxLoans()) {
            throw new Rejection("limit reached " + memberId + " " + m.plan().maxLoans());
        }
        if (loans.containsKey(item)) {
            throw new Rejection("item on loan " + item);
        }
        Loan loan = new Loan(item, title, memberId, m.plan().dueDateFrom(day));
        loans.put(item, loan);
        m.loanOpened();
        return loan;
    }

    public Returned giveBack(String memberId, String item, LocalDate day) {
        Member m = existing(memberId);
        Loan loan = loanOf(m, item);
        long late = loan.daysLateOn(day);
        Money fine = m.plan().fineFor(late);
        m.charge(fine);
        fines = fines.plus(fine);
        close(m, loan);
        return new Returned(loan, late, fine, m.balance());
    }

    public Lost reportLost(String memberId, String item, LocalDate day) {
        Member m = existing(memberId);
        Loan loan = loanOf(m, item);
        Money fine = m.plan().fineFor(loan.daysLateOn(day));
        m.charge(REPLACEMENT_COST.plus(fine));
        fines = fines.plus(fine);
        replacements = replacements.plus(REPLACEMENT_COST);
        close(m, loan);
        return new Lost(loan, REPLACEMENT_COST, fine, m.balance());
    }

    public Loan renew(String memberId, String item, LocalDate day) {
        Member m = existing(memberId);
        Loan loan = loanOf(m, item);
        if (m.isSuspended()) {
            throw new Rejection("member suspended " + memberId);
        }
        if (day.isAfter(loan.due())) {
            throw new Rejection("overdue " + item); // renewing ON the due date is allowed
        }
        int max = m.plan().maxRenewals(); // FAMILY gets 3: the edge case extractions lose
        if (loan.renewals() >= max) {
            throw new Rejection("renew limit " + item + " " + max);
        }
        loan.renew(m.plan().dueDateFrom(day));
        return loan;
    }

    public Paid pay(String memberId, String amountText) {
        Member m = existing(memberId);
        Money amount = Money.parse(amountText)
                .filter(Money::isPositive)
                .orElseThrow(() -> new Rejection("bad amount '" + amountText + "'"));
        m.credit(amount);
        payments = payments.plus(amount);
        boolean reinstated = m.isSuspended() && !m.balance().isPositive();
        if (reinstated) {
            m.reinstate();
        }
        return new Paid(m, amount, reinstated);
    }

    /** Forgives part of a debt. Unlike PAY, it never lifts a suspension (legacy behaviour, kept). */
    public Waived waive(String memberId, String amountText) {
        Member m = existing(memberId);
        Money asked = Money.parse(amountText)
                .filter(Money::isPositive)
                .orElseThrow(() -> new Rejection("bad amount '" + amountText + "'"));
        if (!m.balance().isPositive()) {
            throw new Rejection("nothing to waive " + memberId);
        }
        Money amount = asked.min(m.balance());
        m.credit(amount);
        waived = waived.plus(amount);
        return new Waived(m, amount);
    }

    public PlanChanged changePlan(String memberId, String planText) {
        Member m = existing(memberId);
        if (!m.isActive()) {
            throw new Rejection("member left " + memberId);
        }
        Plan to = Plan.parse(planText).orElseThrow(() -> new Rejection("bad plan '" + planText + "'"));
        Plan from = m.plan();
        if (to == from) {
            throw new Rejection("same plan " + memberId);
        }
        if (m.openLoans() > to.maxLoans()) {
            throw new Rejection("too many loans " + memberId + " " + m.openLoans());
        }
        m.changePlan(to);
        return new PlanChanged(m, from, to);
    }

    public Member leave(String memberId) {
        Member m = existing(memberId);
        if (!m.isActive()) {
            throw new Rejection("member left " + memberId);
        }
        if (m.openLoans() > 0) {
            throw new Rejection("has loans " + memberId + " " + m.openLoans());
        }
        m.leave();
        return m;
    }

    /** Monthly billing: once per month, active members only, skipping those charged pro rata this month. */
    public BillingRun bill(LocalDate day) {
        YearMonth month = YearMonth.from(day);
        if (!billedMonths.add(month)) {
            throw new Rejection("already billed " + month);
        }
        List<Bill> bills = new ArrayList<>();
        Money total = Money.ZERO;
        for (Member m : members.values()) {
            if (!m.isActive() || YearMonth.from(m.joined()).equals(month)) {
                continue;
            }
            Money fee = m.plan().monthlyFee();
            m.charge(fee);
            total = total.plus(fee);
            boolean suspendNow = m.balance().isGreaterThan(SUSPENSION_LIMIT) && !m.isSuspended();
            if (suspendNow) {
                m.suspend();
            }
            bills.add(new Bill(m, fee, suspendNow));
        }
        fees = fees.plus(total);
        return new BillingRun(month, bills, total);
    }

    // ---- queries ------------------------------------------------------------------

    public Member member(String id) {
        return existing(id);
    }

    public Optional<Member> findMember(String id) {
        return Optional.ofNullable(members.get(id));
    }

    /** In join order. */
    public Collection<Member> members() {
        return Collections.unmodifiableCollection(members.values());
    }

    /** In borrow order. */
    public Collection<Loan> loans() {
        return Collections.unmodifiableCollection(loans.values());
    }

    public Totals totals() {
        return new Totals(fines, payments, fees, replacements, waived);
    }

    // ---- helpers ------------------------------------------------------------------

    private Member existing(String id) {
        Member m = members.get(id);
        if (m == null) {
            throw new Rejection("no such member " + id);
        }
        return m;
    }

    private Loan loanOf(Member m, String item) {
        Loan loan = loans.get(item);
        if (loan == null) {
            throw new Rejection("not on loan " + item);
        }
        if (!loan.memberId().equals(m.id())) {
            throw new Rejection("wrong member " + item);
        }
        return loan;
    }

    private void close(Member m, Loan loan) {
        loans.remove(loan.item());
        m.loanClosed();
    }
}
