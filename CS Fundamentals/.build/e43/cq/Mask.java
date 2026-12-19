import java.util.Locale;

public class Mask {
    public static void main(String[] args) {
        double[] scores = {0.0, 0.0, 0.0};      // token 1's scores against tokens 0, 1, 2
        int t = 1;
        double[] w = new double[3];
        double sum = 0;
        for (int s = 0; s < 3; s++) {
            double score = s > t ? Double.NEGATIVE_INFINITY : scores[s];
            w[s] = Math.exp(score);
            sum += w[s];
        }
        System.out.println(String.format(Locale.ROOT, "%.2f %.2f %.2f", w[0] / sum, w[1] / sum, w[2] / sum));
    }
}
