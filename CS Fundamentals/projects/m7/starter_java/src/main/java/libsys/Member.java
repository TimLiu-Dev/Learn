package libsys;

import java.util.Date;

/**
 * Library member.
 *
 * NOTE: balance is in dollars. (TS 2014)
 */
public class Member {
    public String id;
    public String name;
    public String plan;          // STANDARD, STUDENT, SENIOR, FAMILY (see Constants)
    public long bal;             // what the member owes us, in cents. negative = credit
    public boolean active = true;
    public boolean suspended;
    public String joined;        // yyyy-MM-dd
    public int loanCount;        // kept in sync by LibrarySystem (mostly)
    public Date lastNotified;    // used by EmailNotifier

    public Member(String id, String name, String plan, String joined) {
        this.id = id;
        this.name = name;
        this.plan = plan;
        this.joined = joined;
    }

    public String getId() {
        return id;
    }

    // returns true if member is allowed to borrow
    public boolean isOk() {
        return active;
    }

    public String toString() {
        return id + " " + name + " (" + plan + ")";
    }
}
