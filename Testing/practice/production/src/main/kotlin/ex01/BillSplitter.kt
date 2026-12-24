package ex01

/** Splits a restaurant bill. All amounts are in cents: 1250 means 12.50. */
class BillSplitter {

    /**
     * What each person pays. The tip is added first, then the result is rounded UP to a whole cent,
     * so the restaurant never gets less than the bill.
     */
    fun perPerson(totalCents: Int, people: Int, tipPercent: Int = 0): Int {
        require(totalCents >= 0) { "total must not be negative" }
        require(people >= 1) { "at least one person must pay" }
        val withTip = totalCents + totalCents * tipPercent / 100
        return (withTip + people - 1) / people
    }
}
