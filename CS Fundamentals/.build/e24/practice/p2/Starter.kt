// matchIndex: one slot per server (the leader included). logTerms[i - 1]: the term of the leader's entry at index i.
fun advanceCommit(matchIndex: IntArray, logTerms: List<Int>, currentTerm: Int, commitIndex: Int): Int =
    TODO("the highest N held by a majority; commit it only if logTerms[N - 1] == currentTerm")
