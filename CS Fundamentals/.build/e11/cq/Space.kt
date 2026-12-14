fun main() {
    val line = "data:  Hello"                          // two spaces after the colon
    val value = line.substringAfter(":").removePrefix(" ")
    println("[$value] ${value.length}")
}
