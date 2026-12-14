// matchIndex: one slot per server (the leader included). logTerms[i - 1]: the term of the leader's entry at index i.
fun advanceCommit(matchIndex: IntArray, logTerms: List<Int>, currentTerm: Int, commitIndex: Int): Int {
    val sorted = matchIndex.sortedDescending()
    val n = sorted[matchIndex.size / 2]          // sorted[0..size/2] is a majority, all holding n or more
    return if (n > commitIndex && logTerms[n - 1] == currentTerm) n else commitIndex
}
