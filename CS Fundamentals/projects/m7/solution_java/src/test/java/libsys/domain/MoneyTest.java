package libsys.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyTest {

    @ParameterizedTest(name = "\"{0}\" is {1} cents")
    @CsvSource({"4.35, 435", "0.29, 29", "1.15, 115", "16.10, 1610", "0.07, 7", "1.5, 150", "7, 700", "0.00, 0"})
    void parsesDecimalAmountsExactly(String text, long cents) {
        // The legacy bug: (long) (Double.parseDouble("4.35") * 100) == 434.
        assertEquals(Optional.of(Money.ofCents(cents)), Money.parse(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-5", "1.234", "abc", "$3", "1,50", "", ".5", "5."})
    void rejectsAnythingButDigitsAndUpToTwoDecimals(String text) {
        assertTrue(Money.parse(text).isEmpty(), text);
    }

    @ParameterizedTest(name = "{0} cents prints as {1}")
    @CsvSource({"1234, 12.34", "5, 0.05", "-5, -0.05", "-120, -1.20", "0, 0.00", "100, 1.00"})
    void formatsLikeTheReports(long cents, String text) {
        assertEquals(text, Money.ofCents(cents).toString());
    }
}
