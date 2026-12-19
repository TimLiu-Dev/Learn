import java.util.Locale;
import java.util.Random;

public class AttnGrad {
    static final int T = 4;      // tokens
    static final int D = 3;      // width of each token vector and of the one attention head

    // rows of a T×D or D×D matrix stored flat
    static double[] matmul(double[] a, double[] b, int rows) {
        double[] y = new double[rows * D];
        for (int k = 0; k < y.length; k++) { double s = 0; for (int i = 0; i < D; i++) s += a[(k / D) * D + i] * b[i * D + k % D]; y[k] = s; }
        return y;
    }

    static final class Head {
        final double[] q, k, v, att = new double[T * T], out = new double[T * D];   // att[t][s] = weight token t puts on token s

        Head(double[] x, double[] wq, double[] wk, double[] wv) {
            q = matmul(x, wq, T); k = matmul(x, wk, T); v = matmul(x, wv, T);
            for (int t = 0; t < T; t++) {
                double max = Double.NEGATIVE_INFINITY, sum = 0;
                for (int s = 0; s <= t; s++) {                 // causal: s > t stays exactly 0
                    double dot = 0; for (int i = 0; i < D; i++) dot += q[t * D + i] * k[s * D + i];
                    att[t * T + s] = dot / Math.sqrt(D); max = Math.max(max, att[t * T + s]);
                }
                for (int s = 0; s <= t; s++) { att[t * T + s] = Math.exp(att[t * T + s] - max); sum += att[t * T + s]; }
                for (int s = 0; s <= t; s++) { att[t * T + s] /= sum; for (int i = 0; i < D; i++) out[t * D + i] += att[t * T + s] * v[s * D + i]; }
            }
        }

        // given dOut, return dQ, dK, dV (each T×D); buggy = forget the "- dot" term of the softmax's derivative
        double[][] backward(double[] dOut, boolean buggy) {
            double[] dq = new double[T * D], dk = new double[T * D], dv = new double[T * D], dAtt = new double[T];
            for (int t = 0; t < T; t++) {
                double dot = 0;
                for (int s = 0; s <= t; s++) {
                    double g = 0;
                    for (int i = 0; i < D; i++) { g += dOut[t * D + i] * v[s * D + i]; dv[s * D + i] += att[t * T + s] * dOut[t * D + i]; }
                    dAtt[s] = g; dot += att[t * T + s] * g;
                }
                for (int s = 0; s <= t; s++) {
                    double dScore = att[t * T + s] * (dAtt[s] - (buggy ? 0.0 : dot)) / Math.sqrt(D);
                    for (int i = 0; i < D; i++) { dq[t * D + i] += dScore * k[s * D + i]; dk[s * D + i] += dScore * q[t * D + i]; }
                }
            }
            return new double[][] {dq, dk, dv};
        }
    }

    // dW = X^T dY for Y = X W
    static double[] weightGrad(double[] x, double[] dy) {
        double[] g = new double[D * D];
        for (int k = 0; k < g.length; k++) { double s = 0; for (int t = 0; t < T; t++) s += x[t * D + k / D] * dy[t * D + k % D]; g[k] = s; }
        return g;
    }

    static double loss(Head h, double[] r) { double s = 0; for (int i = 0; i < h.out.length; i++) s += h.out[i] * r[i]; return s; }

    public static void main(String[] args) {
        Random rnd = new Random(5);
        double[][] m = new double[5][];
        int[] sizes = {T * D, D * D, D * D, D * D, T * D};
        for (int j = 0; j < 5; j++) { m[j] = new double[sizes[j]]; for (int i = 0; i < sizes[j]; i++) m[j][i] = rnd.nextGaussian(); }
        double[] x = m[0], wq = m[1], wk = m[2], wv = m[3], r = m[4];   // loss = sum(out * r), so dLoss/dOut = r

        Head head = new Head(x, wq, wk, wv);
        System.out.println("attention weights (row = token, column = token it looks at)");
        for (int t = 0; t < T; t++) {
            StringBuilder sb = new StringBuilder();
            for (int s = 0; s < T; s++) sb.append(s == 0 ? "" : " ").append(String.format(Locale.ROOT, "%.3f", head.att[t * T + s]));
            System.out.println(sb);
        }

        for (boolean buggy : new boolean[] {false, true}) {
            double[][] d = head.backward(r, buggy);
            double[][] analytic = {weightGrad(x, d[0]), weightGrad(x, d[1]), weightGrad(x, d[2])};
            double[][] ws = {wq, wk, wv};
            double worst = 0;
            for (int j = 0; j < 3; j++)
                for (int i = 0; i < ws[j].length; i++) {
                    double saved = ws[j][i], h = 1e-6;
                    ws[j][i] = saved + h; double up = loss(new Head(x, wq, wk, wv), r);
                    ws[j][i] = saved - h; double down = loss(new Head(x, wq, wk, wv), r);
                    ws[j][i] = saved;
                    double num = (up - down) / (2 * h), ana = analytic[j][i];
                    worst = Math.max(worst, Math.abs(num - ana) / Math.max(Math.max(Math.abs(num), Math.abs(ana)), 1e-12));
                }
            System.out.println(String.format(Locale.ROOT, "%s backward: worst relative error over Wq, Wk, Wv = %.1e", buggy ? "buggy  " : "correct", worst));
        }
    }
}
