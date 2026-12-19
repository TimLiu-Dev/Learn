import java.math.BigInteger

data class Key(val n: BigInteger, val d: BigInteger)

fun keyFrom(p: BigInteger, q: BigInteger, e: BigInteger): Key {
    val phi = (p - BigInteger.ONE) * (q - BigInteger.ONE)
    return Key(p * q, e.modInverse(p * q))                     // wrong: inverse mod n, not mod (p-1)(q-1)
}

fun encrypt(m: BigInteger, e: BigInteger, n: BigInteger): BigInteger = m.modPow(e, n)

fun decrypt(c: BigInteger, d: BigInteger, n: BigInteger): BigInteger = c.modPow(d, n)

// (k^e)(m^e) = (km)^e: multiplying ciphertexts multiplies plaintexts.
fun forge(c: BigInteger, k: BigInteger, e: BigInteger, n: BigInteger): BigInteger = c * k.modPow(e, n) % n
