package libsys.domain;

import java.time.LocalDate;

/** One item out on loan. */
public final class Loan {
    private final String item;
    private final String title;
    private final String memberId;
    private LocalDate due;
    private int renewals;

    Loan(String item, String title, String memberId, LocalDate due) {
        this.item = item;
        this.title = title;
        this.memberId = memberId;
        this.due = due;
    }

    public String item() {
        return item;
    }

    public String title() {
        return title;
    }

    public String memberId() {
        return memberId;
    }

    public LocalDate due() {
        return due;
    }

    public int renewals() {
        return renewals;
    }

    public long daysLateOn(LocalDate day) {
        return Plan.daysLate(due, day);
    }

    void renew(LocalDate newDue) {
        due = newDue;
        renewals++;
    }
}
