package com.hsb.calchub.domain.logic.loan

/**
 * Comparison between paying a fixed monthly amount vs. only the minimum due on a credit card balance.
 */
data class CreditCardPayoffResult(
    val fixedMonths: Int,
    val fixedTotalInterest: Double,
    val fixedTotalPaid: Double,
    val minDueMonths: Int,
    val minDueTotalInterest: Double,
    val minDueTotalPaid: Double,
    val interestSaved: Double,
    val willPayOffFixed: Boolean
)

/**
 * Calculator logic for Credit Card EMI / Minimum Due payoff analysis.
 */
object CreditCardCalculator {
    private const val MAX_SIMULATION_MONTHS = 600
    private const val MIN_DUE_FLOOR_INR = 200.0

    private data class PayoffTrack(
        val months: Int,
        val interest: Double,
        val paid: Double,
        val paidOff: Boolean
    )

    /**
     * Compares paying [monthlyPayment] against paying only [minDuePercent] (min ₹200) of the outstanding balance.
     */
    fun calculate(
        balance: Double,
        annualInterestRate: Double,
        monthlyPayment: Double,
        minDuePercent: Double = 5.0
    ): CreditCardPayoffResult {
        if (!balance.isFinite() || !annualInterestRate.isFinite() ||
            !monthlyPayment.isFinite() || !minDuePercent.isFinite() ||
            balance <= 0.0 || annualInterestRate < 0.0 ||
            monthlyPayment <= 0.0 || minDuePercent <= 0.0
        ) {
            return CreditCardPayoffResult(0, 0.0, 0.0, 0, 0.0, 0.0, 0.0, willPayOffFixed = false)
        }

        val monthlyRate = annualInterestRate / 12.0 / 100.0
        val fixed = simulateFixedPayoff(balance, monthlyRate, monthlyPayment)
        val minDue = simulateMinimumDuePayoff(balance, monthlyRate, minDuePercent / 100.0)
        val interestSaved = if (fixed.paidOff) (minDue.interest - fixed.interest).coerceAtLeast(0.0) else 0.0

        return CreditCardPayoffResult(
            fixedMonths = fixed.months,
            fixedTotalInterest = fixed.interest,
            fixedTotalPaid = fixed.paid,
            minDueMonths = minDue.months,
            minDueTotalInterest = minDue.interest,
            minDueTotalPaid = minDue.paid,
            interestSaved = interestSaved,
            willPayOffFixed = fixed.paidOff
        )
    }

    private fun simulateFixedPayoff(
        balance: Double,
        monthlyRate: Double,
        monthlyPayment: Double
    ): PayoffTrack {
        val firstMonthInterest = balance * monthlyRate
        if (monthlyPayment <= firstMonthInterest) {
            val interest = (firstMonthInterest * MAX_SIMULATION_MONTHS).takeIf { it.isFinite() } ?: 0.0
            val paid = (monthlyPayment * MAX_SIMULATION_MONTHS).takeIf { it.isFinite() } ?: 0.0
            return PayoffTrack(MAX_SIMULATION_MONTHS, interest, paid, paidOff = false)
        }
        var currentBal = balance
        var months = 0
        var totalInterest = 0.0
        var totalPaid = 0.0
        for (m in 1..MAX_SIMULATION_MONTHS) {
            if (currentBal <= 0.01) break
            months = m
            val intr = currentBal * monthlyRate
            val payment = minOf(monthlyPayment, currentBal + intr)
            currentBal = (currentBal + intr - payment).coerceAtLeast(0.0)
            totalInterest += intr
            totalPaid += payment
        }
        val finite = totalInterest.isFinite() && totalPaid.isFinite()
        return PayoffTrack(
            months = months,
            interest = if (totalInterest.isFinite()) totalInterest else 0.0,
            paid = if (totalPaid.isFinite()) totalPaid else 0.0,
            paidOff = currentBal <= 0.01 && finite
        )
    }

    private fun simulateMinimumDuePayoff(
        balance: Double,
        monthlyRate: Double,
        minFraction: Double
    ): PayoffTrack {
        var currentBal = balance
        var months = 0
        var totalInterest = 0.0
        var totalPaid = 0.0
        for (m in 1..MAX_SIMULATION_MONTHS) {
            if (currentBal <= 0.01) break
            val intr = currentBal * monthlyRate
            val totalOwed = currentBal + intr
            val payment = minOf(maxOf(totalOwed * minFraction, MIN_DUE_FLOOR_INR), totalOwed)
            val nextBal = (totalOwed - payment).coerceAtLeast(0.0)
            val nextInterest = totalInterest + intr
            val nextPaid = totalPaid + payment
            if (!nextBal.isFinite() || !nextInterest.isFinite() || !nextPaid.isFinite()) {
                return PayoffTrack(MAX_SIMULATION_MONTHS, totalInterest, totalPaid, paidOff = false)
            }
            months = m
            currentBal = nextBal
            totalInterest = nextInterest
            totalPaid = nextPaid
        }
        return PayoffTrack(months, totalInterest, totalPaid, paidOff = currentBal <= 0.01)
    }
}
