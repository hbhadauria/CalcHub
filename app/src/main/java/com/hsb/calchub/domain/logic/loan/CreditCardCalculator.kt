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
        val firstMonthInterest = balance * monthlyRate
        val canCoverInterest = monthlyPayment > firstMonthInterest

        var fixedBal = balance
        var fixedMonths = 0
        var fixedInterest = 0.0
        var fixedPaid = 0.0
        if (canCoverInterest) {
            for (m in 1..MAX_SIMULATION_MONTHS) {
                if (fixedBal <= 0.01) break
                fixedMonths = m
                val intr = fixedBal * monthlyRate
                val payment = minOf(monthlyPayment, fixedBal + intr)
                fixedBal = (fixedBal + intr - payment).coerceAtLeast(0.0)
                fixedInterest += intr
                fixedPaid += payment
            }
        } else {
            fixedMonths = MAX_SIMULATION_MONTHS
            fixedInterest = (firstMonthInterest * MAX_SIMULATION_MONTHS)
            fixedPaid = monthlyPayment * MAX_SIMULATION_MONTHS
        }
        val willPayOffFixed = canCoverInterest && fixedBal <= 0.01 &&
            fixedInterest.isFinite() && fixedPaid.isFinite()

        var minBal = balance
        var minMonths = 0
        var minInterest = 0.0
        var minPaid = 0.0
        val minFrac = minDuePercent / 100.0
        for (m in 1..MAX_SIMULATION_MONTHS) {
            if (minBal <= 0.01) break
            val intr = minBal * monthlyRate
            val totalOwed = minBal + intr
            val due = maxOf(totalOwed * minFrac, MIN_DUE_FLOOR_INR)
            val payment = minOf(due, totalOwed)
            val nextBal = (totalOwed - payment).coerceAtLeast(0.0)
            val nextInterest = minInterest + intr
            val nextPaid = minPaid + payment
            if (!nextBal.isFinite() || !nextInterest.isFinite() || !nextPaid.isFinite()) {
                minMonths = MAX_SIMULATION_MONTHS
                break
            }
            minMonths = m
            minBal = nextBal
            minInterest = nextInterest
            minPaid = nextPaid
        }

        val safeFixedInterest = if (fixedInterest.isFinite()) fixedInterest else 0.0
        val safeFixedPaid = if (fixedPaid.isFinite()) fixedPaid else 0.0
        val safeMinInterest = if (minInterest.isFinite()) minInterest else 0.0
        val safeMinPaid = if (minPaid.isFinite()) minPaid else 0.0
        val interestSaved = if (willPayOffFixed) (safeMinInterest - safeFixedInterest).coerceAtLeast(0.0) else 0.0

        return CreditCardPayoffResult(
            fixedMonths = fixedMonths,
            fixedTotalInterest = safeFixedInterest,
            fixedTotalPaid = safeFixedPaid,
            minDueMonths = minMonths,
            minDueTotalInterest = safeMinInterest,
            minDueTotalPaid = safeMinPaid,
            interestSaved = interestSaved,
            willPayOffFixed = willPayOffFixed
        )
    }
}
