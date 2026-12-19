import java.util.Arrays;

// sb.c ported: a char[] with a '\0' after the text, grown by doubling.
public class Sb {
    static class CStringBuilder {
        private final boolean seededBug;
        char[] buf = new char[8];
        int len = 0;

        CStringBuilder(boolean seededBug) { this.seededBug = seededBug; }

        void append(String t) {
            int n = t.length();
            boolean tooSmall = seededBug ? len + n > buf.length : len + n + 1 > buf.length;
            if (tooSmall) {
                int cap = buf.length;
                while (len + n + 1 > cap) cap *= 2;
                buf = Arrays.copyOf(buf, cap);          // realloc: copy, and the old array becomes garbage
            }
            t.getChars(0, n, buf, len);
            len += n;
            buf[len] = '\0';                            // the seeded bug overflows here
        }

        @Override public String toString() { return new String(buf, 0, len); }
    }

    static int checks = 0;

    static void check(boolean cond) {
        if (!cond) throw new IllegalStateException("check " + (checks + 1) + " failed");
        checks++;
    }

    public static void main(String[] args) {
        var s = new CStringBuilder(false);
        check(s.toString().equals(""));
        s.append("12345678");                           // exactly fills 8: needs a grow for the terminator
        check(s.len == 8 && s.toString().equals("12345678"));
        s.append("");
        check(s.len == 8);
        for (int i = 0; i < 100; i++) s.append("ab");
        check(s.len == 208 && s.buf.length >= 209 && s.buf[208] == '\0');
        check(s.toString().startsWith("12345678abab"));
        System.out.println("all " + checks + " checks passed");

        try {
            new CStringBuilder(true).append("12345678");
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("seeded bug: " + e);
        }
    }
}
