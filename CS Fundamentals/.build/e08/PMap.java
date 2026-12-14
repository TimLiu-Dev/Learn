import java.util.*;

// A persistent hash map (HAMT-lite). Every update returns a new PMap; old ones never change.
public final class PMap<K, V> {
    private sealed interface Slot<K, V> permits Leaf, Collision, Branch {}
    private record Leaf<K, V>(int hash, K key, V value) implements Slot<K, V> {}
    private record Collision<K, V>(int hash, List<Map.Entry<K, V>> entries) implements Slot<K, V> {}
    private record Branch<K, V>(int bitmap, Slot<K, V>[] slots) implements Slot<K, V> {}

    private final Branch<K, V> root;
    private final int size;
    private PMap(Branch<K, V> root, int size) { this.root = root; this.size = size; }

    public static <K, V> PMap<K, V> empty() { return new PMap<>(new Branch<>(0, slots()), 0); }
    public int size() { return size; }

    private static int index(int hash, int shift) { return (hash >>> shift) & 31; }
    private static int position(int bitmap, int bit) { return Integer.bitCount(bitmap & (bit - 1)); }
    @SuppressWarnings("unchecked") private static <K, V> Slot<K, V>[] slots(Slot<?, ?>... s) { return (Slot<K, V>[]) s; }

    public V get(K key) {
        int h = key.hashCode(), shift = 0;
        Branch<K, V> node = root;
        while (true) {
            int bit = 1 << index(h, shift);
            if ((node.bitmap() & bit) == 0) return null;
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

    public boolean containsKey(K key) { return get(key) != null; }   // values are never null here

    public PMap<K, V> put(K key, V value) {
        Objects.requireNonNull(value);
        return new PMap<>(put(root, key, value, 0, key.hashCode()), containsKey(key) ? size : size + 1);
    }

    public PMap<K, V> remove(K key) {
        if (!containsKey(key)) return this;                    // nothing to remove: share the whole map
        Branch<K, V> newRoot = (Branch<K, V>) remove(root, key, 0, key.hashCode());   // the root never collapses into a leaf
        return new PMap<>(newRoot != null ? newRoot : new Branch<>(0, slots()), size - 1);
    }

    private static int hashOf(Slot<?, ?> s) {
        return switch (s) { case Leaf<?, ?> l -> l.hash(); case Collision<?, ?> c -> c.hash(); case Branch<?, ?> b -> throw new IllegalStateException(); };
    }

    private Branch<K, V> split(Slot<K, V> a, Leaf<K, V> b, int shift) {
        int ia = index(hashOf(a), shift), ib = index(b.hash(), shift);
        if (ia == ib) return new Branch<>(1 << ia, slots(split(a, b, shift + 5)));
        return new Branch<>((1 << ia) | (1 << ib), ia < ib ? slots(a, b) : slots(b, a));
    }

    private Branch<K, V> put(Branch<K, V> node, K key, V value, int shift, int h) {
        int bit = 1 << index(h, shift), pos = position(node.bitmap(), bit);
        Slot<K, V>[] old = node.slots();
        if ((node.bitmap() & bit) == 0) {
            Slot<K, V>[] grown = Arrays.copyOf(old, old.length + 1);
            System.arraycopy(old, pos, grown, pos + 1, old.length - pos);
            grown[pos] = new Leaf<>(h, key, value);
            return new Branch<>(node.bitmap() | bit, grown);
        }
        Slot<K, V> updated = switch (old[pos]) {
            case Leaf<K, V> l when l.key().equals(key) -> new Leaf<>(h, key, value);
            case Leaf<K, V> l when l.hash() == h -> new Collision<>(h, List.of(Map.entry(l.key(), l.value()), Map.entry(key, value)));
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

    // Returns the new slot for this subtree, or null if it became empty. The key is known to be present.
    private Slot<K, V> remove(Branch<K, V> node, K key, int shift, int h) {
        int bit = 1 << index(h, shift), pos = position(node.bitmap(), bit);
        Slot<K, V>[] old = node.slots();
        Slot<K, V> replacement = switch (old[pos]) {
            case Leaf<K, V> l -> null;
            case Collision<K, V> c -> {
                List<Map.Entry<K, V>> rest = new ArrayList<>();
                for (Map.Entry<K, V> e : c.entries()) if (!e.getKey().equals(key)) rest.add(e);
                yield rest.size() == 1 ? new Leaf<>(h, rest.get(0).getKey(), rest.get(0).getValue()) : new Collision<>(h, List.copyOf(rest));
            }
            case Branch<K, V> b -> remove(b, key, shift + 5, h);
        };
        Slot<K, V>[] slots;
        int bitmap = node.bitmap();
        if (replacement == null) {
            slots = Arrays.copyOf(old, old.length - 1);
            System.arraycopy(old, pos + 1, slots, pos, old.length - pos - 1);
            bitmap &= ~bit;
        } else {
            slots = old.clone();
            slots[pos] = replacement;
        }
        if (slots.length == 0) return null;
        if (shift > 0 && slots.length == 1 && !(slots[0] instanceof Branch)) return slots[0];   // collapse a lone leaf upward
        return new Branch<>(bitmap, slots);
    }

    /** Structural checks: each bitmap matches its array, no empty or single-leaf branches below the root. */
    public void verify() {
        if (walk(root, true) != size) throw new IllegalStateException("size is wrong");
    }
    private int walk(Branch<K, V> b, boolean isRoot) {
        if (Integer.bitCount(b.bitmap()) != b.slots().length) throw new IllegalStateException("bitmap and array disagree");
        if (!isRoot && b.slots().length == 1 && !(b.slots()[0] instanceof Branch)) throw new IllegalStateException("a branch that should have collapsed");
        int n = 0;
        for (Slot<K, V> s : b.slots()) {
            n += switch (s) {
                case Leaf<K, V> l -> 1;
                case Collision<K, V> c -> {
                    if (c.entries().size() < 2) throw new IllegalStateException("tiny collision");
                    for (Map.Entry<K, V> e : c.entries()) if (e.getKey().hashCode() != c.hash()) throw new IllegalStateException("wrong hash");
                    yield c.entries().size();
                }
                case Branch<K, V> br -> walk(br, false);
            };
        }
        return n;
    }

    static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    // Differential test against java.util.HashMap, plus "old versions never change".
    public static void main(String[] args) {
        Random rnd = new Random(2026);
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < 2_000; i++) keys.add("k" + i);
        keys.addAll(List.of("Aa", "BB", "AaAa", "AaBB", "BBAa", "BBBB"));   // equal-hash families
        PMap<String, Integer> mine = empty();
        Map<String, Integer> ref = new HashMap<>();
        List<PMap<String, Integer>> versions = new ArrayList<>();
        List<Map<String, Integer>> copies = new ArrayList<>();
        int ops = 100_000;
        for (int i = 1; i <= ops; i++) {
            String k = keys.get(rnd.nextInt(keys.size()));
            switch (rnd.nextInt(3)) {
                case 0 -> { mine = mine.put(k, i); ref.put(k, i); }
                case 1 -> { mine = mine.remove(k); ref.remove(k); }
                default -> check(Objects.equals(mine.get(k), ref.get(k)), "get(" + k + ") differs at op " + i);
            }
            check(mine.size() == ref.size(), "size differs at op " + i);
            if (i % 1_000 == 0) { mine.verify(); versions.add(mine); copies.add(new HashMap<>(ref)); }
        }
        for (int v = 0; v < versions.size(); v++) {
            PMap<String, Integer> old = versions.get(v);
            Map<String, Integer> copy = copies.get(v);
            check(old.size() == copy.size(), "an old version changed");
            for (String k : keys) check(Objects.equals(old.get(k), copy.get(k)), "an old version changed");
        }
        System.out.println(ops + " random ops agree with HashMap; final size " + mine.size());
        System.out.println(versions.size() + " saved versions are all unchanged");
    }
}
