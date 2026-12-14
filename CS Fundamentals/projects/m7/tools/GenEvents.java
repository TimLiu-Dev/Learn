import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Seeded generator of LIBSYS event files (Mini project M7).
 *
 *   java tools/GenEvents.java <seed> [members] [events] > events.csv
 *
 * The first line is "# --today YYYY-MM-DD": pass that date to the batch with --today.
 * Same seed, same arguments: byte-identical file, on any machine (java.util.Random is
 * specified exactly). The checker embeds this same Gen class, so seed N here is fuzz
 * input N there (with members and events picked from the seed, see Gen.fuzz).
 * Most lines are valid; a few percent are deliberately bad (unknown member, bad date,
 * bad amount, lower-case commands, stray spaces) because the legacy's handling of bad
 * input is behaviour too.
 */
public class GenEvents {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("usage: java tools/GenEvents.java <seed> [members] [events]");
            System.exit(2);
        }
        long seed = Long.parseLong(args[0]);
        String text = args.length >= 3
                ? Gen.generate(seed, Integer.parseInt(args[1]), Integer.parseInt(args[2]))
                : Gen.fuzz(seed);
        System.out.print(text);
    }

    // ---- BEGIN Gen (copied verbatim into check/Check.java) ----
    static final class Gen {
        static final String[] FIRST = {"Ada", "Bob", "Chen", "Dita", "Emeka", "Fatima", "Goran", "Hana", "Ivan",
            "Jo", "Kofi", "Lena", "Mateo", "Nia", "Omar", "Priya", "Quinn", "Rosa", "Sven", "Tomasz", "Uma",
            "Vera", "Wei", "Yusuf", "Zara"};
        static final String[] LAST = {"Lovelace", "Stone", "Okafor", "Novak", "Haddad", "Silva", "Kim", "Brown",
            "Garcia", "Ivanova", "Mensah", "Rossi", "Tanaka", "Walsh", "Young"};
        static final String[] TITLES = {"Dune", "Emma", "Middlemarch", "Beloved", "Ulysses", "Kindred",
            "The Hobbit", "Persuasion", "Solaris", "Frankenstein", "Dracula", "Hamlet", "Moby-Dick",
            "War, and Peace", "Pride and Prejudice", "Things Fall Apart", "Clean Code", "Refactoring",
            "Working Effectively, with Legacy Code", "Hyperion", "Neuromancer", "Rebecca", "Jane Eyre"};
        static final String[] PLANS = {"STANDARD", "STANDARD", "STANDARD", "STUDENT", "STUDENT", "SENIOR",
            "FAMILY"};

        /** Fuzz input N: size picked from the seed. */
        static String fuzz(long seed) {
            Random r = new Random(seed * 7919L + 17);
            return generate(seed, 6 + r.nextInt(30), 80 + r.nextInt(320));
        }

        static final class L {
            String item;
            String member;
            LocalDate due;
            L(String item, String member, LocalDate due) {
                this.item = item;
                this.member = member;
                this.due = due;
            }
        }

        static String generate(long seed, int targetMembers, int events) {
            Random r = new Random(seed);
            LocalDate start = LocalDate.of(2024, 1, 1).plusDays(r.nextInt(400));
            // the span grows with the number of events, so bills and suspensions happen
            int span = Math.max(40, Math.min(400, events / 2 + r.nextInt(120)));

            List<String> ids = new ArrayList<>();
            List<String> plans = new ArrayList<>();
            List<L> open = new ArrayList<>();
            int nextItem = 1;
            StringBuilder sb = new StringBuilder();

            LocalDate d = start;
            LocalDate lastBillCheck = start;
            int written = 0;
            while (written < events) {
                // advance the clock now and then; the last stretch is at most `span` days long
                double step = (double) span / Math.max(1, events);
                if (r.nextDouble() < step) {
                    d = d.plusDays(1 + (step > 1 ? r.nextInt((int) Math.ceil(step)) : 0));
                }
                // month-end billing when we cross into a new month
                if (d.getMonthValue() != lastBillCheck.getMonthValue() || d.getYear() != lastBillCheck.getYear()) {
                    LocalDate monthEnd = lastBillCheck.withDayOfMonth(lastBillCheck.lengthOfMonth());
                    if (r.nextInt(10) < 9) {
                        sb.append(monthEnd).append(",BILL\n");
                        written++;
                        if (r.nextInt(15) == 0) {
                            sb.append(monthEnd).append(",BILL\n"); // already billed
                            written++;
                        }
                    }
                    lastBillCheck = d;
                }
                String line;
                int k = r.nextInt(1000);
                boolean needMembers = ids.size() < Math.min(targetMembers, 3 + written / 4);
                if (ids.isEmpty() || (needMembers && k < 300) || (ids.size() < targetMembers && k < 40)) {
                    String id;
                    String plan = PLANS[r.nextInt(PLANS.length)];
                    if (r.nextInt(40) == 0 && !ids.isEmpty()) {
                        id = ids.get(r.nextInt(ids.size())); // duplicate join
                    } else {
                        id = String.format(Locale.ROOT, "M%04d", ids.size() + 1);
                        ids.add(id);
                        plans.add(plan);
                    }
                    if (r.nextInt(5) == 0) plan = plan.toLowerCase(Locale.ROOT);
                    if (r.nextInt(60) == 0) plan = "GOLD";
                    line = d + ",JOIN," + id + "," + name(r) + "," + plan;
                } else if (k < 330) {
                    // return something due exactly today, or one day ago: the boundary cases
                    L hit = null;
                    for (L l : open) {
                        if (l.due.equals(d) || l.due.plusDays(1).equals(d)) {
                            hit = l;
                            break;
                        }
                    }
                    if (hit == null) {
                        continue;
                    }
                    open.remove(hit);
                    line = d + ",RETURN," + hit.member + "," + hit.item;
                } else if (k < 560) {
                    String m = ids.get(r.nextInt(ids.size()));
                    String item;
                    if (r.nextInt(25) == 0 && !open.isEmpty()) {
                        item = open.get(r.nextInt(open.size())).item; // already on loan
                    } else {
                        item = String.format(Locale.ROOT, "B%05d", nextItem++);
                    }
                    String title = TITLES[r.nextInt(TITLES.length)];
                    if (title.contains(",")) title = "\"" + title + "\"";
                    line = d + "," + cmd(r, "BORROW") + "," + m + "," + item + (r.nextInt(30) == 0 ? "" : "," + title);
                    String p = plans.get(ids.indexOf(m));
                    int days = p.equals("STUDENT") ? 14 : p.equals("SENIOR") ? 28 : 21;
                    open.add(new L(item, m, d.plusDays(days)));
                } else if (k < 720) {
                    if (open.isEmpty()) continue;
                    L l = open.get(r.nextInt(Math.min(open.size(), 1 + open.size() / 2)));
                    String who = r.nextInt(30) == 0 ? ids.get(r.nextInt(ids.size())) : l.member;
                    open.remove(l);
                    line = d + "," + cmd(r, "RETURN") + "," + who + "," + l.item;
                } else if (k < 790) {
                    if (open.isEmpty()) continue;
                    L l = open.get(r.nextInt(open.size()));
                    line = d + "," + cmd(r, "RENEW") + "," + l.member + "," + l.item;
                    String p = plans.get(ids.indexOf(l.member));
                    int days = p.equals("STUDENT") ? 14 : p.equals("SENIOR") ? 28 : 21;
                    if (!d.isAfter(l.due)) l.due = d.plusDays(days);
                } else if (k < 890) {
                    String m = ids.get(r.nextInt(ids.size()));
                    line = d + "," + cmd(r, "PAY") + "," + m + "," + amount(r);
                } else if (k < 900) {
                    if (open.isEmpty()) continue;
                    L l = open.remove(r.nextInt(open.size()));
                    line = d + ",LOST," + l.member + "," + l.item;
                } else if (k < 915) {
                    line = d + ",WAIVE," + ids.get(r.nextInt(ids.size())) + "," + amount(r);
                } else if (k < 930) {
                    int i = r.nextInt(ids.size());
                    String np = PLANS[r.nextInt(PLANS.length)];
                    plans.set(i, np);
                    line = d + ",UPGRADE," + ids.get(i) + "," + (r.nextInt(4) == 0 ? np.toLowerCase(Locale.ROOT) : np);
                } else if (k < 940) {
                    line = d + ",LEAVE," + ids.get(r.nextInt(ids.size()));
                } else if (k < 950) {
                    line = d + ",STATEMENT," + ids.get(r.nextInt(ids.size()));
                } else if (k < 975) {
                    String[] kinds = {"OVERDUE", "OVERDUE", "BALANCES", "ACTIVITY", "PLANS", "overdue"};
                    line = d + ",REPORT," + kinds[r.nextInt(kinds.length)];
                } else {
                    line = noise(r, d, ids);
                }
                sb.append(line).append('\n');
                written++;
                if (r.nextInt(50) == 0) {
                    sb.append(r.nextBoolean() ? "\n" : "# note from the night shift\n");
                }
            }
            LocalDate today = d.plusDays(r.nextInt(20));
            StringBuilder out = new StringBuilder();
            out.append("# --today ").append(today).append('\n');
            out.append("# generated by GenEvents seed ").append(seed).append('\n');
            for (String line : sb.toString().split("\n", -1)) {
                if (line.startsWith("\u0000FUTURE")) {
                    int comma = line.indexOf(',');
                    line = today.plusDays(Integer.parseInt(line.substring(7, comma))) + line.substring(comma);
                }
                out.append(line).append('\n');
            }
            out.setLength(out.length() - 1); // split kept the final empty string
            return out.toString();
        }

        static String cmd(Random r, String c) {
            int k = r.nextInt(40);
            if (k == 0) return c.toLowerCase(Locale.ROOT);
            if (k == 1) return " " + c;
            return c;
        }

        static String name(Random r) {
            String f = FIRST[r.nextInt(FIRST.length)];
            String l = LAST[r.nextInt(LAST.length)];
            int k = r.nextInt(12);
            if (k == 0) return "\"" + l + ", " + f + "\"";
            if (k == 1) return "\"" + f + " \"\"" + f.charAt(0) + "\"\" " + l + "\"";
            return f + " " + l;
        }

        static String amount(Random r) {
            int k = r.nextInt(10);
            int cents = 1 + r.nextInt(4000);
            if (k == 0) return Integer.toString(cents / 100 + 1);
            if (k == 1) return (cents / 100) + "." + (cents % 10);
            if (k == 2) {
                String[] tricky = {"4.35", "0.29", "1.15", "2.30", "9.95", "0.57", "16.10", "8.20", "0.07"};
                return tricky[r.nextInt(tricky.length)];
            }
            if (k == 3 && r.nextInt(4) == 0) {
                String[] bad = {"-5.00", "abc", "1.234", "0", "0.00", "$3", "1,50"};
                return bad[r.nextInt(bad.length)];
            }
            return (cents / 100) + "." + String.format(Locale.ROOT, "%02d", cents % 100);
        }

        static String noise(Random r, LocalDate d, List<String> ids) {
            switch (r.nextInt(8)) {
                case 0: return d.toString().replace('-', '/') + ",BORROW,M0001,B99999,Emma";
                case 1: return d + ",RESERVE," + ids.get(0) + ",B00001";
                case 2: return d + ",BORROW," + ids.get(0);
                case 3: return "\u0000FUTURE" + (1 + r.nextInt(30)) + ",PAY," + ids.get(0) + ",1.00";
                case 4: return d + ",RETURN,M9999,B00001";
                case 5: return d + ",REPORT,FINES";
                case 6: return "2024-02-30,JOIN,M9998,Nobody,STANDARD";
                default: return d.toString();
            }
        }
    }
    // ---- END Gen ----
}
