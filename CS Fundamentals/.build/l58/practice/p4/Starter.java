import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class Practice {
    sealed interface LoanEvent permits Lent, Returned, Withdrawn { String copy(); }
    record Lent(String copy, String member) implements LoanEvent {}
    record Returned(String copy, long feeCents) implements LoanEvent {}
    record Withdrawn(String copy) implements LoanEvent {}

    static Map<String, String> whoHas(List<LoanEvent> events) {
        throw new UnsupportedOperationException("TODO: replay the events in order: copy -> member, for copies out right now");
    }

    static Map<String, Long> feesByMember(List<LoanEvent> events) {
        throw new UnsupportedOperationException("TODO: charge each Returned fee to whoever had that copy");
    }

    // CHECKS
    static final List<LoanEvent> LOG = List.of(
            new Lent("C-1", "ada"),
            new Lent("C-2", "alan"),
            new Returned("C-1", 75),
            new Lent("C-1", "alan"),
            new Withdrawn("C-3"),
            new Returned("C-1", 25),
            new Lent("C-3", "ada"));

    public static void main(String[] args) {
        check("nothing happened, nothing is out", "{} {}", () -> new TreeMap<>(whoHas(List.of())) + " " + new TreeMap<>(feesByMember(List.of())));
        check("the whole log gives today's loans", "{C-2=alan, C-3=ada}", () -> new TreeMap<>(whoHas(LOG)).toString());
        check("replaying a prefix gives the past", "{C-1=alan, C-2=alan} {C-1=ada, C-2=alan}",
                () -> new TreeMap<>(whoHas(LOG.subList(0, 4))) + " " + new TreeMap<>(whoHas(LOG.subList(0, 2))));
        check("each fee goes to whoever had the copy then", "{ada=75, alan=25}", () -> new TreeMap<>(feesByMember(LOG)).toString());
        check("a withdrawn copy is no longer out", "{}", () -> whoHas(List.of(new Lent("C-9", "ada"), new Withdrawn("C-9"))).toString());
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
