public class Backoff {
    public static void main(String[] args) {
        StringBuilder out = new StringBuilder();
        for (int attempt = 1; attempt <= 4; attempt++) {
            long wait = Math.min(250L << attempt, 1500);   // exponential, with a cap
            out.append(wait).append(' ');
        }
        System.out.println(out.toString().trim());
    }
}
