class RectSum(grid: Array<IntArray>) {
    private val rows = grid.size
    private val cols = grid.firstOrNull()?.size ?: 0
    private val p = Array(rows + 1) { LongArray(cols + 1) }   // p[r][c] = sum of rows 0 until r, cols 0 until c

    init {
        // TODO: fill p from the grid
    }

    fun sum(r1: Int, c1: Int, r2: Int, c2: Int): Long {
        TODO("four lookups in p: inclusion-exclusion")
    }
}
