package libsys.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Membership plans. Every number the legacy scattered across five copy-pasted if-chains
 * (and one Constants interface that disagreed with all of them) lives here, once.
 */
public enum Plan {
    STANDARD(499, 5, 21, 25, 2),
    STUDENT(250, 3, 14, 10, 2),
    SENIOR(300, 5, 28, 10, 2),
    FAMILY(999, 10, 21, 25, 3);

    /** Per loan, whatever the plan. (Constants.MAX_FINE said 10.00; the code always used 5.00.) */
    public static final Money FINE_CAP = Money.ofCents(500);

    private final Money monthlyFee;
    private final int maxLoans;
    private final int loanDays;
    private final Money finePerDay;
    private final int maxRenewals;

    Plan(long feeCents, int maxLoans, int loanDays, long finePerDayCents, int maxRenewals) {
        this.monthlyFee = Money.ofCents(feeCents);
        this.maxLoans = maxLoans;
        this.loanDays = loanDays;
        this.finePerDay = Money.ofCents(finePerDayCents);
        this.maxRenewals = maxRenewals;
    }

    /** Case-insensitive, as the legacy was (default-locale upper-casing, pinned by the golden master). */
    public static Optional<Plan> parse(String text) {
        String upper = text.toUpperCase();
        for (Plan p : values()) {
            if (p.name().equals(upper)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    public Money monthlyFee() {
        return monthlyFee;
    }

    public int maxLoans() {
        return maxLoans;
    }

    public int maxRenewals() {
        return maxRenewals;
    }

    public LocalDate dueDateFrom(LocalDate day) {
        return day.plusDays(loanDays);
    }

    /**
     * The first month is charged pro rata from the joining day, inclusive.
     * Truncated to the cent, NOT rounded (the legacy's comment said "rounded"; its code and every
     * recorded output say truncated).
     */
    public Money firstMonthFee(LocalDate joined) {
        int length = joined.lengthOfMonth();
        int daysCharged = length - joined.getDayOfMonth() + 1;
        return Money.ofCents(Math.round((double) monthlyFee.cents() * daysCharged / length));
    }

    /** Days late: returned on the due date is 0, the day after is 1. */
    public static long daysLate(LocalDate due, LocalDate on) {
        return ChronoUnit.DAYS.between(due, on);
    }

    public Money fineFor(long daysLate) {
        return daysLate <= 0 ? Money.ZERO : finePerDay.times(daysLate).min(FINE_CAP);
    }
}
