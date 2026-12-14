package libsys.adapters;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The same characterisation tests the legacy CsvUtil had: the new parser had to pass them first. */
class LegacyCsvTest {

    @Test
    void quotedFieldsKeepTheirCommas() {
        assertEquals(List.of("2025-01-03", "JOIN", "M001", "Lovelace, Ada", "STANDARD"),
                LegacyCsv.fields("2025-01-03,JOIN,M001,\"Lovelace, Ada\",STANDARD"));
    }

    @Test
    void doubledQuotesInsideQuotesAreOneQuote() {
        assertEquals(List.of("Jo \"JJ\" Brown"), LegacyCsv.fields("\"Jo \"\"JJ\"\" Brown\""));
    }

    @Test
    void everyFieldIsTrimmedEvenInsideQuotes() {
        assertEquals(List.of("a", "b", "c"), LegacyCsv.fields(" a ,\" b \", c"));
    }

    @Test
    void anUnclosedQuoteSwallowsTheRestOfTheLine() {
        assertEquals(List.of("x", "Unclosed, quote"), LegacyCsv.fields("x,\"Unclosed, quote"));
    }
}
