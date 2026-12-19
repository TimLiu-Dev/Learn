import java.math.BigInteger;

public class Malleable {
    public static void main(String[] args) {
        BigInteger n = BigInteger.valueOf(3233), e = BigInteger.valueOf(17), d = BigInteger.valueOf(2753);   // 61 * 53
        BigInteger c = BigInteger.valueOf(65).modPow(e, n);                     // textbook RSA: c = m^e mod n
        BigInteger tampered = c.multiply(BigInteger.TWO.modPow(e, n)).mod(n);  // the attacker never sees m or d
        System.out.println(tampered.modPow(d, n));
    }
}
