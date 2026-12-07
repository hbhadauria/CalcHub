package com.hsb.calchub.domain.logic.investment

import com.hsb.calchub.domain.logic.FinancialMathHelpers

/**
 * Result breakdown for Step-Up SIP compounding projection.
 */
data class StepUpProjection(
    val investedAmount: Double,
    val estimatedReturns: Double,
    val totalValue: Double,
    val yearlyPoints: List<Pair<Double, Double>>,
    val finalMonthlySip: Double
)

/**
 * Calculator logic for Step-Up Systematic Investment Plan (SIP) with annual contribution top-ups.
 */
object StepUpSipCalculator {
    /**
     * Simulates a Step-Up SIP where monthly investments step up at the start of each subsequent year.
     *
     * @param initialMonthly Starting monthly SIP contribution.
     * @param annualStepUpPct Annual percentage increase applied after each year.
     * @param annualReturnPct Expected annual return rate in percent.
     * @param years Total investment duration in whole years.
     */
    fun calculate(
        initialMonthly: Double,
        annualStepUpPct: Double,
        annualReturnPct: Double,
        years: Int
    ): StepUpProjection {
        if (!initialMonthly.isFinite() || !annualStepUpPct.isFinite() || !annualReturnPct.isFinite() ||
            initialMonthly <= 0.0 || years <= 0
        ) {
            return StepUpProjection(
                investedAmount = 0.0,
                estimatedReturns = 0.0,
                totalValue = 0.0,
                yearlyPoints = listOf(0.0 to 0.0),
                finalMonthlySip = 0.0
            )
        }

        val safeYears = years.coerceAtMost(FinancialMathHelpers.MAX_SIMULATION_YEARS)
        val monthlyRate = (annualReturnPct / 12.0 / 100.0).coerceAtLeast(0.0)
        val stepUpMultiplier = 1.0 + annualStepUpPct.coerceAtLeast(0.0) / 100.0
        var currentMonthly = initialMonthly
        var totalInvested = 0.0
        var corpus = 0.0
        val points = mutableListOf(0.0 to 0.0)

        for (yr in 1..safeYears) {
            for (m in 1..12) {
                totalInvested += currentMonthly
                val next = (corpus + currentMonthly) * (1.0 + monthlyRate)
                if (!next.isFinite()) {
                    return StepUpProjection(0.0, 0.0, 0.0, listOf(0.0 to 0.0), 0.0)
                }
                corpus = next
            }
            points.add(totalInvested to corpus)
            if (yr < safeYears) {
                val nextMonthly = currentMonthly * stepUpMultiplier
                if (nextMonthly.isFinite()) currentMonthly = nextMonthly
            }
        }

        val gain = (corpus - totalInvested).coerceAtLeast(0.0)
        return StepUpProjection(
            investedAmount = totalInvested,
            estimatedReturns = gain,
            totalValue = corpus,
            yearlyPoints = points,
            finalMonthlySip = currentMonthly
        )
    }
}
