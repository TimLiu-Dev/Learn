import java.util.*;

// Address translation on a toy machine: 8-bit virtual addresses, 16-byte pages (OSTEP ch. 19's example).
public class Paging {
    static final int OFFSET_BITS = 4;

    static class Pte {
        int pfn; final boolean valid; boolean present;
        Pte(int pfn, boolean valid, boolean present) { this.pfn = pfn; this.valid = valid; this.present = present; }
    }

    static final Map<Integer, Pte> pageTable = Map.of(
        6, new Pte(2, true, true),
        7, new Pte(9, true, true),
        8, new Pte(5, true, true),
        9, new Pte(-1, true, false));                 // valid, but swapped out to disk
    static final LinkedHashMap<Integer, Integer> tlb = new LinkedHashMap<>(16, 0.75f, true); // vpn -> pfn, LRU order
    static int nextFreeFrame = 3, hits = 0, misses = 0;

    static String translate(int va) {
        int vpn = va >> OFFSET_BITS;
        int offset = va & ((1 << OFFSET_BITS) - 1);
        Integer cached = tlb.get(vpn);
        if (cached != null) { hits++; return "TLB hit  -> pa " + ((cached << OFFSET_BITS) | offset); }
        misses++;
        Pte pte = pageTable.get(vpn);
        if (pte == null || !pte.valid) return "segmentation fault: vpn " + vpn + " is not valid";
        String note = "";
        if (!pte.present) {                           // page fault: the OS loads the page, then retries
            pte.pfn = nextFreeFrame++; pte.present = true;
            note = "page fault, loaded into pfn " + pte.pfn + "; ";
        }
        if (tlb.size() == 4) tlb.remove(tlb.keySet().iterator().next());   // evict the least recently used entry
        tlb.put(vpn, pte.pfn);
        return note + "TLB miss -> pa " + ((pte.pfn << OFFSET_BITS) | offset);
    }

    public static void main(String[] args) {
        for (int pass = 1; pass <= 2; pass++) {
            hits = 0; misses = 0;
            for (int i = 0; i < 10; i++) {
                int va = 100 + 4 * i;                     // int a[10] starts at virtual address 100
                String line = translate(va);
                if (pass == 1) System.out.printf("a[%d] va %d (vpn %d, offset %d): %s%n", i, va, va >> 4, va & 15, line);
            }
            System.out.printf("pass %d: %d hits, %d misses (%d%% hit rate)%n", pass, hits, misses, 100 * hits / (hits + misses));
        }
        System.out.println("va 150 (vpn 9): " + translate(150));
        System.out.println("va 250 (vpn 15): " + translate(250));
    }
}
