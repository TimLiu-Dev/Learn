fun main() {
    val sku = Regex("[A-Z]{3}-[0-9]{4}")
    println(listOf(
        sku.matches("MUG-0001"),
        sku.matches("MUG-00012"),
        sku.containsMatchIn("MUG-00012"),
    ))
}
