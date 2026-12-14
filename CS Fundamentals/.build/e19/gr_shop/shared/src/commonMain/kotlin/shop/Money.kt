@file:JvmName("Money")   // Java sees shop.Money.formatCents(...) instead of shop.MoneyKt

package shop

import kotlin.jvm.JvmName
import kotlin.math.abs

/** 1205 -> "12.05". No String.format: that's java.util, and commonMain can't see it. */
fun formatCents(cents: Long): String {
    val sign = if (cents < 0) "-" else ""
    val a = abs(cents)
    return sign + (a / 100) + "." + (a % 100).toString().padStart(2, '0')
}

/** Rounds n / d to the nearest whole number, halves away from zero (n >= 0, d > 0). */
internal fun divRoundHalfUp(n: Long, d: Long): Long = (n + d / 2) / d
