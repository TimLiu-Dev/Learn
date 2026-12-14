data class Sale(val country: String, val type: String, val amount: Long)

class Columns(val country: IntArray, val type: IntArray, val amount: LongArray,
              val countries: List<String>, val types: List<String>)

fun toColumns(rows: List<Sale>): Columns = TODO("dictionary codes in first-seen order, plus the amount column")

fun select(col: IntArray, code: Int): IntArray = TODO("positions where col[i] == code")

fun refine(col: IntArray, positions: IntArray, code: Int): IntArray = TODO("the positions whose col value matches")

fun sumWhere(c: Columns, country: String, type: String): Long = TODO("codes, select, refine, then sum amount")
