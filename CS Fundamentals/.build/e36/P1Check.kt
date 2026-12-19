import java.io.File

fun main() {
    for (file in listOf("bad.mini", "primes.mini")) {
        val funs = parse(File(file).readText())
        val errors = Checker(funs).check()
        println("$file: ${funs.size} functions, ${errors.size} error(s)")
        errors.forEach { println("  $it") }
    }
}
