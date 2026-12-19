import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.*;
import java.util.function.UnaryOperator;
import javax.crypto.Cipher;
import static java.math.BigInteger.ONE;

public class Rsa {
    // TOY RSA: tiny keys and no padding. For learning only. Never use it for real.
    static class ToyRsa {
        final BigInteger n, e;
        private final BigInteger d;
        ToyRsa(int bits, BigInteger e, Random rnd) {
            BigInteger p, q;
            do p = BigInteger.probablePrime(bits / 2, rnd); while (!p.subtract(ONE).gcd(e).equals(ONE));
            do q = BigInteger.probablePrime(bits / 2, rnd); while (q.equals(p) || !q.subtract(ONE).gcd(e).equals(ONE));
            this.e = e; n = p.multiply(q);
            d = e.modInverse(p.subtract(ONE).multiply(q.subtract(ONE)));   // Part 1's inverse, via the JDK
        }
        BigInteger encrypt(BigInteger m) { return m.modPow(e, n); }       // "textbook": deterministic
        BigInteger decrypt(BigInteger c) { return c.modPow(d, n); }
    }

    static BigInteger num(String s) { return new BigInteger(1, s.getBytes()); }
    static String str(BigInteger m) {
        byte[] b = m.toByteArray();
        int i = 0; while (i < b.length && b[i] == 0) i++;
        return new String(Arrays.copyOfRange(b, i, b.length));
    }

    static BigInteger cubeRoot(BigInteger x) {               // largest r with r^3 <= x, by binary search
        BigInteger lo = BigInteger.ZERO, hi = ONE.shiftLeft(x.bitLength() / 3 + 1);
        while (lo.compareTo(hi) < 0) {
            BigInteger mid = lo.add(hi).add(ONE).shiftRight(1);
            if (mid.pow(3).compareTo(x) <= 0) lo = mid; else hi = mid.subtract(ONE);
        }
        return lo;
    }

    public static void main(String[] args) throws Exception {
        Random rnd = new Random(41);
        BigInteger e = BigInteger.valueOf(65537);
        ToyRsa key = new ToyRsa(64, e, rnd);
        BigInteger m = num("hi"), c = key.encrypt(m);
        System.out.println("toy key: n = " + key.n + " (" + key.n.bitLength() + " bits), e = " + e);
        System.out.println("encrypt \"hi\" = " + m + " -> " + c + " -> decrypt -> \"" + str(key.decrypt(c)) + "\"");

        // Attack 1: deterministic. Anyone can encrypt the guesses and compare.
        BigInteger vote = key.encrypt(num("yes"));
        String guess = "";
        for (String g : List.of("yes", "no")) if (key.encrypt(num(g)).equals(vote)) { guess = g; break; }
        System.out.println("attack 1, guess and compare: the vote was \"" + guess + "\"");

        // Attack 2: malleable. Multiply the ciphertext by 2^e and the plaintext doubles.
        BigInteger salary = key.encrypt(BigInteger.valueOf(1000));
        BigInteger forged = salary.multiply(BigInteger.TWO.modPow(e, key.n)).mod(key.n);
        System.out.println("attack 2, multiply by 2^e: 1000 decrypts as " + key.decrypt(forged));

        // Attack 3: e = 3 and a short message. m^3 < n, so "mod n" never wrapped.
        ToyRsa key3 = new ToyRsa(512, BigInteger.valueOf(3), rnd);
        BigInteger c3 = key3.encrypt(num("attack at dawn"));
        System.out.println("attack 3, e = 3: integer cube root of the ciphertext = \"" + str(cubeRoot(c3)) + "\"");

        // The IND-CPA game: the adversary picks m0, m1, gets Enc(m_b) and guesses b.
        ToyRsa k = new ToyRsa(256, e, rnd);
        BigInteger m0 = num("yes"), m1 = num("no");
        UnaryOperator<BigInteger> pad = x -> new BigInteger(64, rnd).shiftLeft(64).add(x);   // toy random padding
        System.out.println(String.format("IND-CPA advantage, textbook RSA: %.3f", advantage(k, m0, m1, rnd, k::encrypt)));
        System.out.println(String.format("IND-CPA advantage, randomised padding: %.3f", advantage(k, m0, m1, rnd, x -> k.encrypt(pad.apply(x)))));

        // The real thing: a 2048-bit key with OAEP padding, from the JDK.
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair kp = gen.generateKeyPair();
        Cipher oaep = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        oaep.init(Cipher.ENCRYPT_MODE, kp.getPublic());
        byte[] c1 = oaep.doFinal("yes".getBytes()), c2 = oaep.doFinal("yes".getBytes());
        oaep.init(Cipher.DECRYPT_MODE, kp.getPrivate());
        System.out.println("JDK RSA-OAEP: " + c1.length + "-byte ciphertexts, same message twice differ: " + !Arrays.equals(c1, c2)
            + ", decrypts to \"" + new String(oaep.doFinal(c1)) + "\"");
    }

    static double advantage(ToyRsa k, BigInteger m0, BigInteger m1, Random rnd, UnaryOperator<BigInteger> enc) {
        int[] said1 = new int[2], games = new int[2];
        for (int i = 0; i < 10_000; i++) {
            int b = rnd.nextInt(2);
            BigInteger challenge = enc.apply(b == 0 ? m0 : m1);
            boolean guess1 = k.encrypt(m1).equals(challenge);   // the adversary's whole strategy
            games[b]++; if (guess1) said1[b]++;
        }
        return Math.abs((double) said1[1] / games[1] - (double) said1[0] / games[0]);
    }
}
