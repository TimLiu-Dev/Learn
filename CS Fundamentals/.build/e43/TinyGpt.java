import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class TinyGpt {
    // ---------- one weight tensor, its gradient and Adam's two running averages ----------
    static final class Param {
        final double[] w, g, m, v;
        Param(int n) { w = new double[n]; g = new double[n]; m = new double[n]; v = new double[n]; }
    }

    // ---------- a decoder-only transformer: pre-LayerNorm blocks of causal self-attention + ReLU MLP ----------
    static final class Gpt {
        final int V, T, C, H, L, F;
        final Param wte, wpe, lnfG, lnfB, wOut;
        final Param[] ln1G, ln1B, wQkv, wO, ln2G, ln2B, w1, w2;
        final List<Param> params = new ArrayList<>();
        // activations kept from the forward pass for the backward pass
        int B, Tn, N;
        int[] idx, tgt;
        double[][] xIn, ln1, mean1, rstd1, qkv, att, atty, x1, ln2, mean2, rstd2, hPre, hAct;
        double[] xF, lnf, meanF, rstdF, probs;

        Gpt(int V, int T, int C, int H, int L, Random rnd) {
            this.V = V; this.T = T; this.C = C; this.H = H; this.L = L; this.F = 4 * C;
            wte = param(V * C, 0.1, rnd); wpe = param(T * C, 0.1, rnd);
            ln1G = new Param[L]; ln1B = new Param[L]; wQkv = new Param[L]; wO = new Param[L];
            ln2G = new Param[L]; ln2B = new Param[L]; w1 = new Param[L]; w2 = new Param[L];
            for (int l = 0; l < L; l++) {
                ln1G[l] = ones(C); ln1B[l] = param(C, 0, rnd);
                wQkv[l] = param(C * 3 * C, 1 / Math.sqrt(C), rnd);
                wO[l] = param(C * C, 1 / Math.sqrt(C), rnd);
                ln2G[l] = ones(C); ln2B[l] = param(C, 0, rnd);
                w1[l] = param(C * F, Math.sqrt(2.0 / C), rnd);   // He init: a ReLU follows
                w2[l] = param(F * C, 1 / Math.sqrt(F), rnd);
            }
            lnfG = ones(C); lnfB = param(C, 0, rnd);
            wOut = param(C * V, 1 / Math.sqrt(C), rnd);
        }

        Param param(int n, double std, Random rnd) {
            Param p = new Param(n);
            for (int i = 0; i < n; i++) p.w[i] = std * rnd.nextGaussian();
            params.add(p);
            return p;
        }

        Param ones(int n) { Param p = new Param(n); Arrays.fill(p.w, 1.0); params.add(p); return p; }

        // tokens: B rows of Tn ids; targets may be null (generation). Returns the mean cross-entropy, or 0.
        double forward(int[] tokens, int[] targets, int B, int Tn) {
            this.B = B; this.Tn = Tn; N = B * Tn; idx = tokens; tgt = targets;
            xIn = new double[L + 1][]; ln1 = new double[L][]; mean1 = new double[L][]; rstd1 = new double[L][];
            qkv = new double[L][]; att = new double[L][]; atty = new double[L][]; x1 = new double[L][];
            ln2 = new double[L][]; mean2 = new double[L][]; rstd2 = new double[L][]; hPre = new double[L][]; hAct = new double[L][];
            double[] x = new double[N * C];
            for (int n = 0; n < N; n++)
                for (int c = 0; c < C; c++) x[n * C + c] = wte.w[tokens[n] * C + c] + wpe.w[(n % Tn) * C + c];
            for (int l = 0; l < L; l++) {
                xIn[l] = x;
                mean1[l] = new double[N]; rstd1[l] = new double[N];
                ln1[l] = layerNorm(x, ln1G[l].w, ln1B[l].w, mean1[l], rstd1[l]);
                qkv[l] = matmul(ln1[l], wQkv[l].w, C, 3 * C);
                att[l] = new double[B * H * Tn * Tn];
                atty[l] = attention(qkv[l], att[l]);
                double[] proj = matmul(atty[l], wO[l].w, C, C);
                x1[l] = new double[N * C];
                for (int i = 0; i < N * C; i++) x1[l][i] = x[i] + proj[i];           // residual
                mean2[l] = new double[N]; rstd2[l] = new double[N];
                ln2[l] = layerNorm(x1[l], ln2G[l].w, ln2B[l].w, mean2[l], rstd2[l]);
                hPre[l] = matmul(ln2[l], w1[l].w, C, F);
                hAct[l] = new double[N * F];
                for (int i = 0; i < N * F; i++) hAct[l][i] = Math.max(0.0, hPre[l][i]);
                double[] mlp = matmul(hAct[l], w2[l].w, F, C);
                x = new double[N * C];
                for (int i = 0; i < N * C; i++) x[i] = x1[l][i] + mlp[i];            // residual
            }
            xF = x; meanF = new double[N]; rstdF = new double[N];
            lnf = layerNorm(x, lnfG.w, lnfB.w, meanF, rstdF);
            probs = matmul(lnf, wOut.w, C, V);                                         // logits, softmaxed in place
            double loss = 0;
            for (int n = 0; n < N; n++) {
                int o = n * V;
                double max = Double.NEGATIVE_INFINITY, sum = 0;
                for (int j = 0; j < V; j++) max = Math.max(max, probs[o + j]);
                for (int j = 0; j < V; j++) { probs[o + j] = Math.exp(probs[o + j] - max); sum += probs[o + j]; }
                for (int j = 0; j < V; j++) probs[o + j] /= sum;
                if (targets != null) loss -= Math.log(probs[o + targets[n]]);
            }
            return loss / N;
        }

        void backward() {
            for (Param p : params) Arrays.fill(p.g, 0.0);
            double[] dLogits = new double[N * V];
            for (int n = 0; n < N; n++)                                                // softmax + cross-entropy: (p - onehot) / N
                for (int j = 0; j < V; j++) dLogits[n * V + j] = (probs[n * V + j] - (j == tgt[n] ? 1 : 0)) / N;
            double[] dLnf = matmulBack(dLogits, lnf, wOut, C, V);
            double[] dx = new double[N * C];
            layerNormBack(dLnf, xF, lnfG, lnfB, meanF, rstdF, dx);
            for (int l = L - 1; l >= 0; l--) {
                double[] dHAct = matmulBack(dx, hAct[l], w2[l], F, C);              // dx flows into the MLP branch...
                for (int i = 0; i < N * F; i++) if (hPre[l][i] <= 0) dHAct[i] = 0;
                double[] dLn2 = matmulBack(dHAct, ln2[l], w1[l], C, F);
                double[] dx1 = dx.clone();                                             // ...and straight through the residual
                layerNormBack(dLn2, x1[l], ln2G[l], ln2B[l], mean2[l], rstd2[l], dx1);
                double[] dAtty = matmulBack(dx1, atty[l], wO[l], C, C);
                double[] dQkv = attentionBack(dAtty, qkv[l], att[l]);
                double[] dLn1 = matmulBack(dQkv, ln1[l], wQkv[l], C, 3 * C);
                dx = dx1.clone();
                layerNormBack(dLn1, xIn[l], ln1G[l], ln1B[l], mean1[l], rstd1[l], dx);
            }
            for (int n = 0; n < N; n++)
                for (int c = 0; c < C; c++) { wte.g[idx[n] * C + c] += dx[n * C + c]; wpe.g[(n % Tn) * C + c] += dx[n * C + c]; }
        }

        // out[n][o] = sum_i x[n][i] * w[i][o]
        double[] matmul(double[] x, double[] w, int in, int out) {
            double[] y = new double[N * out];
            for (int n = 0; n < N; n++)
                for (int i = 0; i < in; i++) {
                    double xi = x[n * in + i];
                    for (int o = 0; o < out; o++) y[n * out + o] += xi * w[i * out + o];
                }
            return y;
        }

        // given dy, add dW = x^T dy into w.g and return dx = dy W^T
        double[] matmulBack(double[] dy, double[] x, Param w, int in, int out) {
            double[] dx = new double[N * in];
            for (int n = 0; n < N; n++)
                for (int i = 0; i < in; i++) {
                    double s = 0, xi = x[n * in + i];
                    for (int o = 0; o < out; o++) { s += dy[n * out + o] * w.w[i * out + o]; w.g[i * out + o] += xi * dy[n * out + o]; }
                    dx[n * in + i] = s;
                }
            return dx;
        }

        double[] layerNorm(double[] x, double[] g, double[] b, double[] mean, double[] rstd) {
            double[] y = new double[N * C];
            for (int n = 0; n < N; n++) {
                double m = 0, var = 0;
                for (int c = 0; c < C; c++) m += x[n * C + c];
                m /= C;
                for (int c = 0; c < C; c++) { double d = x[n * C + c] - m; var += d * d; }
                double r = 1 / Math.sqrt(var / C + 1e-5);
                mean[n] = m; rstd[n] = r;
                for (int c = 0; c < C; c++) y[n * C + c] = (x[n * C + c] - m) * r * g[c] + b[c];
            }
            return y;
        }

        // adds the gradient with respect to x into dx
        void layerNormBack(double[] dy, double[] x, Param g, Param b, double[] mean, double[] rstd, double[] dx) {
            for (int n = 0; n < N; n++) {
                double dMean = 0, dDot = 0;
                for (int c = 0; c < C; c++) {
                    double xhat = (x[n * C + c] - mean[n]) * rstd[n], dxhat = dy[n * C + c] * g.w[c];
                    g.g[c] += dy[n * C + c] * xhat; b.g[c] += dy[n * C + c];
                    dMean += dxhat; dDot += dxhat * xhat;
                }
                dMean /= C; dDot /= C;
                for (int c = 0; c < C; c++) {
                    double xhat = (x[n * C + c] - mean[n]) * rstd[n];
                    dx[n * C + c] += rstd[n] * (dy[n * C + c] * g.w[c] - dMean - xhat * dDot);
                }
            }
        }

        // causal multi-head attention; qkv rows are [q | k | v], each C wide, head h uses columns h*hs .. h*hs+hs-1
        double[] attention(double[] qkv, double[] att) {
            int hs = C / H, C3 = 3 * C;
            double scale = 1 / Math.sqrt(hs);
            double[] y = new double[N * C];
            for (int b = 0; b < B; b++)
                for (int h = 0; h < H; h++)
                    for (int t = 0; t < Tn; t++) {
                        int q = (b * Tn + t) * C3 + h * hs, a = ((b * H + h) * Tn + t) * Tn;
                        double max = Double.NEGATIVE_INFINITY, sum = 0;
                        for (int t2 = 0; t2 <= t; t2++) {                              // the mask: only t2 <= t
                            int k = (b * Tn + t2) * C3 + C + h * hs;
                            double s = 0;
                            for (int i = 0; i < hs; i++) s += qkv[q + i] * qkv[k + i];
                            att[a + t2] = s * scale;
                            max = Math.max(max, att[a + t2]);
                        }
                        for (int t2 = 0; t2 <= t; t2++) { att[a + t2] = Math.exp(att[a + t2] - max); sum += att[a + t2]; }
                        for (int t2 = 0; t2 <= t; t2++) {
                            att[a + t2] /= sum;
                            int v = (b * Tn + t2) * C3 + 2 * C + h * hs, o = (b * Tn + t) * C + h * hs;
                            for (int i = 0; i < hs; i++) y[o + i] += att[a + t2] * qkv[v + i];
                        }
                    }
            return y;
        }

        double[] attentionBack(double[] dy, double[] qkv, double[] att) {
            int hs = C / H, C3 = 3 * C;
            double scale = 1 / Math.sqrt(hs);
            double[] dQkv = new double[N * C3], dAtt = new double[Tn];
            for (int b = 0; b < B; b++)
                for (int h = 0; h < H; h++)
                    for (int t = 0; t < Tn; t++) {
                        int q = (b * Tn + t) * C3 + h * hs, a = ((b * H + h) * Tn + t) * Tn, o = (b * Tn + t) * C + h * hs;
                        double dot = 0;
                        for (int t2 = 0; t2 <= t; t2++) {                              // through the weighted sum of values
                            int v = (b * Tn + t2) * C3 + 2 * C + h * hs;
                            double s = 0;
                            for (int i = 0; i < hs; i++) { s += dy[o + i] * qkv[v + i]; dQkv[v + i] += att[a + t2] * dy[o + i]; }
                            dAtt[t2] = s;
                            dot += att[a + t2] * s;
                        }
                        for (int t2 = 0; t2 <= t; t2++) {                              // through the softmax, then q.k
                            double dScore = att[a + t2] * (dAtt[t2] - dot) * scale;
                            int k = (b * Tn + t2) * C3 + C + h * hs;
                            for (int i = 0; i < hs; i++) { dQkv[q + i] += dScore * qkv[k + i]; dQkv[k + i] += dScore * qkv[q + i]; }
                        }
                    }
            return dQkv;
        }

        // Adam (Kingma and Ba, Algorithm 1), step t counts from 1
        void adam(double lr, int t) {
            double b1 = 0.9, b2 = 0.999, eps = 1e-8;
            for (Param p : params)
                for (int i = 0; i < p.w.length; i++) {
                    p.m[i] = b1 * p.m[i] + (1 - b1) * p.g[i];
                    p.v[i] = b2 * p.v[i] + (1 - b2) * p.g[i] * p.g[i];
                    double mHat = p.m[i] / (1 - Math.pow(b1, t)), vHat = p.v[i] / (1 - Math.pow(b2, t));
                    p.w[i] -= lr * mHat / (Math.sqrt(vHat) + eps);
                }
        }

        int count() { int s = 0; for (Param p : params) s += p.w.length; return s; }
    }

    // ---------- data ----------
    static String loadText(String path) throws Exception {
        String raw = Files.readString(Path.of(path));
        int start = raw.indexOf('\n', raw.indexOf("*** START OF")) + 1;
        int end = raw.indexOf("*** END OF");
        return raw.substring(start, end).trim().replaceAll("\\s+", " ");
    }

    static String vocab;
    static int[] encode(String s) { int[] r = new int[s.length()]; for (int i = 0; i < r.length; i++) r[i] = vocab.indexOf(s.charAt(i)); return r; }

    // mean loss over every position of the text, cut into windows of T, in bits per character
    static double bitsPerChar(Gpt m, int[] data) {
        int T = m.T, windows = (data.length - 1) / T, done = 0;
        double total = 0;
        while (done < windows) {
            int b = Math.min(16, windows - done);
            int[] x = new int[b * T], y = new int[b * T];
            for (int r = 0; r < b; r++)
                for (int t = 0; t < T; t++) { x[r * T + t] = data[(done + r) * T + t]; y[r * T + t] = data[(done + r) * T + t + 1]; }
            total += m.forward(x, y, b, T) * b * T;
            done += b;
        }
        return total / (windows * T) / Math.log(2);
    }

    // trainEval: a fixed slice of the training text, the same size as the test text, so both are cheap to score
    static double train(Gpt m, int[] data, int[] trainEval, int[] val, int steps, int B, double lr, Random rnd, int every) {
        int T = m.T;
        double recent = 0;
        System.out.printf(Locale.ROOT, "step %4d  train %.3f  val %.3f bits/char%n", 0, bitsPerChar(m, trainEval), bitsPerChar(m, val));
        for (int step = 1; step <= steps; step++) {
            int[] x = new int[B * T], y = new int[B * T];
            for (int r = 0; r < B; r++) {                                             // a minibatch of random windows
                int s = rnd.nextInt(data.length - T);
                for (int t = 0; t < T; t++) { x[r * T + t] = data[s + t]; y[r * T + t] = data[s + t + 1]; }
            }
            recent += m.forward(x, y, B, T);
            m.backward();
            m.adam(lr, step);
            if (step % every == 0) {
                System.out.printf(Locale.ROOT, "step %4d  train %.3f  val %.3f bits/char  (batch loss %.3f)%n",
                    step, bitsPerChar(m, trainEval), bitsPerChar(m, val), recent / every / Math.log(2));
                recent = 0;
            }
        }
        return bitsPerChar(m, val);
    }

    static String sample(Gpt m, String prompt, int n, double temp, Random rnd) {
        StringBuilder sb = new StringBuilder(prompt);
        for (int i = 0; i < n; i++) {
            String ctx = sb.length() > m.T ? sb.substring(sb.length() - m.T) : sb.toString();
            m.forward(encode(ctx), null, 1, ctx.length());
            int o = (ctx.length() - 1) * m.V;
            double[] w = new double[m.V];                                              // p^(1/T), renormalised = softmax(logits / T)
            double sum = 0;
            for (int j = 0; j < m.V; j++) { w[j] = Math.pow(m.probs[o + j], 1 / temp); sum += w[j]; }
            double r = rnd.nextDouble() * sum;
            int pick = m.V - 1;
            for (int j = 0; j < m.V; j++) { r -= w[j]; if (r < 0) { pick = j; break; } }
            sb.append(vocab.charAt(pick));
        }
        return sb.toString();
    }

    // compare every analytic gradient with a centered finite difference, on a tiny random model
    static void gradCheck() {
        Random rnd = new Random(7);
        Gpt m = new Gpt(5, 4, 8, 2, 2, rnd);
        int[] x = new int[2 * 4], y = new int[2 * 4];
        for (int i = 0; i < x.length; i++) { x[i] = rnd.nextInt(5); y[i] = rnd.nextInt(5); }
        m.forward(x, y, 2, 4);
        m.backward();
        double worst = 0, h = 1e-5;
        for (Param p : m.params)
            for (int i = 0; i < p.w.length; i++) {
                double saved = p.w[i];
                p.w[i] = saved + h; double up = m.forward(x, y, 2, 4);
                p.w[i] = saved - h; double down = m.forward(x, y, 2, 4);
                p.w[i] = saved;
                double num = (up - down) / (2 * h), ana = p.g[i];
                double scale = Math.max(Math.abs(num), Math.abs(ana));
                if (scale > 1e-9) worst = Math.max(worst, Math.abs(num - ana) / scale);
            }
        System.out.printf(Locale.ROOT, "gradient check: %d parameters, worst relative error %.1e%n", m.count(), worst);
    }

    public static void main(String[] args) throws Exception {
        gradCheck();
        String text = loadText("data/alice.txt");
        int split = (int) (text.length() * 0.9);
        String trainText = text.substring(0, split), testText = text.substring(split);
        TreeSet<Character> chars = new TreeSet<>();
        for (char c : trainText.toCharArray()) chars.add(c);
        StringBuilder vb = new StringBuilder();
        for (char c : chars) vb.append(c);
        vocab = vb.toString();
        int unseen = 0;
        for (char c : testText.toCharArray()) if (vocab.indexOf(c) < 0) unseen++;
        System.out.printf("text: %d train chars, %d test chars, vocabulary %d, test chars not in it: %d%n",
            trainText.length(), testText.length(), vocab.length(), unseen);
        int[] train = encode(trainText), test = encode(testText);

        Random rnd = new Random(42);
        Gpt m = new Gpt(vocab.length(), 32, 48, 4, 2, rnd);
        System.out.printf("model: 2 layers, 4 heads, width 48, context 32, %d parameters%n", m.count());
        train(m, train, Arrays.copyOf(train, test.length), test, 3000, 16, 3e-3, rnd, 250);
        for (double temp : new double[] {0.5, 1.0})
            System.out.printf(Locale.ROOT, "T = %.1f: %s%n", temp, sample(m, "Alice ", 200, temp, rnd));

        // the same model trained on only 2,000 characters: watch the two curves part
        int[] tiny = Arrays.copyOf(train, 2000);
        Gpt small = new Gpt(vocab.length(), 32, 48, 4, 2, new Random(42));
        System.out.println("overfitting: the same model on the first 2,000 training characters only");
        train(small, tiny, tiny, test, 1000, 16, 3e-3, new Random(1), 100);
    }
}
