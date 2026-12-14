import java.util.Locale;

public class Attention {
    static void show(String name, double[][] m) {
        System.out.println(name);
        for (double[] row : m) {
            StringBuilder sb = new StringBuilder(" ");
            for (int j = 0; j < row.length; j++) sb.append(j == 0 ? " " : "  ").append(String.format(Locale.ROOT, "%6.3f", row[j]));
            System.out.println(sb);
        }
    }

    static double[][] matmul(double[][] a, double[][] b) {
        double[][] c = new double[a.length][b[0].length];
        for (int i = 0; i < a.length; i++)
            for (int j = 0; j < b[0].length; j++)
                for (int k = 0; k < b.length; k++) c[i][j] += a[i][k] * b[k][j];
        return c;
    }

    public static void main(String[] args) {
        // Three tokens ("the", "cat", "sat"), each already an embedding of 3 numbers.
        double[][] x = {{1, 0, 1}, {0, 2, 0}, {1, 1, 1}};
        // Projection matrices a real model would learn (made up here), d_k = 2.
        double[][] wq = {{1, 0}, {0, 1}, {1, 0}};
        double[][] wk = {{0, 1}, {1, 0}, {1, 1}};
        double[][] wv = {{1, 0}, {0, 1}, {0.5, 0.5}};
        double[][] q = matmul(x, wq), k = matmul(x, wk), v = matmul(x, wv);
        show("Q = X Wq", q); show("K = X Wk", k); show("V = X Wv", v);

        // scores[i][j] = q_i . k_j / sqrt(d_k); a token may only look at itself and earlier tokens.
        double[][] scores = new double[3][3];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                scores[i][j] = j > i ? Double.NEGATIVE_INFINITY : (q[i][0] * k[j][0] + q[i][1] * k[j][1]) / Math.sqrt(2.0);
        show("scores = Q K^T / sqrt(2), future masked", scores);

        // Softmax each row: exp, then divide by the row sum. exp(-inf) = 0, so masked weights vanish.
        double[][] weights = new double[3][3];
        for (int i = 0; i < 3; i++) {
            double max = Math.max(scores[i][0], Math.max(scores[i][1], scores[i][2]));
            double[] e = new double[3];
            double sum = 0;
            for (int j = 0; j < 3; j++) { e[j] = Math.exp(scores[i][j] - max); sum += e[j]; }
            for (int j = 0; j < 3; j++) weights[i][j] = e[j] / sum;
        }
        show("weights = softmax(scores)", weights);
        show("output = weights V", matmul(weights, v));
    }
}
