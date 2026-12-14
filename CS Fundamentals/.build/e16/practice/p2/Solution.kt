// The clock algorithm: frames in a circle, one use bit per frame, and a hand.
fun clockFaults(refs: List<Int>, frames: Int): Int {
    val page = IntArray(frames) { -1 }           // -1 = empty frame
    val use = BooleanArray(frames)
    var hand = 0
    var faults = 0
    for (p in refs) {
        val slot = page.indexOf(p)
        if (slot >= 0) { use[slot] = true; continue }   // hit: recently used
        faults++
        while (use[hand]) {                              // second chance: clear the bit, move on
            use[hand] = false
            hand = (hand + 1) % frames
        }
        page[hand] = p                                   // an empty frame or the victim
        use[hand] = true
        hand = (hand + 1) % frames
    }
    return faults
}
