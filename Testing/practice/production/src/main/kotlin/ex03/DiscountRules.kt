package ex03

/**
 * Discount in percent.
 *
 * - Children (under 12) and seniors (65 and older) get 20.
 * - Students get 10, but only for a basket of 3000 cents or more.
 * - The coupon WELCOME gives 15.
 * - Discounts add up, but the total is never more than 30.
 */
class DiscountRules {

    fun discountPercent(age: Int, isStudent: Boolean, basketCents: Int, coupon: String? = null): Int {
        var percent = 0
        if (age < 12 || age >= 65) percent += 20
        if (isStudent && basketCents >= 3000) percent += 10
        if (coupon == "WELCOME") percent += 15
        return minOf(percent, 30)
    }
}
