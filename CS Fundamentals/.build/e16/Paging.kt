// Address translation on a toy machine: 8-bit virtual addresses, 16-byte pages (OSTEP ch. 19's example).
const val OFFSET_BITS = 4

class Pte(var pfn: Int, val valid: Boolean, var present: Boolean)

val pageTable = mapOf(
    6 to Pte(pfn = 2, valid = true, present = true),
    7 to Pte(pfn = 9, valid = true, present = true),
    8 to Pte(pfn = 5, valid = true, present = true),
    9 to Pte(pfn = -1, valid = true, present = false))   // valid, but swapped out to disk
val tlb = LinkedHashMap<Int, Int>(16, 0.75f, true)          // vpn -> pfn, kept in LRU order
var nextFreeFrame = 3
var hits = 0
var misses = 0

fun translate(va: Int): String {
    val vpn = va shr OFFSET_BITS
    val offset = va and ((1 shl OFFSET_BITS) - 1)
    val cached = tlb[vpn]
    if (cached != null) { hits++; return "TLB hit  -> pa ${(cached shl OFFSET_BITS) or offset}" }
    misses++
    val pte = pageTable[vpn]
    if (pte == null || !pte.valid) return "segmentation fault: vpn $vpn is not valid"
    var note = ""
    if (!pte.present) {                       // page fault: the OS loads the page, then retries
        pte.pfn = nextFreeFrame++; pte.present = true
        note = "page fault, loaded into pfn ${pte.pfn}; "
    }
    if (tlb.size == 4) tlb.remove(tlb.keys.first())   // evict the least recently used entry
    tlb[vpn] = pte.pfn
    return "${note}TLB miss -> pa ${(pte.pfn shl OFFSET_BITS) or offset}"
}

fun main() {
    for (pass in 1..2) {
        hits = 0; misses = 0
        for (i in 0 until 10) {
            val va = 100 + 4 * i                       // int a[10] starts at virtual address 100
            val line = translate(va)
            if (pass == 1) println("a[$i] va $va (vpn ${va shr 4}, offset ${va and 15}): $line")
        }
        println("pass $pass: $hits hits, $misses misses (${100 * hits / (hits + misses)}% hit rate)")
    }
    println("va 150 (vpn 9): " + translate(150))
    println("va 250 (vpn 15): " + translate(250))
}
