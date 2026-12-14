package libsys.application;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import libsys.domain.Library;
import libsys.domain.Loan;
import libsys.domain.Member;
import libsys.domain.Money;
import libsys.domain.Plan;

/** The read side: every report the batch prints. Formats are the batch's output contract. */
final class Reports {

    private final Library library;
    private final ActivityLog activity;
    private final Output out;

    Reports(Library library, ActivityLog activity, Output out) {
        this.library = library;
        this.activity = activity;
        this.out = out;
    }

    void overdue(LocalDate asOf) {
        out.line("REPORT OVERDUE " + asOf);
        record Row(Loan loan, long late) {}
        // Stable sort, biggest lateness first: equal lateness keeps borrow order.
        // (sortedBy(late).reversed() would flip the ties: one of the seeded bugs.)
        List<Row> rows = library.loans().stream()
                .map(l -> new Row(l, l.daysLateOn(asOf)))
                .filter(r -> r.late > 0)
                .sorted(Comparator.comparingLong(Row::late))
                .toList()
                .reversed();
        if (rows.isEmpty()) {
            out.line("  (none)");
        }
        for (Row r : rows) {
            Loan l = r.loan;
            Money fine = library.member(l.memberId()).plan().fineFor(r.late);
            out.line("  " + l.memberId() + " " + l.item() + " " + l.title() + " due " + l.due() + " late " + r.late
                    + " fine " + fine);
        }
        out.line("  overdue " + rows.size());
    }

    void balances(LocalDate asOf) {
        out.line("REPORT BALANCES " + asOf);
        List<Member> owing = library.members().stream()
                .filter(m -> m.balance().cents() != 0)
                .sorted(Comparator.comparing(Member::balance).reversed().thenComparing(Member::id))
                .toList();
        if (owing.isEmpty()) {
            out.line("  (none)");
        }
        Money owed = Money.ZERO;
        Money credit = Money.ZERO;
        for (Member m : owing) {
            if (m.balance().isPositive()) {
                out.line("  " + m.id() + " " + m.name() + " owes " + m.balance());
                owed = owed.plus(m.balance());
            } else {
                out.line("  " + m.id() + " " + m.name() + " in credit " + m.balance().negate());
                credit = credit.plus(m.balance().negate());
            }
        }
        out.line("  owed " + owed + " credit " + credit);
    }

    void activity(LocalDate asOf) {
        out.line("REPORT ACTIVITY " + asOf);
        for (Member m : library.members()) {
            ActivityLog.Counts c = activity.of(m.id());
            out.line("  " + m.id() + " borrows " + c.borrows() + " returns " + c.returns() + " renewals " + c.renewals());
        }
        out.line("  members " + library.members().size());
    }

    void plans(LocalDate asOf) {
        out.line("REPORT PLANS " + asOf);
        for (Plan p : Plan.values()) {
            long count = library.members().stream().filter(m -> m.isActive() && m.plan() == p).count();
            out.line("  " + p + " " + count + " members " + p.monthlyFee().times(count) + "/month");
        }
    }

    void statement(String memberId) {
        Member m = library.member(memberId);
        out.line("STATEMENT " + m.id() + " " + m.name());
        out.line("  plan " + m.plan() + " since " + m.joined());
        // Ordered by the string due + item, as the legacy's TreeMap key did: "B10" before "B9".
        library.loans().stream()
                .filter(l -> l.memberId().equals(m.id()))
                .sorted(Comparator.comparing((Loan l) -> l.due() + l.item()))
                .forEach(l -> out.line("  " + l.item() + " " + l.title() + " due " + l.due() + " renewals " + l.renewals()));
        out.line("  balance " + m.balance() + " status " + m.status());
    }

    void summary(LocalDate today, int lines, int events, int errors) {
        out.line("== SUMMARY ==");
        out.line("lines " + lines + ", events " + events + ", errors " + errors);
        int active = 0;
        int left = 0;
        int suspended = 0;
        Money owed = Money.ZERO;
        Money credit = Money.ZERO;
        for (Member m : library.members()) {
            if (m.isActive()) {
                active++;
                if (m.isSuspended()) {
                    suspended++;
                }
            } else {
                left++;
            }
            if (m.balance().isPositive()) {
                owed = owed.plus(m.balance());
            } else {
                credit = credit.minus(m.balance());
            }
        }
        out.line("members " + active + " active, " + left + " left, " + suspended + " suspended");
        long overdue = library.loans().stream().filter(l -> today.isAfter(l.due())).count();
        out.line("loans open " + library.loans().size() + ", overdue " + overdue);
        Library.Totals t = library.totals();
        out.line("fines " + t.fines() + ", payments " + t.payments() + ", fees " + t.fees() + ", lost " + t.replacements()
                + ", waived " + t.waived());
        out.line("balance owed " + owed + ", credit " + credit);
    }
}
