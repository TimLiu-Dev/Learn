import java.math.BigInteger

data class Key(val n: BigInteger, val d: BigInteger)

fun keyFrom(p: BigInteger, q: BigInteger, e: BigInteger): Key = TODO("n = pq, d = e^-1 mod (p-1)(q-1)")

fun encrypt(m: BigInteger, e: BigInteger, n: BigInteger): BigInteger = TODO("m^e mod n")

fun decrypt(c: BigInteger, d: BigInteger, n: BigInteger): BigInteger = TODO("c^d mod n")

fun forge(c: BigInteger, k: BigInteger, e: BigInteger, n: BigInteger): BigInteger = TODO("a ciphertext of k*m, from c alone")
