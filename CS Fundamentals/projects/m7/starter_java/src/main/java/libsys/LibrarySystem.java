package libsys;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Main class for the library system. Reads the events file and processes
 * each line, then prints the summary.
 *
 * Originally written by T.S. for the 2014 migration off the mainframe.
 * Extended many times since. Please keep everything in here so it is easy to find.
 *
 * @author tsmith
 * @author contractor-03
 * @version 2.3
 */
public class LibrarySystem {

    // ---- state ----------------------------------------------------------
    public static List<Member> members = new ArrayList<Member>();
    public static List<Loan> loans = new ArrayList<Loan>();
    public static List<String> history = new ArrayList<String>();
    public static Set<String> billedMonths = new HashSet<String>();

    public static long totalFines = 0;
    public static long totalPayments = 0;
    public static long totalFees = 0;
    public static long totalLost = 0;
    public static long waived = 0;
    public static int errors = 0;
    public static int lineCount = 0;

    static LocalDate today;
    static boolean failed;          // set by err(), reset for every line
    static String inputName;

    private static LibrarySystem instance;

    private EmailNotifier notifier = new EmailNotifier();

    // static int MAX = 6;   // was 6 before the 2016 policy change

    public static LibrarySystem getInstance() {
        if (instance == null) {
            instance = new LibrarySystem();
        }
        return instance;
    }

    // ---- entry point ----------------------------------------------------

    /**
     * Runs the batch. Returns the exit code.
     */
    public int runBatch(String[] args) {
        long start = System.currentTimeMillis();
        String file = null;
        String todayStr = null;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--today")) {
                if (i + 1 < args.length) {
                    todayStr = args[++i];
                } else {
                    todayStr = "";
                }
            } else if (args[i].startsWith("--")) {
                usage();
                return 2;
            } else {
                file = args[i];
            }
        }
        if (file == null) {
            usage();
            return 2;
        }
        if (todayStr != null) {
            today = DateUtil.parse(todayStr);
            if (today == null) {
                System.out.println("error: bad --today value '" + todayStr + "'");
                return 2;
            }
        } else {
            // so the operators can run it by hand without typing the date
            today = LocalDate.now();
        }

        BufferedReader r;
        try {
            r = new BufferedReader(new FileReader(file));
        } catch (FileNotFoundException e) {
            System.out.println("error: cannot read " + file);
            return 1;
        }
        inputName = new File(file).getName();

        System.out.println("LIBSYS BATCH " + Constants.VERSION);
        System.out.println("Run date: " + DateUtil.SDF.format(new Date()));
        System.out.println("Input: " + inputName);

        int n = 0;
        try {
            String line;
            while ((line = r.readLine()) != null) {
                n++;
                processLine(line, n);
            }
            r.close();
        } catch (IOException e) {
            System.out.println("error: read failed at line " + n + ": " + e.getMessage());
            return 1;
        }

        printSummary();
        long end = System.currentTimeMillis();
        System.out.println("elapsed " + (end - start) + " ms");
        if (errors > 0) {
            return 1;
        }
        return 0;
    }

    private void usage() {
        System.out.println("usage: libbatch --today YYYY-MM-DD <events-file>");
    }

    // ---- line processing ------------------------------------------------

    void processLine(String raw, int n) {
        if (raw.trim().length() == 0 || raw.trim().startsWith("#")) {
            return; // blank or comment
        }
        lineCount++;
        failed = false;
        String[] f = CsvUtil.parseLine(raw);
        if (f.length < 2) {
            err(n, "missing fields");
            return;
        }
        LocalDate d = DateUtil.parse(f[0]);
        if (d == null) {
            err(n, "bad date '" + f[0] + "'");
            return;
        }
        if (d.isAfter(today)) {
            err(n, "future date " + d);
            return;
        }
        String cmd = f[1].toUpperCase();

        if (cmd.equals("JOIN")) {
            doJoin(f, d, n);
        } else if (cmd.equals("BORROW")) {
            // ---- BORROW ----
            if (f.length < 4) {
                err(n, "missing fields");
                return;
            }
            String memId = f[2];
            String item = f[3];
            String title = "?";
            if (f.length > 4) {
                title = f[4];
            }
            Member m = null;
            for (int i = 0; i < members.size(); i++) {
                if (members.get(i).id.equals(memId)) {
                    m = members.get(i);
                    break;
                }
            }
            if (m == null) {
                err(n, "no such member " + memId);
                return;
            }
            if (!m.isOk()) {
                err(n, "member left " + memId);
                return;
            }
            if (m.suspended) {
                err(n, "member suspended " + memId);
                return;
            }
            if (m.bal > 1000) {
                err(n, "member owes " + memId + " " + MoneyUtil.fmt(m.bal));
                return;
            }
            int max;
            if (m.plan.equals("STUDENT")) {
                max = 3;
            } else if (m.plan.equals("FAMILY")) {
                max = 10;
            } else {
                max = Constants.MAX_LOANS;
            }
            if (m.loanCount >= max) {
                err(n, "limit reached " + memId + " " + max);
                return;
            }
            for (Loan l : loans) {
                if (l.item.equals(item)) {
                    err(n, "item on loan " + item);
                    return;
                }
            }
            int days = 21;
            if (m.plan.equals("STUDENT")) {
                days = 14;
            }
            if (m.plan.equals("SENIOR")) {
                days = 28;
            }
            String due = d.plusDays(days).toString();
            Loan loan = new Loan(item, title, memId, d, due);
            loans.add(loan);
            m.loanCount++;
            System.out.println("OK borrow " + memId + " " + item + " due " + due);
        } else if (cmd.equals("RETURN")) {
            doReturn(f, d, n);
        } else if (cmd.equals("RENEW")) {
            // ---- RENEW ----
            if (f.length < 4) {
                err(n, "missing fields");
                return;
            }
            String custId = f[2];
            String item = f[3];
            Member theMember = findMbr(custId);
            if (theMember != null) {
                Loan found = null;
                for (Loan l : loans) {
                    if (l.item.equals(item)) {
                        found = l;
                    }
                }
                if (found != null) {
                    if (found.memId.equals(custId)) {
                        if (!theMember.suspended) {
                            if (!d.isAfter(found.dueDate())) {
                                int maxRen = Constants.MAX_RENEWALS;
                                if (theMember.plan.equals("FAMILY")) {
                                    maxRen = 3; // families get one extra (board decision 2017)
                                }
                                if (found.renewals < maxRen) {
                                    int days = 21;
                                    if (theMember.plan.equals("STUDENT")) {
                                        days = 14;
                                    } else if (theMember.plan.equals("SENIOR")) {
                                        days = 28;
                                    }
                                    found.due = DateUtil.fmt(d.plusDays(days));
                                    found.renewals = found.renewals + 1;
                                    System.out.println("OK renew " + custId + " " + item + " due " + found.due
                                            + " renewal " + found.renewals);
                                } else {
                                    err(n, "renew limit " + item + " " + maxRen);
                                }
                            } else {
                                err(n, "overdue " + item);
                            }
                        } else {
                            err(n, "member suspended " + custId);
                        }
                    } else {
                        err(n, "wrong member " + item);
                    }
                } else {
                    err(n, "not on loan " + item);
                }
            } else {
                err(n, "no such member " + custId);
            }
        } else if (cmd.equals("PAY")) {
            doPay(f, n);
        } else if (cmd.equals("LEAVE")) {
            if (f.length < 3) {
                err(n, "missing fields");
                return;
            }
            Member m = findMbr(f[2]);
            if (m == null) {
                err(n, "no such member " + f[2]);
                return;
            }
            if (!m.active) {
                err(n, "member left " + f[2]);
                return;
            }
            if (m.loanCount > 0) {
                err(n, "has loans " + f[2] + " " + m.loanCount);
                return;
            }
            m.active = false;
            System.out.println("OK leave " + m.id + " balance " + MoneyUtil.fmt(m.bal));
        } else if (cmd.equals("LOST")) {
            doLost(f, d, n);
        } else if (cmd.equals("UPGRADE")) {
            doUpgrade(f, n);
        } else if (cmd.equals("WAIVE")) {
            if (f.length < 4) {
                err(n, "missing fields");
                return;
            }
            Member m = findMbr(f[2]);
            if (m == null) {
                err(n, "no such member " + f[2]);
                return;
            }
            long c = parseCents(f[3]);
            if (c <= 0) {
                err(n, "bad amount '" + f[3] + "'");
                return;
            }
            if (m.bal <= 0) {
                err(n, "nothing to waive " + m.id);
                return;
            }
            if (c > m.bal) {
                c = m.bal;
            }
            m.bal -= c;
            waived += c;
            System.out.println("OK waive " + m.id + " " + MoneyUtil.fmt(c) + " balance " + MoneyUtil.fmt(m.bal));
        } else if (cmd.equals("STATEMENT")) {
            if (f.length < 3) {
                err(n, "missing fields");
                return;
            }
            printStatement(f[2], n);
        } else if (cmd.equals("BILL")) {
            runBilling(d, n);
        } else if (cmd.equals("REPORT")) {
            if (f.length < 3) {
                err(n, "missing fields");
                return;
            }
            String kind = f[2].toUpperCase();
            if (kind.equals("OVERDUE")) {
                reportOverdue(d);
            } else if (kind.equals("BALANCES")) {
                reportBalances(d);
            } else if (kind.equals("ACTIVITY")) {
                reportActivity(d);
            } else if (kind.equals("PLANS")) {
                reportPlans(d);
            } else {
                err(n, "unknown report '" + f[2] + "'");
                return;
            }
        } else {
            err(n, "unknown command '" + cmd + "'");
            return;
        }

        if (!failed) {
            history.add(raw);
        }
    }

    private void err(int n, String msg) {
        System.out.println("ERR line " + n + ": " + msg);
        errors++;
        failed = true;
    }

    // ---- JOIN -----------------------------------------------------------

    private void doJoin(String[] f, LocalDate d, int n) {
        if (f.length < 5) {
            err(n, "missing fields");
            return;
        }
        String id = f[2];
        String name = f[3];
        String plan = f[4].toUpperCase();
        if (findMbr(id) != null) {
            err(n, "member exists " + id);
            return;
        }
        boolean okPlan = false;
        for (int i = 0; i < Constants.PLANS.length; i++) {
            if (Constants.PLANS[i].equals(plan)) {
                okPlan = true;
            }
        }
        if (!okPlan) {
            err(n, "bad plan '" + f[4] + "'");
            return;
        }
        long fee;
        if (plan.equals("STANDARD")) {
            fee = 499;
        } else if (plan.equals("STUDENT")) {
            fee = 250;
        } else if (plan.equals("SENIOR")) {
            fee = 300;
        } else {
            fee = 999;
        }
        // first month is charged pro rata, rounded to the nearest cent
        int len = d.lengthOfMonth();
        long first = fee * (len - d.getDayOfMonth() + 1) / len;
        Member m = new Member(id, name, plan, d.toString());
        m.bal = m.bal + first;
        totalFees += first;
        members.add(m);
        System.out.println("OK join " + id + " " + name + " " + plan + " first month " + MoneyUtil.fmt(first));
    }

    // ---- RETURN ---------------------------------------------------------

    private void doReturn(String[] f, LocalDate d, int n) {
        if (f.length < 4) {
            err(n, "missing fields");
            return;
        }
        String mbr = f[2];
        String item = f[3];
        Member m = findMbr(mbr);
        if (m == null) {
            err(n, "no such member " + mbr);
            return;
        }
        Loan loan = null;
        int idx = -1;
        for (int i = 0; i < loans.size(); i++) {
            if (loans.get(i).item.equals(item)) {
                loan = loans.get(i);
                idx = i;
            }
        }
        if (loan == null) {
            err(n, "not on loan " + item);
            return;
        }
        if (!loan.memId.equals(mbr)) {
            err(n, "wrong member " + item);
            return;
        }
        // grace period: items returned on the due date are not charged
        long late = DateUtil.daysBetween(loan.dueDate(), d) + 1;
        if (late > 0) {
            long rate = 25;
            if (m.plan.equals("STUDENT") || m.plan.equals("SENIOR")) {
                rate = 10;
            }
            long fine = late * rate;
            if (fine > 500) {
                fine = 500;
            }
            m.bal += fine;
            totalFines += fine;
            System.out.println("OK return " + mbr + " " + item + " late " + late + " fine " + MoneyUtil.fmt(fine)
                    + " balance " + MoneyUtil.fmt(m.bal));
        } else {
            System.out.println("OK return " + mbr + " " + item + " on time");
        }
        loans.remove(idx);
        m.loanCount--;
        // new EmailNotifier().notifyOverdue(members, loans);
    }

    // ---- LOST -----------------------------------------------------------

    /**
     * Member reports an item lost. Charges the replacement cost plus the fine so far.
     */
    private void doLost(String[] f, LocalDate d, int n) {
        if (f.length < 4) {
            err(n, "missing fields");
            return;
        }
        String mbr = f[2];
        String item = f[3];
        Member m = findMbr(mbr);
        if (m == null) {
            err(n, "no such member " + mbr);
            return;
        }
        Loan loan = null;
        int idx = -1;
        for (int i = 0; i < loans.size(); i++) {
            if (loans.get(i).item.equals(item)) {
                loan = loans.get(i);
                idx = i;
            }
        }
        if (loan == null) {
            err(n, "not on loan " + item);
            return;
        }
        if (!loan.memId.equals(mbr)) {
            err(n, "wrong member " + item);
            return;
        }
        long fine = 0;
        // grace period: items returned on the due date are not charged
        long late = DateUtil.daysBetween(loan.dueDate(), d) + 1;
        if (late > 0) {
            long rate = 25;
            if (m.plan.equals("STUDENT") || m.plan.equals("SENIOR")) {
                rate = 10;
            }
            fine = late * rate;
            if (fine > 500) {
                fine = 500;
            }
        }
        long charge = 2000; // replacement cost, flat
        m.bal += charge + fine;
        totalFines += fine;
        totalLost += charge;
        loans.remove(idx);
        m.loanCount--;
        System.out.println("OK lost " + mbr + " " + item + " charge " + MoneyUtil.fmt(charge) + " fine "
                + MoneyUtil.fmt(fine) + " balance " + MoneyUtil.fmt(m.bal));
    }

    // ---- UPGRADE (also used for downgrades) -------------------------------

    private void doUpgrade(String[] f, int n) {
        if (f.length < 4) {
            err(n, "missing fields");
            return;
        }
        Member m = findMbr(f[2]);
        if (m == null) {
            err(n, "no such member " + f[2]);
            return;
        }
        if (m.active == false) {
            err(n, "member left " + f[2]);
            return;
        }
        String np = f[3].toUpperCase();
        if (!np.equals("STANDARD") && !np.equals("STUDENT") && !np.equals("SENIOR") && !np.equals("FAMILY")) {
            err(n, "bad plan '" + f[3] + "'");
            return;
        }
        if (np.equals(m.plan)) {
            err(n, "same plan " + m.id);
            return;
        }
        int newMax = 5;
        if (np.equals("STUDENT")) newMax = 3;
        if (np.equals("FAMILY")) newMax = 10;
        if (m.loanCount > newMax) {
            err(n, "too many loans " + m.id + " " + m.loanCount);
            return;
        }
        String old = m.plan;
        m.plan = np;
        System.out.println("OK upgrade " + m.id + " " + old + " -> " + np);
    }

    // ---- STATEMENT --------------------------------------------------------

    private void printStatement(String id, int n) {
        Member m = findMbr(id);
        if (m == null) {
            err(n, "no such member " + id);
            return;
        }
        System.out.println("STATEMENT " + m.id + " " + m.name);
        System.out.println("  plan " + m.plan + " since " + m.joined);
        java.util.TreeMap<String, Loan> sorted = new java.util.TreeMap<String, Loan>();
        for (Loan l : loans) {
            if (l.memId.equals(m.id)) {
                sorted.put(l.due + l.item, l);
            }
        }
        for (Loan l : sorted.values()) {
            System.out.println("  " + l.item + " " + l.title + " due " + l.due + " renewals " + l.renewals);
        }
        String status = "active";
        if (!m.active) {
            status = "left";
        } else if (m.suspended) {
            status = "suspended";
        }
        System.out.println("  balance " + MoneyUtil.fmt(m.bal) + " status " + status);
    }

    /** Parses "12.5" or "12.50" into cents. Returns -1 if not a valid amount. */
    static long parseCents(String s) {
        if (!s.matches("\\d+(\\.\\d{1,2})?")) {
            return -1;
        }
        int dot = s.indexOf('.');
        if (dot < 0) {
            return Long.parseLong(s) * 100;
        }
        String frac = s.substring(dot + 1);
        if (frac.length() == 1) {
            frac = frac + "0";
        }
        return Long.parseLong(s.substring(0, dot)) * 100 + Long.parseLong(frac);
    }

    // ---- PAY ------------------------------------------------------------

    private void doPay(String[] f, int n) {
        if (f.length < 4) {
            err(n, "missing fields");
            return;
        }
        Member m = findMbr(f[2]);
        if (m == null) {
            err(n, "no such member " + f[2]);
            return;
        }
        String amt = f[3];
        if (!amt.matches("\\d+(\\.\\d{1,2})?")) {
            err(n, "bad amount '" + amt + "'");
            return;
        }
        long cents = (long) (Double.parseDouble(amt) * 100);
        if (cents == 0) {
            err(n, "bad amount '" + amt + "'");
            return;
        }
        m.bal = m.bal - cents;
        totalPayments = totalPayments + cents;
        String extra = "";
        if (m.suspended && m.bal <= 0) {
            m.suspended = false;
            extra = " reinstated";
        }
        System.out.println("OK pay " + m.id + " " + MoneyUtil.fmt(cents) + " balance " + MoneyUtil.fmt(m.bal) + extra);
    }

    // ---- BILL -----------------------------------------------------------

    /**
     * Monthly billing run. Charges every member the monthly fee.
     */
    private void runBilling(LocalDate d, int n) {
        String month = DateUtil.month(d);
        if (billedMonths.contains(month)) {
            err(n, "already billed " + month);
            return;
        }
        billedMonths.add(month);
        int count = 0;
        long total = 0;
        for (int i = 0; i < members.size(); i++) {
            Member m = members.get(i);
            if (m.active) {
                if (!m.joined.substring(0, 7).equals(month)) {
                    long fee = 0;
                    switch (m.plan) {
                        case "STANDARD":
                            fee = 499;
                            break;
                        case "STUDENT":
                            fee = 250;
                            break;
                        case "SENIOR":
                            fee = 300;
                            break;
                        case "FAMILY":
                            fee = 999;
                            break;
                    }
                    m.bal += fee;
                    total += fee;
                    count++;
                    System.out.println("BILL " + m.id + " " + MoneyUtil.fmt(fee) + " balance " + MoneyUtil.fmt(m.bal));
                    if (m.bal > Constants.SUSPEND_LIMIT && !m.suspended) {
                        m.suspended = true;
                        System.out.println("SUSPEND " + m.id + " owes " + MoneyUtil.fmt(m.bal));
                    }
                }
            }
        }
        totalFees += total;
        System.out.println("BILL " + month + " members " + count + " total " + MoneyUtil.fmt(total));
    }

    // ---- reports --------------------------------------------------------

    private void reportOverdue(LocalDate asOf) {
        System.out.println("REPORT OVERDUE " + asOf);
        List<Object[]> rows = new ArrayList<Object[]>();
        for (Loan l : loans) {
            long late = DateUtil.daysBetween(l.dueDate(), asOf);
            if (late > 0) {
                rows.add(new Object[] {l, Long.valueOf(late)});
            }
        }
        Collections.sort(rows, new Comparator<Object[]>() {
            public int compare(Object[] a, Object[] b) {
                return ((Long) b[1]).compareTo((Long) a[1]);
            }
        });
        if (rows.size() == 0) {
            System.out.println("  (none)");
        }
        for (Object[] row : rows) {
            Loan l = (Loan) row[0];
            long late = (Long) row[1];
            Member m = findMbr(l.memId);
            long rate = 25;
            if (m.plan.equals("STUDENT") || m.plan.equals("SENIOR")) {
                rate = 10;
            }
            long fine = Math.min(late * rate, 500);
            System.out.println("  " + l.memId + " " + l.item + " " + l.title + " due " + l.due + " late " + late
                    + " fine " + MoneyUtil.fmt(fine));
        }
        System.out.println("  overdue " + rows.size());
    }

    private void reportBalances(LocalDate asOf) {
        System.out.println("REPORT BALANCES " + asOf);
        Member[] arr = new Member[members.size()];
        int k = 0;
        for (Member m : members) {
            if (m.bal != 0) {
                arr[k++] = m;
            }
        }
        // sort: biggest debt first, then by id
        for (int i = 0; i < k; i++) {
            for (int j = 0; j < k - 1 - i; j++) {
                Member a = arr[j];
                Member b = arr[j + 1];
                if (a.bal < b.bal || (a.bal == b.bal && a.id.compareTo(b.id) > 0)) {
                    arr[j] = b;
                    arr[j + 1] = a;
                }
            }
        }
        long owed = 0;
        long credit = 0;
        if (k == 0) {
            System.out.println("  (none)");
        }
        for (int i = 0; i < k; i++) {
            Member m = arr[i];
            if (m.bal > 0) {
                System.out.println("  " + m.id + " " + m.name + " owes " + MoneyUtil.fmt(m.bal));
                owed += m.bal;
            } else {
                System.out.println("  " + m.id + " " + m.name + " in credit " + MoneyUtil.fmt(-m.bal));
                credit += -m.bal;
            }
        }
        System.out.println("  owed " + MoneyUtil.fmt(owed) + " credit " + MoneyUtil.fmt(credit));
    }

    /**
     * Activity per member, from the history of processed lines.
     */
    private void reportActivity(LocalDate asOf) {
        System.out.println("REPORT ACTIVITY " + asOf);
        for (Member m : members) {
            int borrows = 0;
            int returns = 0;
            int renewals = 0;
            for (String h : history) {
                String[] p = CsvUtil.split(h);
                if (p.length > 2 && p[2].equals(m.id)) {
                    if (p[1].equals("BORROW")) {
                        borrows++;
                    } else if (p[1].equals("RETURN")) {
                        returns++;
                    } else if (p[1].equals("RENEW")) {
                        renewals++;
                    }
                }
            }
            System.out.println("  " + m.id + " borrows " + borrows + " returns " + returns + " renewals " + renewals);
        }
        System.out.println("  members " + members.size());
    }

    private void reportPlans(LocalDate asOf) {
        System.out.println("REPORT PLANS " + asOf);
        for (String p : Constants.PLANS) {
            int c = 0;
            for (Member m : members) {
                if (m.active && m.plan.equals(p)) {
                    c++;
                }
            }
            long fee = p.equals("STANDARD") ? 499 : p.equals("STUDENT") ? 250 : p.equals("SENIOR") ? 300 : 999;
            System.out.println("  " + p + " " + c + " members " + MoneyUtil.fmt(c * fee) + "/month");
        }
    }

    // ---- summary --------------------------------------------------------

    private void printSummary() {
        System.out.println("== SUMMARY ==");
        System.out.println("lines " + lineCount + ", events " + history.size() + ", errors " + errors);
        int act = 0;
        int left = 0;
        int susp = 0;
        long owed = 0;
        long credit = 0;
        for (Member m : members) {
            if (m.active) {
                act++;
                if (m.suspended) {
                    susp++;
                }
            } else {
                left++;
            }
            if (m.bal > 0) {
                owed += m.bal;
            } else {
                credit -= m.bal;
            }
        }
        System.out.println("members " + act + " active, " + left + " left, " + susp + " suspended");
        int overdue = 0;
        LocalDate now = LocalDate.now();
        for (Loan l : loans) {
            if (now.isAfter(l.dueDate())) {
                overdue++;
            }
        }
        System.out.println("loans open " + loans.size() + ", overdue " + overdue);
        System.out.println("fines " + MoneyUtil.fmt(totalFines) + ", payments " + MoneyUtil.fmt(totalPayments)
                + ", fees " + MoneyUtil.fmt(totalFees) + ", lost " + MoneyUtil.fmt(totalLost) + ", waived "
                + MoneyUtil.fmt(waived));
        System.out.println("balance owed " + MoneyUtil.fmt(owed) + ", credit " + MoneyUtil.fmt(credit));
    }

    // ---- helpers --------------------------------------------------------

    public static Member findMbr(String id) {
        for (Member m : members) {
            if (m.id.equals(id)) {
                return m;
            }
        }
        return null;
    }

    // same as findMbr but throws. Use this one in new code.
    public Member getMemberById(String id) {
        Member m = findMbr(id);
        if (m == null) {
            throw new RuntimeException("no member " + id);
        }
        return m;
    }

    /**
     * Auto-renews every loan that is due tomorrow. Called by the nightly job.
     */
    public void processAutoRenewals(LocalDate d) {
        for (Loan l : loans) {
            if (l.dueDate().equals(d.plusDays(1)) && l.renewals < 2) {
                l.due = DateUtil.addDays(l.due, 21);
                l.renewals++;
                System.out.println("AUTO renew " + l.memId + " " + l.item + " due " + l.due);
            }
        }
        notifier.notifyOverdue(members, loans);
    }

    // used by the old Swing screen
    public static String describe(Member m) {
        Date d = new Date();
        return m.toString() + " as of " + DateUtil.SDF.format(d) + " owes " + MoneyUtil.fmt(m.bal);
    }
}
