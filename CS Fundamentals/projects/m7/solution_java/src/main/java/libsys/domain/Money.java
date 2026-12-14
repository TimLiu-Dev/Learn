package libsys.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/** An amount of money in whole cents. Never a double: 4.35 is 435 cents, exactly. */
public record Money(long cents) implements Comparable<Money> {

    public static final Money ZERO = new Money(0);
    private static final Pattern AMOUNT = Pattern.compile("\\d+(\\.\\d{1,2})?");

    public static Money ofCents(long cents) {
        return new Money(cents);
    }

    /** Parses "12", "12.5" or "12.50" exactly; anything else (signs, 3 decimals, commas) is empty. */
    public static Optional<Money> parse(String text) {
        if (!AMOUNT.matcher(text).matches()) {
            return Optional.empty();
        }
        int dot = text.indexOf('.');
        if (dot < 0) {
            return Optional.of(new Money(Long.parseLong(text) * 100));
        }
        String fraction = (text.substring(dot + 1) + "0").substring(0, 2);
        return Optional.of(new Money(Long.parseLong(text.substring(0, dot)) * 100 + Long.parseLong(fraction)));
    }

    public Money plus(Money other) {
        return new Money(Math.addExact(cents, other.cents));
    }

    public Money minus(Money other) {
        return new Money(Math.subtractExact(cents, other.cents));
    }

    public Money times(long factor) {
        return new Money(Math.multiplyExact(cents, factor));
    }

    public Money negate() {
        return new Money(-cents);
    }

    public Money min(Money other) {
        return cents <= other.cents ? this : other;
    }

    public boolean isPositive() {
        return cents > 0;
    }

    public boolean isGreaterThan(Money other) {
        return cents > other.cents;
    }

    @Override
    public int compareTo(Money other) {
        return Long.compare(cents, other.cents);
    }

    /** "12.34", "-0.05": the format every report uses. */
    @Override
    public String toString() {
        long abs = Math.abs(cents);
        return (cents < 0 ? "-" : "") + abs / 100 + "." + (abs % 100 < 10 ? "0" : "") + abs % 100;
    }
}
