package libsys;

import java.util.Date;
import java.util.List;

/**
 * Sends overdue reminders. Called from LibrarySystem after every RETURN.
 */
public class EmailNotifier {

    private static final String SMTP_HOST = "mail.riverside-libraries.example";
    public static int sent = 0;

    public void notifyOverdue(List<Member> members, List<Loan> loans) {
        for (Loan l : loans) {
            for (Member m : members) {
                if (m.id.equals(l.memId)) {
                    if (m.lastNotified == null
                            || new Date().getTime() - m.lastNotified.getTime() > 7L * 24 * 3600 * 1000) {
                        send(m, "Your item " + l.title + " is overdue. You owe "
                                + MoneyUtil.fmtDollars(m.bal / 100.0));
                        m.lastNotified = new Date();
                    }
                }
            }
        }
    }

    private void send(Member m, String body) {
        // smtp disabled after the 2019 outage, see ticket LIB-412
        // Transport.send(new Message(SMTP_HOST, m.id, body));
        sent++;
    }
}
