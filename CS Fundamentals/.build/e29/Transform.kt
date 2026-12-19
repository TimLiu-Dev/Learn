import java.util.Locale

// A rows x cols matrix stored row by row in one DoubleArray: entry (i, j) lives at a[i * cols + j].
class Matrix(val rows: Int, val cols: Int, val a: DoubleArray = DoubleArray(rows * cols)) {
    operator fun get(i: Int, j: Int) = a[i * cols + j]
    operator fun set(i: Int, j: Int, v: Double) { a[i * cols + j] = v }

    operator fun times(x: DoubleArray): DoubleArray {           // y[i] = row i · x
        require(cols == x.size)
        return DoubleArray(rows) { i -> (0 until cols).sumOf { k -> this[i, k] * x[k] } }
    }

    operator fun times(b: Matrix): Matrix {                     // (AB)[i, j] = row i of A · column j of B
        require(cols == b.rows)
        val c = Matrix(rows, b.cols)
        for (i in 0 until rows) for (k in 0 until cols) for (j in 0 until b.cols)
            c[i, j] += this[i, k] * b[k, j]
        return c
    }

    fun transpose() = Matrix(cols, rows).also { t -> for (i in 0 until rows) for (j in 0 until cols) t[j, i] = this[i, j] }
    override fun equals(other: Any?) = other is Matrix && rows == other.rows && cols == other.cols && a.contentEquals(other.a)
    override fun hashCode() = a.contentHashCode()
    override fun toString() = (0 until rows).joinToString(" ", "[", "]") { i ->
        (0 until cols).joinToString(", ", "[", "]") { j -> String.format(Locale.ROOT, "%.0f", this[i, j]) }
    }

    companion object {
        fun of(vararg rows: DoubleArray) = Matrix(rows.size, rows[0].size, rows.reduce { x, y -> x + y })
        fun identity(n: Int) = Matrix(n, n).also { m -> for (i in 0 until n) m[i, i] = 1.0 }
    }
}

fun show(x: DoubleArray) = x.joinToString(", ", "(", ")") { String.format(Locale.ROOT, "%.0f", it) }

fun main() {
    val rot = Matrix.of(doubleArrayOf(0.0, -1.0), doubleArrayOf(1.0, 0.0))   // turn 90 degrees anticlockwise
    val stretch = Matrix.of(doubleArrayOf(2.0, 0.0), doubleArrayOf(0.0, 1.0))  // double every x
    println("rot * (1, 0) = ${show(rot * doubleArrayOf(1.0, 0.0))}   rot * (0, 1) = ${show(rot * doubleArrayOf(0.0, 1.0))}")
    val x = doubleArrayOf(1.0, 1.0)
    println("stretch * (rot * x) = ${show(stretch * (rot * x))}")
    println("(stretch * rot) * x = ${show((stretch * rot) * x)}")
    println("stretch * rot = ${stretch * rot}   rot * stretch = ${rot * stretch}")
    println("(rot * stretch) * x = ${show((rot * stretch) * x)}")
    println("rot * rot^T = ${rot * rot.transpose()}")
    println("(stretch*rot)^T == rot^T * stretch^T: ${(stretch * rot).transpose() == rot.transpose() * stretch.transpose()}")
    val wide = Matrix.of(doubleArrayOf(1.0, 2.0, 3.0), doubleArrayOf(4.0, 5.0, 6.0))  // 2 x 3
    println("wide (2x3) * wide^T (3x2) = ${wide * wide.transpose()}   wide * I3 == wide: ${wide * Matrix.identity(3) == wide}")
}
