import java.util.*;
import java.util.function.Supplier;
import java.util.stream.*;

public class Joins {
    record Member(int id, String name) {}
    record Loan(int id, int memberId) {}

    // Every algorithm reports the same thing: how many pairs matched, and a checksum of which pairs.
    static class Result {
        int rows; long sum;
        void emit(Member m, Loan l) { rows++; sum += l.id() * 31L + m.id(); }
        public String toString() { return String.format("%,7d rows  checksum %d", rows, sum); }
    }

    // 1. Nested loop: compare every pair. Works for ANY join condition.
    static Result nestedLoop(List<Member> members, List<Loan> loans) {
        Result r = new Result();
        for (Member m : members) for (Loan l : loans) if (m.id() == l.memberId()) r.emit(m, l);
        return r;
    }

    // 2a. Index nested loop, hash index: the index on loans.member_id already exists.
    static Result indexNestedLoopHash(List<Member> members, Map<Integer, List<Loan>> index) {
        Result r = new Result();
        for (Member m : members) for (Loan l : index.getOrDefault(m.id(), List.of())) r.emit(m, l);
        return r;
    }

    // 2b. Index nested loop, sorted index (think B-tree leaf level): binary search, then walk right.
    static Result indexNestedLoopSorted(List<Member> members, List<Loan> sorted) {
        Result r = new Result();
        for (Member m : members) {
            int lo = 0, hi = sorted.size();                 // first position with memberId >= m.id
            while (lo < hi) { int mid = (lo + hi) >>> 1; if (sorted.get(mid).memberId() < m.id()) lo = mid + 1; else hi = mid; }
            while (lo < sorted.size() && sorted.get(lo).memberId() == m.id()) r.emit(m, sorted.get(lo++));
        }
        return r;
    }

    // 3. Hash join: BUILD a hash table on the smaller input, then PROBE it with each row of the other.
    static Result hashJoin(List<Member> members, List<Loan> loans) {
        Result r = new Result();
        Map<Integer, List<Member>> table = new HashMap<>();
        for (Member m : members) table.computeIfAbsent(m.id(), k -> new ArrayList<>()).add(m);   // build
        for (Loan l : loans) {                                                                   // probe
            List<Member> hits = table.get(l.memberId());
            if (hits != null) for (Member m : hits) r.emit(m, l);
        }
        return r;
    }

    // 4. Sort-merge join: sort both inputs on the key, then walk them together like merge sort.
    static Result sortMerge(List<Member> members, List<Loan> loans, boolean presorted) {
        Result r = new Result();
        List<Member> ms = presorted ? members : members.stream().sorted(Comparator.comparingInt(Member::id)).toList();
        List<Loan> ls = presorted ? loans : loans.stream().sorted(Comparator.comparingInt(Loan::memberId)).toList();
        int i = 0, j = 0;
        while (i < ms.size() && j < ls.size()) {
            int a = ms.get(i).id(), b = ls.get(j).memberId();
            if (a < b) i++;
            else if (a > b) j++;
            else {                                          // equal keys: emit the whole group on each side
                int jStart = j;
                while (i < ms.size() && ms.get(i).id() == a) {
                    j = jStart;
                    while (j < ls.size() && ls.get(j).memberId() == a) r.emit(ms.get(i), ls.get(j++));
                    i++;
                }
            }
        }
        return r;
    }

    static void time(String label, Supplier<Result> block) {
        for (int w = 0; w < 3; w++) block.get();            // warm-up: let the JIT compile it
        double[] us = new double[5]; Result first = null;
        for (int k = 0; k < 5; k++) {
            long t0 = System.nanoTime(); Result r = block.get(); us[k] = (System.nanoTime() - t0) / 1e3;
            if (first == null) first = r;
        }
        Arrays.sort(us);                                    // median of 5, in microseconds
        System.out.println(String.format("%-26s %s  %,11.1f µs", label, first, us[2]));
    }

    public static void main(String[] args) {
        Random rnd = new Random(42);
        List<Member> members = new ArrayList<>(IntStream.range(0, 2_000).mapToObj(i -> new Member(i, "m" + i)).toList());
        Collections.shuffle(members, rnd);
        List<Loan> loans = IntStream.range(0, 200_000).mapToObj(i -> new Loan(i, rnd.nextInt(2_600))).toList();
        Map<Integer, List<Loan>> hashIndex = loans.stream().collect(Collectors.groupingBy(Loan::memberId));  // "CREATE INDEX"
        List<Loan> sortedIndex = loans.stream().sorted(Comparator.comparingInt(Loan::memberId)).toList();
        List<Member> membersSorted = members.stream().sorted(Comparator.comparingInt(Member::id)).toList();

        System.out.println("A. every member (2,000) joined to loans (200,000)");
        time("nested loop", () -> nestedLoop(members, loans));
        time("index NL, hash index", () -> indexNestedLoopHash(members, hashIndex));
        time("index NL, sorted index", () -> indexNestedLoopSorted(members, sortedIndex));
        time("hash join (build members)", () -> hashJoin(members, loans));
        time("sort-merge (sorts both)", () -> sortMerge(members, loans, false));
        time("sort-merge (presorted)", () -> sortMerge(membersSorted, sortedIndex, true));

        List<Member> five = members.subList(0, 5);
        System.out.println("B. five members (a WHERE kept 5) joined to loans");
        time("nested loop", () -> nestedLoop(five, loans));
        time("index NL, hash index", () -> indexNestedLoopHash(five, hashIndex));
        time("index NL, sorted index", () -> indexNestedLoopSorted(five, sortedIndex));
        time("hash join (build members)", () -> hashJoin(five, loans));
        time("sort-merge (sorts both)", () -> sortMerge(five, loans, false));
    }
}
