import java.math.BigInteger
import java.math.BigInteger.ONE
import java.security.KeyPairGenerator
import java.util.Random
import javax.crypto.Cipher

// TOY RSA: tiny keys and no padding. For learning only. Never use it for real.
class ToyRsa(bits: Int, val e: BigInteger, rnd: Random) {
    val n: BigInteger
    private val d: BigInteger
    init {
        var p: BigInteger; var q: BigInteger
        do { p = BigInteger.probablePrime(bits / 2, rnd) } while ((p - ONE).gcd(e) != ONE)
        do { q = BigInteger.probablePrime(bits / 2, rnd) } while (q == p || (q - ONE).gcd(e) != ONE)
        n = p * q
        d = e.modInverse((p - ONE) * (q - ONE))           // Part 1's inverse, via the JDK
    }
    fun encrypt(m: BigInteger): BigInteger = m.modPow(e, n)   // "textbook": deterministic
    fun decrypt(c: BigInteger): BigInteger = c.modPow(d, n)
}

fun num(s: String) = BigInteger(1, s.toByteArray())
fun str(m: BigInteger) = String(m.toByteArray().dropWhile { it == 0.toByte() }.toByteArray())

fun cubeRoot(x: BigInteger): BigInteger {                    // largest r with r^3 <= x, by binary search
    var lo = BigInteger.ZERO; var hi = ONE.shiftLeft(x.bitLength() / 3 + 1)
    while (lo < hi) {
        val mid = (lo + hi + ONE).shiftRight(1)
        if (mid.pow(3) <= x) lo = mid else hi = mid - ONE
    }
    return lo
}

fun main() {
    val rnd = Random(41)
    val e = BigInteger.valueOf(65537)
    val key = ToyRsa(64, e, rnd)
    val m = num("hi")
    val c = key.encrypt(m)
    println("toy key: n = ${key.n} (${key.n.bitLength()} bits), e = $e")
    println("encrypt \"hi\" = $m -> $c -> decrypt -> \"${str(key.decrypt(c))}\"")

    // Attack 1: deterministic. Anyone can encrypt the guesses and compare.
    val vote = key.encrypt(num("yes"))
    val guess = listOf("yes", "no").first { key.encrypt(num(it)) == vote }
    println("attack 1, guess and compare: the vote was \"$guess\"")

    // Attack 2: malleable. Multiply the ciphertext by 2^e and the plaintext doubles.
    val salary = key.encrypt(BigInteger.valueOf(1000))
    val forged = salary * BigInteger.TWO.modPow(e, key.n) % key.n
    println("attack 2, multiply by 2^e: 1000 decrypts as ${key.decrypt(forged)}")

    // Attack 3: e = 3 and a short message. m^3 < n, so "mod n" never wrapped.
    val key3 = ToyRsa(512, BigInteger.valueOf(3), rnd)
    val c3 = key3.encrypt(num("attack at dawn"))
    println("attack 3, e = 3: integer cube root of the ciphertext = \"${str(cubeRoot(c3))}\"")

    // The IND-CPA game: the adversary picks m0, m1, gets Enc(m_b) and guesses b.
    val k = ToyRsa(256, e, rnd)
    val m0 = num("yes"); val m1 = num("no")
    fun pad(m: BigInteger) = BigInteger(64, rnd).shiftLeft(64) + m   // toy random padding
    fun advantage(enc: (BigInteger) -> BigInteger): Double {
        val said1 = IntArray(2); val games = IntArray(2)
        repeat(10_000) {
            val b = rnd.nextInt(2)
            val challenge = enc(if (b == 0) m0 else m1)
            val guess1 = k.encrypt(m1) == challenge          // the adversary's whole strategy
            games[b]++; if (guess1) said1[b]++
        }
        return Math.abs(said1[1].toDouble() / games[1] - said1[0].toDouble() / games[0])
    }
    println("IND-CPA advantage, textbook RSA: %.3f".format(advantage { k.encrypt(it) }))
    println("IND-CPA advantage, randomised padding: %.3f".format(advantage { k.encrypt(pad(it)) }))

    // The real thing: a 2048-bit key with OAEP padding, from the JDK.
    val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    val oaep = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
    oaep.init(Cipher.ENCRYPT_MODE, kp.public)
    val c1 = oaep.doFinal("yes".toByteArray()); val c2 = oaep.doFinal("yes".toByteArray())
    oaep.init(Cipher.DECRYPT_MODE, kp.private)
    println("JDK RSA-OAEP: ${c1.size}-byte ciphertexts, same message twice differ: ${!c1.contentEquals(c2)}, decrypts to \"${String(oaep.doFinal(c1))}\"")
}
