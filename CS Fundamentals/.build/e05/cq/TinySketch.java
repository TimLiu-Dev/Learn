public class TinySketch {
    static int[][] table = new int[2][4];                 // d = 2 rows, w = 4 counters

    static int col(int row, int x) { return row == 0 ? x % 4 : (x / 4) % 4; }   // two toy "hashes"

    static void add(int x) { for (int r = 0; r < 2; r++) table[r][col(r, x)]++; }

    static int estimate(int x) { return Math.min(table[0][col(0, x)], table[1][col(1, x)]); }

    public static void main(String[] args) {
        for (int x : new int[] {1, 5, 5, 9, 2}) add(x);
        System.out.println(estimate(5) + " " + estimate(1) + " " + estimate(13));
    }
}
