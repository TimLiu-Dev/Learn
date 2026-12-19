// Three amortised analyses, each checked by counting the real work.
public class Amortized {
    // Binary counter: an increment flips the trailing 1s to 0, then one 0 to 1.
    static int increment(int[] bits) {
        int i = 0;
        while (bits[i] == 1) { bits[i] = 0; i++; }
        bits[i] = 1;
        return i + 1;                                    // bits flipped: the actual cost
    }

    // A growable array that counts element copies. It doubles when full,
    // and halves when it's down to 1/shrinkAt of its capacity.
    static class Table {
        final int shrinkAt;
        int cap = 1, size = 0;
        long copies = 0;
        Table(int shrinkAt) { this.shrinkAt = shrinkAt; }
        void resize(int newCap) { copies += size; cap = newCap; }
        void push() { if (size == cap) resize(2 * cap); size++; }
        void pop() { size--; if (cap > 1 && size <= cap / shrinkAt) resize(cap / 2); }
    }

    public static void main(String[] args) {
        System.out.println("binary counter: amortised cost = actual flips + change in potential (number of 1 bits)");
        int[] bits = new int[64];
        int phi = 0;
        for (int k = 1; k <= 8; k++) {
            int flips = increment(bits);
            int newPhi = 0;
            for (int b : bits) newPhi += b;
            String low4 = "" + bits[3] + bits[2] + bits[1] + bits[0];
            System.out.println(String.format("  %4s  flips %d  potential %d  amortised %d", low4, flips, newPhi, flips + newPhi - phi));
            phi = newPhi;
        }
        int[] counter = new int[64];
        int n = 1_000_000;
        long total = 0;
        for (int k = 0; k < n; k++) total += increment(counter);
        System.out.println("  " + n + " increments: " + total + " flips, under 2n = " + 2L * n);

        System.out.println("doubling array, accounting method: each append pays 3 into a bank");
        Table t = new Table(4);
        long bank = 0, lowest = Long.MAX_VALUE;
        for (int k = 0; k < n; k++) {
            long before = t.copies;
            t.push();
            bank += 3 - 1 - (t.copies - before);         // deposit 3, pay 1 for the write and 1 per copy
            lowest = Math.min(lowest, bank);
        }
        System.out.println("  " + n + " appends: " + t.copies + " copies, lowest bank balance " + lowest);

        System.out.println("shrinking: 10000 pop/push pairs starting at size 1025, capacity 2048");
        for (int shrinkAt : new int[] {2, 4}) {
            Table s = new Table(shrinkAt);
            for (int k = 0; k < 1025; k++) s.push();
            long start = s.copies;
            for (int k = 0; k < 10_000; k++) { s.pop(); s.push(); }
            System.out.println("  halve at 1/" + shrinkAt + " full: " + (s.copies - start) + " copies");
        }
    }
}
