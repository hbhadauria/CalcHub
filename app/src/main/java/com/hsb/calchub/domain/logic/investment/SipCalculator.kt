package com.hsb.calchub.domain.logic.investment

import com.hsb.calchub.domain.logic.FinancialMathHelpers

/**
 * Calculator logic for Systematic Investment Plan (SIP).
 * SIP is an investment route offered by Mutual Funds wherein one can invest a fixed amount in a Mutual Fund scheme at regular intervals.
 */
object SipCalculator {
    /**
     * Calculates SIP Returns.
     *
     * @param monthlyInvestment Amount invested per month.
     * @param expectedReturnRate Annual expected return rate (in percentage).
     * @param timePeriodYears Time period of investment in years.
     * @return A [Triple] containing:
     *  - First: Total Invested Amount
     *  - Second: Estimated Returns (Profit)
     *  - Third: Total Value (Maturity Amount)
     */
    fun calculate(
        monthlyInvestment: Double,
        expectedReturnRate: Double,
        timePeriodYears: Double
    ): Triple<Double, Double, Double> {
        if (!monthlyInvestment.isFinite() || !expectedReturnRate.isFinite() || !timePeriodYears.isFinite() ||
            monthlyInvestment <= 0.0 || timePeriodYears <= 0.0 || expectedReturnRate < 0.0
        ) {
            return Triple(0.0, 0.0, 0.0)
        }
        val n = timePeriodYears * 12.0
        val investedAmount = monthlyInvestment * n
        val totalValue = if (expectedReturnRate == 0.0) {
            investedAmount
        } else {
            val i = expectedReturnRate / 12.0 / 100.0
            val factor = FinancialMathHelpers.annuityDueFactor(i, n)
            if (!factor.isFinite()) return Triple(0.0, 0.0, 0.0)
            monthlyInvestment * factor
        }
        val estimatedReturns = (totalValue - investedAmount).coerceAtLeast(0.0)
        if (!investedAmount.isFinite() || !totalValue.isFinite() || !estimatedReturns.isFinite()) {
            return Triple(0.0, 0.0, 0.0)
        }
        return Triple(investedAmount, estimatedReturns, totalValue)
    }
}
