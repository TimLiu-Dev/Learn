public class Alias {
    static class Point { int x; int y; }

    public static void main(String[] args) {
        Point p = new Point();
        p.x = 1;
        Point q = p;          // in C, struct point q = p; would copy
        q.x = 2;
        Point[] row = {p, p};
        row[1].x = 3;
        System.out.println(p.x + " " + q.x + " " + row[0].x);
    }
}
