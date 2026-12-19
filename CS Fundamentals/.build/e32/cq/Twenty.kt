import java.util.Locale
import kotlin.math.pow

fun main() {
    // 20 independent metrics, none really changed, each tested at the 5% level
    val atLeastOne = 1 - 0.95.pow(20)
    println(String.format(Locale.ROOT, "%.2f", atLeastOne))
}
