// matchIndex: one slot per server (the leader included). logTerms[i - 1]: the term of the leader's entry at index i.
// Counts copies of any term: Figure 8's bug.
fun advanceCommit(matchIndex: IntArray, logTerms: List<Int>, currentTerm: Int, commitIndex: Int): Int {
    val sorted = matchIndex.sortedDescending()
    val n = sorted[matchIndex.size / 2]
    return if (n > commitIndex) n else commitIndex
}
