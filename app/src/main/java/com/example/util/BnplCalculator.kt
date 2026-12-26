package com.example.util

import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

data class BnplSplit(
    val totalAmount: Double,
    val feeAmount: Double,
    val firstInstallment: Double,
    val secondInstallment: Double,
    val thirdInstallment: Double
)

object BnplCalculator {
    const val PROVIDER_KOKO = "Koko"
    const val PROVIDER_MINTPAY = "Mintpay"
    const val DEFAULT_INTERVAL_DAYS = 30

    fun isBnplMethod(paymentMethod: String): Boolean {
        return paymentMethod.equals(PROVIDER_KOKO, ignoreCase = true) ||
            paymentMethod.equals(PROVIDER_MINTPAY, ignoreCase = true)
    }

    /**
     * Splits total (base + optional merchant surcharge) into 3 installments so that
     * first + second + third == total exactly to the cent. Any remainder cent goes
     * onto the first installment paid at checkout.
     */
    fun splitIntoThree(baseAmount: Double, feeAmount: Double = 0.0): BnplSplit {
        val safeBase = baseAmount.coerceAtLeast(0.0)
        val safeFee = feeAmount.coerceAtLeast(0.0)
        val totalCents = ((safeBase + safeFee) * 100.0).roundToLong()
        val basePartCents = totalCents / 3L
        val remainderCents = totalCents - (basePartCents * 3L)

        val first = (basePartCents + remainderCents) / 100.0
        val second = basePartCents / 100.0
        val third = basePartCents / 100.0
        val total = totalCents / 100.0

        return BnplSplit(
            totalAmount = total,
            feeAmount = safeFee,
            firstInstallment = first,
            secondInstallment = second,
            thirdInstallment = third
        )
    }

    fun dueDatePlusDays(startTimestamp: Long, days: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = startTimestamp
            add(Calendar.DAY_OF_YEAR, days)
        }.timeInMillis
    }

    fun daysUntilDue(dueDateMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val startToday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val startDue = Calendar.getInstance().apply {
            timeInMillis = dueDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val diffMs = startDue - startToday
        return TimeUnit.MILLISECONDS.toDays(diffMs).toInt()
    }

    fun formatDueLabel(dueDateMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val days = daysUntilDue(dueDateMillis, nowMillis)
        return when {
            days < -1 -> "Overdue by ${-days} days"
            days == -1 -> "Overdue since yesterday"
            days == 0 -> "Due today"
            days == 1 -> "Due tomorrow"
            days <= 7 -> "Due in $days days"
            else -> "Due ${DateFormatters.formatMuseDay(dueDateMillis)}"
        }
    }
}
