package katas;

public class CountMin {
    final int w, d;
    private final int[][] table;

    public CountMin(double epsilon, double delta) {
        w = (int) Math.ceil(Math.E / epsilon);
        d = (int) Math.ceil(Math.log(1 / delta));
        table = new int[d][w];
    }

    private int column(int row, long h) { return Math.floorMod((int) h + row * (int) (h >>> 32), w); }

    public void add(String key) { long h = Hashing.hash64(key); for (int r = 0; r < d; r++) table[r][column(r, h)]++; }

    public int estimate(String key) {
        long h = Hashing.hash64(key);
        int min = Integer.MAX_VALUE;
        for (int r = 0; r < d; r++) min = Math.min(min, table[r][column(r, h)]);
        return min;
    }
}
