package libsys.application;

import java.util.HashMap;
import java.util.Map;

/**
 * Counts borrows, returns and renewals per member as lines are accepted, so the report is one
 * pass over the members instead of members x history (the legacy's O(n^2), seconds -> minutes).
 *
 * It keeps the legacy's quirk on purpose: counts come from a naive split(",") of the RAW line,
 * untrimmed and case-sensitive, so " BORROW" or "borrow" lines are processed but never counted.
 */
final class ActivityLog {

    record Counts(int borrows, int returns, int renewals) {}

    private final Map<String, int[]> byMember = new HashMap<>();

    void accepted(String rawLine) {
        String[] p = rawLine.split(",");
        if (p.length <= 2) {
            return;
        }
        int slot = switch (p[1]) {
            case "BORROW" -> 0;
            case "RETURN" -> 1;
            case "RENEW" -> 2;
            default -> -1;
        };
        if (slot >= 0) {
            byMember.computeIfAbsent(p[2], k -> new int[3])[slot]++;
        }
    }

    Counts of(String memberId) {
        int[] c = byMember.getOrDefault(memberId, new int[3]);
        return new Counts(c[0], c[1], c[2]);
    }
}
