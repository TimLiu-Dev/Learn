package libsys.application;

import java.time.Clock;
import java.time.LocalDate;
import libsys.domain.Library;
import libsys.domain.Loan;
import libsys.domain.Rejection;

/**
 * The use case: run one batch file through the library and report on it.
 * It knows nothing about files, consoles or the system clock; those come in through ports.
 */
public final class BatchService {

    public static final String VERSION = "2.3";

    private final Library library = new Library();
    private final ActivityLog activity = new ActivityLog();
    private final Output out;
    private final LocalDate today;
    private final Reports reports;
    private int lines;
    private int events;
    private int errors;

    public BatchService(Output out, Clock clock) {
        this.out = out;
        this.today = LocalDate.now(clock);
        this.reports = new Reports(library, activity, out);
    }

    /** Runs the whole batch and returns the exit code: 0, or 1 if any line was rejected. */
    public int run(EventSource source, String inputName) {
        out.line("LIBSYS BATCH " + VERSION);
        out.line("Run date: " + today);
        out.line("Input: " + inputName);
        source.forEach(this::handle);
        reports.summary(today, lines, events, errors);
        return errors > 0 ? 1 : 0;
    }

    void handle(Event event) {
        lines++;
        try {
            execute(CommandParser.parse(event.fields(), today));
            events++;
            activity.accepted(event.raw());
        } catch (Rejection r) {
            errors++;
            out.line("ERR line " + event.lineNumber() + ": " + r.getMessage());
        }
    }

    private void execute(Command command) {
        switch (command) {
            case Command.Join c -> {
                var joined = library.join(c.memberId(), c.name(), c.plan(), c.day());
                var m = joined.member();
                out.line("OK join " + m.id() + " " + m.name() + " " + m.plan() + " first month " + joined.firstMonth());
            }
            case Command.Borrow c -> {
                Loan loan = library.borrow(c.memberId(), c.item(), c.title(), c.day());
                out.line("OK borrow " + c.memberId() + " " + c.item() + " due " + loan.due());
            }
            case Command.Return c -> {
                var r = library.giveBack(c.memberId(), c.item(), c.day());
                out.line(r.daysLate() > 0
                        ? "OK return " + c.memberId() + " " + c.item() + " late " + r.daysLate() + " fine " + r.fine()
                                + " balance " + r.balance()
                        : "OK return " + c.memberId() + " " + c.item() + " on time");
            }
            case Command.Lost c -> {
                var l = library.reportLost(c.memberId(), c.item(), c.day());
                out.line("OK lost " + c.memberId() + " " + c.item() + " charge " + l.charge() + " fine " + l.fine()
                        + " balance " + l.balance());
            }
            case Command.Renew c -> {
                Loan loan = library.renew(c.memberId(), c.item(), c.day());
                out.line("OK renew " + c.memberId() + " " + c.item() + " due " + loan.due() + " renewal " + loan.renewals());
            }
            case Command.Pay c -> {
                var p = library.pay(c.memberId(), c.amount());
                out.line("OK pay " + p.member().id() + " " + p.amount() + " balance " + p.member().balance()
                        + (p.reinstated() ? " reinstated" : ""));
            }
            case Command.Waive c -> {
                var w = library.waive(c.memberId(), c.amount());
                out.line("OK waive " + w.member().id() + " " + w.amount() + " balance " + w.member().balance());
            }
            case Command.Upgrade c -> {
                var p = library.changePlan(c.memberId(), c.plan());
                out.line("OK upgrade " + p.member().id() + " " + p.from() + " -> " + p.to());
            }
            case Command.Leave c -> {
                var m = library.leave(c.memberId());
                out.line("OK leave " + m.id() + " balance " + m.balance());
            }
            case Command.Statement c -> reports.statement(c.memberId());
            case Command.Bill c -> {
                var run = library.bill(c.day());
                for (var bill : run.bills()) {
                    out.line("BILL " + bill.member().id() + " " + bill.fee() + " balance " + bill.member().balance());
                    if (bill.suspendedNow()) {
                        out.line("SUSPEND " + bill.member().id() + " owes " + bill.member().balance());
                    }
                }
                out.line("BILL " + run.month() + " members " + run.bills().size() + " total " + run.total());
            }
            case Command.Report c -> {
                switch (c.kind()) {
                    case OVERDUE -> reports.overdue(c.day());
                    case BALANCES -> reports.balances(c.day());
                    case ACTIVITY -> reports.activity(c.day());
                    case PLANS -> reports.plans(c.day());
                }
            }
        }
    }
}
