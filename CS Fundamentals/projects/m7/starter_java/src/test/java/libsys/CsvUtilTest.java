package libsys;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/**
 * Characterisation tests: they pin what CsvUtil.parseLine does TODAY, quirks included.
 * The class comment says "RFC 4180"; these tests say what is actually true. If you replace
 * the parser, these must still pass (or you change them on purpose, in their own commit).
 */
class CsvUtilTest {

    @Test
    void quotedFieldsKeepTheirCommas() {
        assertArrayEquals(new String[] {"2025-01-03", "JOIN", "M001", "Lovelace, Ada", "STANDARD"},
                CsvUtil.parseLine("2025-01-03,JOIN,M001,\"Lovelace, Ada\",STANDARD"));
    }

    @Test
    void everyFieldIsTrimmedEvenInsideQuotes() {
        assertArrayEquals(new String[] {"a", "b", "c"}, CsvUtil.parseLine(" a ,\" b \", c"));
    }

    @Test
    void anUnclosedQuoteSwallowsTheRestOfTheLine() {
        // RFC 4180 would call this an error; the legacy just keeps going.
        assertArrayEquals(new String[] {"x", "Unclosed, quote"}, CsvUtil.parseLine("x,\"Unclosed, quote"));
    }
}
