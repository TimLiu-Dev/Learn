// Multi-pattern Rabin–Karp: which 30-char stretches of an essay appear anywhere in a book?
// Hash every window of the book once into a map, then roll one window over the essay.
import java.nio.file.*;
import java.util.*;

public class Plagiarism {
    static final long P = 1_000_000_007L;                // a prime modulus; products of two values < P fit in a long
    static final int L = 30;                             // window length, in characters

    // Lowercase, and turn every run of non-letters into one space, so "can’t" and "can't" agree.
    static String normalise(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", " ").strip(); }

    static final class Roller {
        final long base;
        long high = 1;                                   // base^(L-1) mod P: the weight of the leaving char
        Roller(long base) { this.base = base; for (int i = 0; i < L - 1; i++) high = high * base % P; }
        long first(String s, int from) {
            long h = 0;
            for (int i = from; i < from + L; i++) h = (h * base + s.charAt(i)) % P;
            return h;
        }
        long roll(long h, char out, char in) {
            long x = (h - out * high % P + P) % P;       // + P keeps it non-negative (L48: floorMod)
            return (x * base + in) % P;
        }
    }

    public static void main(String[] args) throws Exception {
        String raw = Files.readString(Path.of("data/alice.txt"));
        int a = raw.indexOf("*** START OF"), b = raw.indexOf("*** END OF");
        String book = normalise(raw.substring(a + "*** START OF".length(), b));
        String essay = normalise("""
            My essay on Wonderland. The heroine is bored at the start: Alice was beginning to get very
            tired of sitting by her sister on the bank, and nothing happens. Later the cat explains the
            rules of the place. "Oh you can't help that," said the Cat, "we're all mad here". I think the
            book is really about growing up, and about how rules stop making sense.""");

        Roller r = new Roller(new Random(2026).nextLong(256, P));   // a random base: no planned collisions
        Map<Long, List<Integer>> index = new HashMap<>();   // window hash -> where it starts in the book
        long h = r.first(book, 0);
        for (int i = 0; i <= book.length() - L; i++) {
            if (i > 0) h = r.roll(h, book.charAt(i - 1), book.charAt(i + L - 1));
            index.computeIfAbsent(h, k -> new ArrayList<>()).add(i);
        }
        Set<String> texts = new HashSet<>();
        for (int i = 0; i <= book.length() - L; i++) texts.add(book.substring(i, i + L));
        System.out.println("book: " + book.length() + " chars, " + (book.length() - L + 1) + " windows, "
                + texts.size() + " distinct texts, " + index.size() + " distinct hashes");

        boolean[] copied = new boolean[essay.length()];
        int windows = 0, hits = 0, falseHits = 0;
        h = r.first(essay, 0);
        for (int i = 0; i <= essay.length() - L; i++) {
            if (i > 0) h = r.roll(h, essay.charAt(i - 1), essay.charAt(i + L - 1));
            windows++;
            List<Integer> starts = index.get(h);
            if (starts == null) continue;
            final int at = i;
            if (starts.stream().anyMatch(s -> book.regionMatches(s, essay, at, L))) {
                hits++;
                Arrays.fill(copied, i, i + L, true);
            } else falseHits++;                          // same hash, different text: verification saved us
        }
        System.out.println("essay: " + essay.length() + " chars, " + windows + " windows, " + hits + " copied, "
                + falseHits + " false hash hits");
        int count = 0;
        for (boolean c : copied) if (c) count++;
        System.out.printf("copied: %.0f%% of the essay's characters%n", 100.0 * count / essay.length());
        for (int i = 0; i < essay.length(); ) {          // print each copied stretch
            if (!copied[i]) { i++; continue; }
            int j = i;
            while (j < essay.length() && copied[j]) j++;
            System.out.println("  [" + i + ", " + j + ") \"" + essay.substring(i, j) + "\"");
            i = j;
        }
    }
}
