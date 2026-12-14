package libsys.application;

import java.time.LocalDate;

/** What one input line asks for, already checked for shape (fields, date) but not for business rules. */
public sealed interface Command {
    LocalDate day();

    record Join(LocalDate day, String memberId, String name, String plan) implements Command {}
    record Borrow(LocalDate day, String memberId, String item, String title) implements Command {}
    record Return(LocalDate day, String memberId, String item) implements Command {}
    record Lost(LocalDate day, String memberId, String item) implements Command {}
    record Renew(LocalDate day, String memberId, String item) implements Command {}
    record Pay(LocalDate day, String memberId, String amount) implements Command {}
    record Waive(LocalDate day, String memberId, String amount) implements Command {}
    record Upgrade(LocalDate day, String memberId, String plan) implements Command {}
    record Leave(LocalDate day, String memberId) implements Command {}
    record Statement(LocalDate day, String memberId) implements Command {}
    record Bill(LocalDate day) implements Command {}
    record Report(LocalDate day, ReportKind kind) implements Command {}

    enum ReportKind { OVERDUE, BALANCES, ACTIVITY, PLANS }
}
