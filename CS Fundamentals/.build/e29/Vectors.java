import java.util.Locale;

public class Vectors {
    static double dot(double[] a, double[] b) {
        if (a.length != b.length) throw new IllegalArgumentException("sizes differ: " + a.length + " vs " + b.length);
        double sum = 0;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }

    static double norm(double[] a) { return Math.sqrt(dot(a, a)); }                 // length |a|
    static double cosine(double[] a, double[] b) { return dot(a, b) / (norm(a) * norm(b)); }
    static double[] scale(double k, double[] a) {
        double[] r = new double[a.length];
        for (int i = 0; i < a.length; i++) r[i] = k * a[i];
        return r;
    }
    static double[] minus(double[] a, double[] b) {
        double[] r = new double[a.length];
        for (int i = 0; i < a.length; i++) r[i] = a[i] - b[i];
        return r;
    }
    static double[] normalize(double[] a) { return scale(1 / norm(a), a); }         // same direction, length 1
    static double[] project(double[] a, double[] b) { return scale(dot(a, b) / dot(b, b), b); }  // the part of a along b

    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }
    static String show(double[] a) {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < a.length; i++) sb.append(i > 0 ? ", " : "").append(f(a[i]));
        return sb.append(")").toString();
    }

    public static void main(String[] args) {
        double[] a = {3, 4};
        double[] b = {4, 3};
        System.out.println("a·b = " + f(dot(a, b)) + "   |a| = " + f(norm(a)) + "   |b| = " + f(norm(b)));
        double c = cosine(a, b);
        System.out.println("cos = " + f(c) + "   angle = " + f(Math.toDegrees(Math.acos(c))) + " degrees");
        double[] p = project(a, b);
        double[] rest = minus(a, p);
        System.out.println("a along b = " + show(p) + "   the rest = " + show(rest) + "   rest·b = " + f(dot(rest, b)));
        System.out.println("cos with (-4, 3) = " + f(cosine(a, new double[] {-4, 3})) + "   cos with -a = " + f(cosine(a, scale(-1, a))));

        // Word counts for the words [kotlin, java, coffee, island]
        String[] names = {"Kotlin vs Java note", "Java travel guide", "coffee blog"};
        double[][] docs = {{3, 3, 0, 0}, {0, 8, 2, 30}, {0, 5, 40, 0}};
        double[] query = {1, 1, 0, 0};                                                  // "kotlin java"
        System.out.println("query \"kotlin java\":      dot    cosine");
        for (int i = 0; i < docs.length; i++)
            System.out.println(String.format(Locale.ROOT, "  %-20s %7.4f %7.4f", names[i], dot(query, docs[i]), cosine(query, docs[i])));
        double[] q = normalize(query);                                                  // normalise once, up front...
        StringBuilder line = new StringBuilder("normalised, then dot:   ");
        for (int i = 0; i < docs.length; i++) line.append(i > 0 ? "  " : "").append(f(dot(q, normalize(docs[i]))));  // ...then dot IS cosine
        System.out.println(line);

        double[] v = {1, 1, 1};
        System.out.println("cosine(v, v) = " + cosine(v, v) + "   acos = " + Math.acos(cosine(v, v))
            + "   clamped acos = " + Math.acos(Math.clamp(cosine(v, v), -1.0, 1.0)));
    }
}
