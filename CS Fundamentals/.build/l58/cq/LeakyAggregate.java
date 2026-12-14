import java.util.ArrayList;
import java.util.List;

public class LeakyAggregate {
    static final class Borrower {
        private final List<String> loans = new ArrayList<>();

        List<String> getLoans() { return loans; }

        boolean lend(String copy) {
            if (loans.size() >= 3) return false;
            return loans.add(copy);
        }
    }

    public static void main(String[] args) {
        Borrower b = new Borrower();
        for (String c : List.of("C-1", "C-2", "C-3", "C-4")) b.lend(c);
        b.getLoans().add("C-5");
        System.out.println(b.getLoans().size() + " " + b.lend("C-6"));
    }
}
