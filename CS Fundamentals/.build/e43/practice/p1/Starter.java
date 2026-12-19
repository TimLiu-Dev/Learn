import java.util.*;

public class Practice {
    // A scalar that remembers how it was computed, so it can send gradients back to its inputs.
    static final class Value {
        final double data;
        final List<Value> parents;
        double grad = 0.0;
        Runnable backwardStep = () -> {};

        Value(double data, Value... parents) { this.data = data; this.parents = List.of(parents); }

        Value add(Value o) {
            Value out = new Value(data + o.data, this, o);
            out.backwardStep = () -> { grad += out.grad; o.grad += out.grad; };
            return out;
        }

        Value mul(Value o) {
            Value out = new Value(data * o.data, this, o);
            out.backwardStep = () -> { throw new UnsupportedOperationException("TODO: send o.data * out.grad to this, and data * out.grad to o"); };
            return out;
        }

        Value tanh() {
            double t = Math.tanh(data);
            Value out = new Value(t, this);
            out.backwardStep = () -> { throw new UnsupportedOperationException("TODO: send (1 - t * t) * out.grad to this"); };
            return out;
        }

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

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.6f", x); }

    static double neuron(double w, double x, double b) { return Math.tanh(w * x + b); }

    public static void main(String[] args) {
        check("a product sends each factor the other one", "-3.000000 2.000000", () -> {
            Value a = new Value(2.0), b = new Value(-3.0);
            a.mul(b).backward();
            return f(a.grad) + " " + f(b.grad);
        });
        check("tanh scales by one minus its output squared", f(1 - Math.tanh(0.5) * Math.tanh(0.5)), () -> {
            Value x = new Value(0.5);
            x.tanh().backward();
            return f(x.grad);
        });
        check("a value used twice gets both contributions", "6.000000", () -> {
            Value x = new Value(3.0);
            x.mul(x).backward();
            return f(x.grad);
        });
        check("a neuron matches finite differences", true, () -> {
            Value w = new Value(0.7), x = new Value(-1.2), b = new Value(0.4);
            w.mul(x).add(b).tanh().backward();
            double h = 1e-6;
            double dw = (neuron(0.7 + h, -1.2, 0.4) - neuron(0.7 - h, -1.2, 0.4)) / (2 * h);
            double dx = (neuron(0.7, -1.2 + h, 0.4) - neuron(0.7, -1.2 - h, 0.4)) / (2 * h);
            double db = (neuron(0.7, -1.2, 0.4 + h) - neuron(0.7, -1.2, 0.4 - h)) / (2 * h);
            return Math.abs(dw - w.grad) < 1e-7 && Math.abs(dx - x.grad) < 1e-7 && Math.abs(db - b.grad) < 1e-7;
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
