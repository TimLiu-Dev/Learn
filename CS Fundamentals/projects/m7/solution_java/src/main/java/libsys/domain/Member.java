package libsys.domain;

import java.time.LocalDate;

/** A member. Only Library changes one, so the rules that keep these fields consistent live there. */
public final class Member {
    private final String id;
    private final String name;
    private final LocalDate joined;
    private Plan plan;
    private Money balance = Money.ZERO; // owed to the library; negative means in credit
    private boolean active = true;
    private boolean suspended;
    private int openLoans;

    Member(String id, String name, Plan plan, LocalDate joined) {
        this.id = id;
        this.name = name;
        this.plan = plan;
        this.joined = joined;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Plan plan() {
        return plan;
    }

    public LocalDate joined() {
        return joined;
    }

    public Money balance() {
        return balance;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public int openLoans() {
        return openLoans;
    }

    public String status() {
        return !active ? "left" : suspended ? "suspended" : "active";
    }

    void loanOpened() {
        openLoans++;
    }

    void loanClosed() {
        openLoans--;
    }

    void charge(Money amount) {
        balance = balance.plus(amount);
    }

    void credit(Money amount) {
        balance = balance.minus(amount);
    }

    void changePlan(Plan newPlan) {
        plan = newPlan;
    }

    void leave() {
        active = false;
    }

    void suspend() {
        suspended = true;
    }

    void reinstate() {
        suspended = false;
    }
}
