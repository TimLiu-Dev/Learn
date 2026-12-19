public class Steps {
    public static void main(String[] args) {
        double x = 1.0;                                   // start on the wrong side of √2
        int steps = 0;
        while (Math.abs(x * x - 2) > 1e-12) {
            x = x - (x * x - 2) / (2 * x);                // one Newton step
            steps++;
        }
        System.out.println(steps);
    }
}
