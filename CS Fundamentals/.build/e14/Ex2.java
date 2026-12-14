import java.util.List;

// Retries inside a deadline, in virtual time. Each attempt takes 50 ms.
// Only UNAVAILABLE is retried; the backoff doubles from 100 ms; no attempt starts if the deadline would pass first.
public class Ex2 {
    static void run(String label, List<String> replies, int deadline) {
        System.out.println(label + " (deadline " + deadline + " ms):");
        int now = 0, backoff = 100;
        for (int attempt = 0; ; attempt++) {
            String status = replies.get(Math.min(attempt, replies.size() - 1));
            now += 50;
            System.out.printf("  attempt %d ends at %3d ms: %s%n", attempt + 1, now, status);
            if (!status.equals("UNAVAILABLE")) { System.out.println("  -> " + status); return; }
            if (now + backoff + 50 > deadline) {
                System.out.printf("  -> UNAVAILABLE: no time for another attempt (next would end at %d ms)%n", now + backoff + 50);
                return;
            }
            now += backoff;
            backoff *= 2;
        }
    }

    public static void main(String[] args) {
        List<String> flaky = List.of("UNAVAILABLE", "UNAVAILABLE", "OK");
        run("flaky server", flaky, 1000);
        run("flaky server", flaky, 300);
        run("missing book", List.of("NOT_FOUND"), 1000);
    }
}
