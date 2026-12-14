import java.util.*;

public class Backoff {
    public static void main(String[] args) {
        List<Integer> delays = new ArrayList<>();
        for (int failures = 1; failures <= 5; failures++)
            delays.add(Math.min(500 << (failures - 1), 4000));
        System.out.println(delays);
    }
}
