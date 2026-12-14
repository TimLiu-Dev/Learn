import java.util.*;

// A HAMT-lite: a 32-way trie on the key's hash, 5 bits per level, with path copying.
public class Hamt {
    sealed interface Slot<K, V> permits Leaf, Collision, Branch {}
    record Leaf<K, V>(int hash, K key, V value) implements Slot<K, V> {}
    record Collision<K, V>(int hash, List<Map.Entry<K, V>> entries) implements Slot<K, V> {}   // same full hash
    record Branch<K, V>(int bitmap, Slot<K, V>[] slots) implements Slot<K, V> {}               // only the used slots

    static int index(int hash, int shift) { return (hash >>> shift) & 31; }                    // the next 5 bits: 0..31
    static int position(int bitmap, int bit) { return Integer.bitCount(bitmap & (bit - 1)); }   // ones below the bit

    static <K, V> V get(Branch<K, V> root, K key) {
        int h = key.hashCode(), shift = 0;
        Branch<K, V> node = root;
        while (true) {
            int bit = 1 << index(h, shift);
            if ((node.bitmap() & bit) == 0) return null;                                       // empty slot: a miss
            switch (node.slots()[position(node.bitmap(), bit)]) {
                case Leaf<K, V> l -> { return l.key().equals(key) ? l.value() : null; }
                case Collision<K, V> c -> {
                    for (Map.Entry<K, V> e : c.entries()) if (e.getKey().equals(key)) return e.getValue();
                    return null;
                }
                case Branch<K, V> b -> { node = b; shift += 5; }
            }
        }
    }

    static int hashOf(Slot<?, ?> s) {
        return switch (s) { case Leaf<?, ?> l -> l.hash(); case Collision<?, ?> c -> c.hash(); case Branch<?, ?> b -> throw new IllegalStateException(); };
    }

    @SuppressWarnings("unchecked")
    static <K, V> Slot<K, V>[] slots(Slot<?, ?>... s) { return (Slot<K, V>[]) s; }

    // Two slots whose hashes differ: build branches until their 5-bit chunks part ways.
    static <K, V> Branch<K, V> split(Slot<K, V> a, Leaf<K, V> b, int shift) {
        int ia = index(hashOf(a), shift), ib = index(b.hash(), shift);
        if (ia == ib) return new Branch<>(1 << ia, slots(split(a, b, shift + 5)));
        return new Branch<>((1 << ia) | (1 << ib), ia < ib ? slots(a, b) : slots(b, a));
    }

    // Returns a NEW branch. Only the branches on the path are copied; every other slot is shared.
    static <K, V> Branch<K, V> put(Branch<K, V> node, K key, V value) { return put(node, key, value, 0, key.hashCode()); }
    static <K, V> Branch<K, V> put(Branch<K, V> node, K key, V value, int shift, int h) {
        int bit = 1 << index(h, shift), pos = position(node.bitmap(), bit);
        Slot<K, V>[] old = node.slots();
        if ((node.bitmap() & bit) == 0) {                                                       // free slot: insert a leaf
            Slot<K, V>[] grown = Arrays.copyOf(old, old.length + 1);
            System.arraycopy(old, pos, grown, pos + 1, old.length - pos);
            grown[pos] = new Leaf<>(h, key, value);
            return new Branch<>(node.bitmap() | bit, grown);
        }
        Slot<K, V> updated = switch (old[pos]) {
            case Leaf<K, V> l when l.key().equals(key) -> new Leaf<>(h, key, value);            // replace the value
            case Leaf<K, V> l when l.hash() == h ->                                             // equal hashes, different keys
                new Collision<>(h, List.of(Map.entry(l.key(), l.value()), Map.entry(key, value)));
            case Leaf<K, V> l -> split(l, new Leaf<>(h, key, value), shift + 5);
            case Collision<K, V> c when c.hash() == h -> {
                List<Map.Entry<K, V>> es = new ArrayList<>();
                for (Map.Entry<K, V> e : c.entries()) if (!e.getKey().equals(key)) es.add(e);
                es.add(Map.entry(key, value));
                yield new Collision<>(h, List.copyOf(es));
            }
            case Collision<K, V> c -> split(c, new Leaf<>(h, key, value), shift + 5);
            case Branch<K, V> b -> put(b, key, value, shift + 5, h);
        };
        Slot<K, V>[] copy = old.clone();
        copy[pos] = updated;
        return new Branch<>(node.bitmap(), copy);
    }

    static <K, V> Branch<K, V> empty() { return new Branch<>(0, slots()); }

    static Set<Object> branches(Slot<?, ?> s, Set<Object> into) {
        if (s instanceof Branch<?, ?> b) { into.add(b); for (Slot<?, ?> c : b.slots()) branches(c, into); }
        return into;
    }
    static Set<Object> branches(Slot<?, ?> s) { return branches(s, Collections.newSetFromMap(new IdentityHashMap<>())); }
    static int maxDepth(Slot<?, ?> s) {
        if (!(s instanceof Branch<?, ?> b)) return 0;
        int d = 0;
        for (Slot<?, ?> c : b.slots()) d = Math.max(d, maxDepth(c));
        return 1 + d;
    }

    public static void main(String[] args) {
        // 1. The bitmap: Integer keys hash to themselves, so 1, 4, 5 and 7 land in root slots 1, 4, 5, 7.
        Branch<Integer, String> small = empty();
        for (int k : new int[] {7, 1, 5, 4}) small = put(small, k, "v" + k);
        System.out.println("root bitmap " + Integer.toBinaryString(small.bitmap()) + ", array size " + small.slots().length);
        for (int k : new int[] {1, 4, 5, 7}) System.out.println("  key " + k + ": bit " + k + " -> array position " + position(small.bitmap(), 1 << k));

        // 2. Equal hashes: "Aa" and "BB" both hash to 2112.
        Branch<String, Integer> c = put(put(Hamt.<String, Integer>empty(), "Aa", 1), "BB", 2);
        System.out.println("\"Aa\".hashCode()=" + "Aa".hashCode() + " \"BB\".hashCode()=" + "BB".hashCode() + " -> Aa=" + get(c, "Aa") + " BB=" + get(c, "BB"));

        // 3. A million keys, then one more: how much is copied?
        Branch<String, Integer> v1 = empty();
        for (int i = 0; i < 1_000_000; i++) v1 = put(v1, "k" + i, i);
        Branch<String, Integer> v2 = put(v1, "new", -1);
        Set<Object> old = branches(v1), fresh = branches(v2);
        long shared = fresh.stream().filter(old::contains).count();
        System.out.println("1,000,000 keys: " + old.size() + " branches, max depth " + maxDepth(v1));
        System.out.println("one put copied " + (fresh.size() - shared) + " branches and shares " + shared);
        System.out.println("v1[\"new\"]=" + get(v1, "new") + "  v2[\"new\"]=" + get(v2, "new") + "  v2[\"k42\"]=" + get(v2, "k42"));
    }
}
