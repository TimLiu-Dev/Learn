import kotlin.math.ceil
import kotlin.math.log2

// Bits per character: H = -sum of p * log2(p) over the distinct characters.
fun entropy(text: String): Double {
    TODO("count each character, turn counts into probabilities, sum -p * log2(p)")
}

// The order-0 bound in whole bytes: ceil(H * n / 8).
fun orderZeroBytes(text: String): Int {
    TODO("use entropy(text) and text.length")
}
