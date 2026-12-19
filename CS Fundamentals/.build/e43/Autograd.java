import java.util.*;

public class Autograd {
    // A scalar that remembers how it was computed, so it can send gradients back to its inputs.
    static final class Value {
        final double data;
        final List<Value> parents;
        double grad = 0.0;
        Runnable backwardStep = () -> {};

        Value(double data, Value... parents) { this.data = data; this.parents = List.of(parents); }

        Value add(Value o) {
            Value out = new Value(data + o.data, this, o);
            out.backwardStep = () -> { grad += out.grad; o.grad += out.grad; };           // d(a+b)/da = 1
            return out;
        }

        Value mul(Value o) {
            Value out = new Value(data * o.data, this, o);
            out.backwardStep = () -> { grad += o.data * out.grad; o.grad += data * out.grad; };   // d(ab)/da = b
            return out;
        }

        Value tanh() {
            double t = Math.tanh(data);
            Value out = new Value(t, this);
            out.backwardStep = () -> grad += (1 - t * t) * out.grad;                  // d tanh(a)/da = 1 - tanh²
            return out;
        }

        // Reverse mode: order the graph so every node comes after its inputs, then walk it backwards once.
        void backward() {
            List<Value> order = new ArrayList<>();
            visit(this, new HashSet<>(), order);
            grad = 1.0;
            for (int i = order.size() - 1; i >= 0; i--) order.get(i).backwardStep.run();
        }

        private static void visit(Value v, Set<Value> seen, List<Value> order) {
            if (seen.add(v)) { for (Value p : v.parents) visit(p, seen, order); order.add(v); }
        }
    }

    static String f(double x) { return String.format(Locale.ROOT, "%.6f", x); }

    // one neuron: tanh(w1*x1 + w2*x2 + b)
    static Value neuron(List<Value> p) { return p.get(0).mul(p.get(1)).add(p.get(2).mul(p.get(3))).add(p.get(4)).tanh(); }

    static List<Value> values(double[] xs, int nudge, double h) {
        List<Value> r = new ArrayList<>();
        for (int j = 0; j < xs.length; j++) r.add(new Value(j == nudge ? xs[j] + h : xs[j]));
        return r;
    }

    public static void main(String[] args) {
        String[] names = {"x1", "w1", "x2", "w2", "b"};
        double[] start = {2.0, 0.5, -1.0, 0.5, 0.25};
        List<Value> p = values(start, -1, 0);
        Value out = neuron(p);
        out.backward();
        System.out.println("output " + f(out.data));
        System.out.println("input  autograd   numeric");
        for (int i = 0; i < names.length; i++) {
            double h = 1e-6;
            double up = neuron(values(start, i, h)).data, down = neuron(values(start, i, -h)).data;
            System.out.println(String.format(Locale.ROOT, "%-5s %9s %9s", names[i], f(p.get(i).grad), f((up - down) / (2 * h))));
        }

        // a value used twice: y = x*x + x, so dy/dx = 2x + 1 = 7 at x = 3
        Value x = new Value(3.0);
        Value y = x.mul(x).add(x);
        y.backward();
        System.out.println("x used three times, dy/dx = " + x.grad);

        // a training loop: fit tanh(w*x + b) to four points by gradient descent
        double[] xs = {-2.0, -1.0, 1.0, 2.0}, ys = {-0.9, -0.6, 0.2, 0.7};
        double w = 0.1, b = 0.0;
        for (int step = 0; step <= 100; step++) {
            Value wv = new Value(w), bv = new Value(b);
            Value loss = new Value(0.0);
            for (int i = 0; i < xs.length; i++) {
                Value err = wv.mul(new Value(xs[i])).add(bv).tanh().add(new Value(-ys[i]));
                loss = loss.add(err.mul(err));
            }
            loss.backward();
            if (step % 25 == 0) System.out.println(String.format(Locale.ROOT, "step %3d  loss %s  w %s  b %s", step, f(loss.data), f(w), f(b)));
            w -= 0.05 * wv.grad; b -= 0.05 * bv.grad;
        }
    }
}
