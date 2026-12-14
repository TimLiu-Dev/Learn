fun clockFaults(refs: List<Int>, frames: Int): Int {
    val page = IntArray(frames) { -1 }
    val use = BooleanArray(frames)
    var hand = 0
    var faults = 0
    for (p in refs) {
        if (p in page) continue                          // forgets to set the use bit on a hit
        faults++
        while (use[hand]) { use[hand] = false; hand = (hand + 1) % frames }
        page[hand] = p
        use[hand] = true
        hand = (hand + 1) % frames
    }
    return faults
}
