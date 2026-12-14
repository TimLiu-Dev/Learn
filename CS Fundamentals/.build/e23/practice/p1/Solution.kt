data class Sale(val country: String, val type: String, val amount: Long)

class Columns(val country: IntArray, val type: IntArray, val amount: LongArray,
              val countries: List<String>, val types: List<String>)

fun toColumns(rows: List<Sale>): Columns {
    val countries = LinkedHashMap<String, Int>(); val types = LinkedHashMap<String, Int>()
    val country = IntArray(rows.size) { countries.getOrPut(rows[it].country) { countries.size } }
    val type = IntArray(rows.size) { types.getOrPut(rows[it].type) { types.size } }
    return Columns(country, type, LongArray(rows.size) { rows[it].amount }, countries.keys.toList(), types.keys.toList())
}

fun select(col: IntArray, code: Int): IntArray = col.indices.filter { col[it] == code }.toIntArray()

fun refine(col: IntArray, positions: IntArray, code: Int): IntArray = positions.filter { col[it] == code }.toIntArray()

fun sumWhere(c: Columns, country: String, type: String): Long {
    val cc = c.countries.indexOf(country); val tc = c.types.indexOf(type)
    if (cc < 0 || tc < 0) return 0                                   // never seen: nothing can match
    return refine(c.type, select(c.country, cc), tc).sumOf { c.amount[it] }
}
