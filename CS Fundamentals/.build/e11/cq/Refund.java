import java.util.HashSet;
import java.util.Set;

public class Refund {
    static final Set<String> cancelled = new HashSet<>();
    static double refunded = 0;

    static void cancel(String orderId) {
        if (cancelled.add(orderId)) refunded += 30.0;      // add is false if it was already there
    }

    public static void main(String[] args) {
        cancel("42");
        cancel("42");                                       // the model asked twice (or a retry replayed it)
        cancel("7");
        System.out.println(refunded + " " + cancelled.size());
    }
}
