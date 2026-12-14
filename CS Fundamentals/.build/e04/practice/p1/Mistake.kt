class RectSum(grid: Array<IntArray>) {
    private val rows = grid.size
    private val cols = grid.firstOrNull()?.size ?: 0
    private val p = Array(rows + 1) { LongArray(cols + 1) }

    init {   // Mistake: the block above-left is counted twice and never subtracted
        for (r in 0 until rows) for (c in 0 until cols)
            p[r + 1][c + 1] = grid[r][c] + p[r][c + 1] + p[r + 1][c]
    }

    fun sum(r1: Int, c1: Int, r2: Int, c2: Int): Long = p[r2][c2] - p[r1][c2] - p[r2][c1] + p[r1][c1]
}
