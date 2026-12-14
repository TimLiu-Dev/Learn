package ledger;

import java.util.List;
import java.util.Map;

/** The values the ledger works with. Money is always a {@code long} count of minor units (cents). */
final class Model {
    private Model() {}

    static final long MAX_AMOUNT = 1_000_000_000_000_000L;    // 10^15 minor units

    record Account(long id, String owner, String currency, long balance) {}

    record NewAccount(String owner, String currency, long openingBalance) {}

    record Transfer(long id, long from, long to, long amount, String currency, String memo) {}

    /** What a client asked for. Two requests are "the same" when their fingerprints are equal. */
    record TransferRequest(long from, long to, long amount, String memo) {
        String fingerprint() {
            // Parsed values, not raw bytes: whitespace and key order don't change the meaning.
            return from + "|" + to + "|" + amount + "|" + (memo == null ? "" : "m:" + memo);
        }
    }

    record Page(List<Transfer> items, String next) {}

    record Audit(Map<String, Long> totals, long transfers) {}

    record Health(String status, int schemaVersion, List<String> migrations) {}

    /** Every way a transfer can end. The HTTP layer maps each one to a status code. */
    sealed interface TransferResult {
        record Done(Transfer transfer, boolean replayed) implements TransferResult {}
        record InsufficientFunds(long balance) implements TransferResult {}
        record UnknownAccount(String field, long id) implements TransferResult {}
        record CurrencyMismatch(String fromCurrency, String toCurrency) implements TransferResult {}
        record KeyReused() implements TransferResult {}
    }
}
