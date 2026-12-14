fun tokens(text: String) = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

fun main() {
    println(tokens("Don't panic! It's an e-mail."))
}
