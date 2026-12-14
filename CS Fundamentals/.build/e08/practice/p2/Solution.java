import java.util.*;

public class Practice {
    sealed interface Slot<K, V> permits Leaf, Collision, Branch {}
    record Leaf<K, V>(int hash, K key, V value) implements Slot<K, V> {}
    record Collision<K, V>(int hash, List<Map.Entry<K, V>> entries) implements Slot<K, V> {}
    record Branch<K, V>(int bitmap, Slot<K, V>[] slots) implements Slot<K, V> {}

    static int index(int hash, int shift) { return (hash >>> shift) & 31; }

    static <K, V> V get(Branch<K, V> root, K key) {
        int h = key.hashCode(), shift = 0;
        Branch<K, V> node = root;
        while (true) {
            int bit = 1 << index(h, shift);
            if ((node.bitmap() & bit) == 0) return null;                          // nothing stored there
            Slot<K, V> s = node.slots()[Integer.bitCount(node.bitmap() & (bit - 1))];
            if (s instanceof Leaf<K, V> l) return l.key().equals(key) ? l.value() : null;
            if (s instanceof Collision<K, V> c) {
                for (Map.Entry<K, V> e : c.entries()) if (e.getKey().equals(key)) return e.getValue();
                return null;
            }
            node = (Branch<K, V>) s;                                               // next 5 bits, one level down
            shift += 5;
        }
    }

    // ---- given: persistent put (path copying) ----
    @SuppressWarnings("unchecked")
    static <K, V> Slot<K, V>[] slots(Slot<?, ?>... s) { return (Slot<K, V>[]) s; }

    static int hashOf(Slot<?, ?> s) {
        if (s instanceof Leaf<?, ?> l) return l.hash();
        if (s instanceof Collision<?, ?> c) return c.hash();
        throw new IllegalStateException();
    }

    static <K, V> Branch<K, V> split(Slot<K, V> a, Leaf<K, V> b, int shift) {
        int ia = index(hashOf(a), shift), ib = index(b.hash(), shift);
        if (ia == ib) return new Branch<>(1 << ia, slots(split(a, b, shift + 5)));
        return new Branch<>((1 << ia) | (1 << ib), ia < ib ? slots(a, b) : slots(b, a));
    }

    static <K, V> Branch<K, V> put(Branch<K, V> node, K key, V value) { return put(node, key, value, 0, key.hashCode()); }
    static <K, V> Branch<K, V> put(Branch<K, V> node, K key, V value, int shift, int h) {
        int bit = 1 << index(h, shift), pos = Integer.bitCount(node.bitmap() & (bit - 1));
        Slot<K, V>[] old = node.slots();
        if ((node.bitmap() & bit) == 0) {
            Slot<K, V>[] grown = Arrays.copyOf(old, old.length + 1);
            System.arraycopy(old, pos, grown, pos + 1, old.length - pos);
            grown[pos] = new Leaf<>(h, key, value);
            return new Branch<>(node.bitmap() | bit, grown);
        }
        Slot<K, V> s = old[pos], updated;
        if (s instanceof Leaf<K, V> l) {
            if (l.key().equals(key)) updated = new Leaf<>(h, key, value);
            else if (l.hash() == h) updated = new Collision<>(h, List.of(Map.entry(l.key(), l.value()), Map.entry(key, value)));
            else updated = split(l, new Leaf<>(h, key, value), shift + 5);
        } else if (s instanceof Collision<K, V> c) {
            if (c.hash() == h) {
                List<Map.Entry<K, V>> es = new ArrayList<>();
                for (Map.Entry<K, V> e : c.entries()) if (!e.getKey().equals(key)) es.add(e);
                es.add(Map.entry(key, value));
                updated = new Collision<>(h, List.copyOf(es));
            } else updated = split(c, new Leaf<>(h, key, value), shift + 5);
        } else {
            updated = put((Branch<K, V>) s, key, value, shift + 5, h);
        }
        Slot<K, V>[] copy = old.clone();
        copy[pos] = updated;
        return new Branch<>(node.bitmap(), copy);
    }

    static <K, V> Branch<K, V> empty() { return new Branch<>(0, slots()); }

    // CHECKS
    static <K, V> Branch<K, V> build(List<K> keys, java.util.function.Function<K, V> value) {
        Branch<K, V> m = empty();
        for (K k : keys) m = put(m, k, value.apply(k));
        return m;
    }

    public static void main(String[] args) {
        Branch<Integer, String> sparse = build(List.of(7, 1, 5, 4), k -> "v" + k);
        check("finds keys in a sparse root", "v5 v7 v1", () -> get(sparse, 5) + " " + get(sparse, 7) + " " + get(sparse, 1));
        check("a zero bit means the key is absent", null, () -> get(sparse, 3));
        check("same slot but another key is a miss", null, () -> get(build(List.of(1), k -> "one"), 33));
        check("walks down through branches", "0 999 1999 null", () -> {
            List<String> keys = new ArrayList<>();
            for (int i = 0; i < 2000; i++) keys.add("k" + i);
            Branch<String, Integer> m = build(keys, k -> Integer.parseInt(k.substring(1)));
            return get(m, "k0") + " " + get(m, "k999") + " " + get(m, "k1999") + " " + get(m, "k2000");
        });
        check("equal hashes still find the right key", "1 2", () -> {
            Branch<String, Integer> m = put(put(Practice.<String, Integer>empty(), "Aa", 1), "BB", 2);
            return get(m, "Aa") + " " + get(m, "BB");
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
