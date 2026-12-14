import java.util.Locale;

public class Recall {
    public static void main(String[] args) {
        int hits = 2, k = 3;                             // 2 of the true top 3 were found
        System.out.println(String.format(Locale.ROOT, "%.3f %.3f", (double) (hits / k), (double) hits / k));
    }
}
