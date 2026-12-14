var queries = 0

fun author(id: Int): String { queries++; return "a$id" }

fun main() {
    val books = listOf(1, 2, 1, 3)              // the author id of each book
    val names = books.map { author(it) }
    val unique = books.distinct().associateWith { author(it) }
    println("$queries ${names.size} ${unique.size}")
}
