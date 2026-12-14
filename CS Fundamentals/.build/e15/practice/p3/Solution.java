import java.util.*;

public class Practice {
    // A toy stand-in for AES Key Wrap, so this runs anywhere. XOR is NOT encryption.
    static int wrap(int kek, int dek) { return dek ^ kek; }
    static int unwrap(int kek, int wrapped) { return wrapped ^ kek; }

    record Rec(String id, int kekVersion, int wrappedDek, String ciphertext) { }

    // KEK versions to key material. The highest version is the one new data uses.
    static class KeyRing {
        final Map<Integer, Integer> keks;
        KeyRing(Map<Integer, Integer> keks) { this.keks = keks; }
        int current() { return Collections.max(keks.keySet()); }
    }

    static List<Rec> rotate(List<Rec> records, KeyRing ring) {
        int newVersion = ring.current();
        int newKek = ring.keks.get(newVersion);
        List<Rec> out = new ArrayList<>();
        for (Rec r : records) {
            if (r.kekVersion() == newVersion) { out.add(r); continue; }
            Integer oldKek = ring.keks.get(r.kekVersion());
            if (oldKek == null) throw new IllegalStateException("no KEK v" + r.kekVersion() + " for " + r.id());
            out.add(new Rec(r.id(), newVersion, wrap(newKek, unwrap(oldKek, r.wrappedDek())), r.ciphertext()));
        }
        return out;
    }

    static void retire(KeyRing ring, int version, List<Rec> records) {
        if (version == ring.current()) throw new IllegalStateException("v" + version + " is the current KEK");
        for (Rec r : records)
            if (r.kekVersion() == version) throw new IllegalStateException("v" + version + " still protects " + r.id());
        ring.keks.remove(version);
    }

    // CHECKS
    static KeyRing ring() { return new KeyRing(new HashMap<>(Map.of(1, 0x5A5A, 2, 0x1234, 3, 0x7777))); }
    static List<Rec> records(KeyRing r) {
        return List.of(new Rec("a", 1, wrap(r.keks.get(1), 111), "ct-a"),
                       new Rec("b", 2, wrap(r.keks.get(2), 222), "ct-b"),
                       new Rec("c", 3, wrap(r.keks.get(3), 333), "ct-c"));
    }

    public static void main(String[] args) {
        check("every record ends up on the current KEK", List.of(3, 3, 3), () -> {
            KeyRing r = ring();
            return rotate(records(r), r).stream().map(Rec::kekVersion).toList();
        });
        check("with the same data key", List.of(111, 222, 333), () -> {
            KeyRing r = ring();
            return rotate(records(r), r).stream().map(x -> unwrap(r.keks.get(3), x.wrappedDek())).toList();
        });
        check("the ciphertext is never touched", List.of("ct-a", "ct-b", "ct-c"), () -> {
            KeyRing r = ring();
            return rotate(records(r), r).stream().map(Rec::ciphertext).toList();
        });
        check("records already current are returned as they are", true, () -> {
            KeyRing r = ring();
            List<Rec> before = records(r);
            return rotate(before, r).get(2) == before.get(2);
        });
        check("a record whose KEK is gone cannot be rotated", "IllegalStateException", () -> {
            try { rotate(List.of(new Rec("x", 9, 42, "ct-x")), ring()); return "no exception"; }
            catch (IllegalStateException e) { return "IllegalStateException"; }
        });
        check("an old KEK in use cannot be retired", "IllegalStateException", () -> {
            KeyRing r = ring();
            try { retire(r, 1, records(r)); return "no exception"; }
            catch (IllegalStateException e) { return "IllegalStateException"; }
        });
        check("the current KEK cannot be retired", "IllegalStateException", () -> {
            KeyRing r = ring();
            try { retire(r, 3, records(r)); return "no exception"; }
            catch (IllegalStateException e) { return "IllegalStateException"; }
        });
        check("after rotation, v1 can be retired and data still opens", "false 111", () -> {
            KeyRing r = ring();
            List<Rec> after = rotate(records(r), r);
            retire(r, 1, after);
            return r.keks.containsKey(1) + " " + unwrap(r.keks.get(3), after.get(0).wrappedDek());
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
