import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SpamData {
    // ---- The data: 500 generated messages, about 20% spam (copy this part as given) ----
    static final List<String> SPAM = List.of("free", "win", "prize", "cash", "click", "offer", "urgent", "winner", "claim", "credit");
    static final List<String> HAM = List.of("meeting", "lunch", "tomorrow", "thanks", "report", "call", "home", "later", "project", "dinner");
    static final List<String> COMMON = List.of("you", "the", "now", "today", "please", "your", "a", "to", "for", "is");

    record Message(String text, boolean spam) {}

    static List<Message> generate(int count, long seed) {
        Random rnd = new Random(seed);
        List<Message> out = new ArrayList<>();
        for (int m = 0; m < count; m++) {
            boolean spam = rnd.nextDouble() < 0.2;
            int length = 5 + rnd.nextInt(5);
            List<String> words = new ArrayList<>();
            for (int k = 0; k < length; k++) {
                double r = rnd.nextDouble();
                List<String> pool = spam
                    ? (r < 0.45 ? SPAM : r < 0.60 ? HAM : COMMON)
                    : (r < 0.08 ? SPAM : r < 0.58 ? HAM : COMMON);
                words.add(pool.get(rnd.nextInt(pool.size())));
            }
            out.add(new Message(String.join(" ", words), spam));
        }
        return out;
    }
    // ---- end of the given part ----

    public static void main(String[] args) {
        List<Message> data = generate(500, 2026);
        for (Message m : data.subList(0, 5)) System.out.println((m.spam() ? "SPAM  " : "ham   ") + m.text());
        System.out.println(data.stream().filter(Message::spam).count() + " of " + data.size() + " are spam");
    }
}
