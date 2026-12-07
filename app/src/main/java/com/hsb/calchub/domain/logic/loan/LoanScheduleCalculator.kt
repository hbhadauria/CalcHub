package com.hsb.calchub.domain.logic.loan

import com.hsb.calchub.domain.logic.FinancialMathHelpers

/**
 * Yearly amortization summary used by the standard EMI chart.
 */
data class AmortizationSummary(
    val yearlyBreakdown: List<Pair<Double, Double>>,
    val crossoverYear: Int
)

/**
 * Loan repayment schedule summary supporting optional annual 1-extra-EMI prepayment.
 */
data class HomeLoanSchedule(
    val yearlyBreakdown: List<Pair<Double, Double>>,
    val crossoverYear: Int,
    val totalInterest: Double,
    val totalMonths: Int
)

/**
 * Loan amortization and prepayment schedule helper functions.
 */
object LoanScheduleCalculator {
    private data class YearAmortization(
        val principal: Double,
        val interest: Double,
        val remainingBalance: Double
    )

    private fun isValidScheduleInput(
        principal: Double,
        annualRate: Double,
        tenureYears: Int,
        monthlyEmi: Double
    ): Boolean = principal.isFinite() &&
        annualRate.isFinite() &&
        monthlyEmi.isFinite() &&
        principal > 0.0 &&
        tenureYears > 0 &&
        monthlyEmi > 0.0 &&
        annualRate >= 0.0

    private fun simulateAmortizationYear(
        startBalance: Double,
        monthlyRate: Double,
        monthlyEmi: Double
    ): YearAmortization {
        var balance = startBalance
        var yrPrin = 0.0
        var yrIntr = 0.0
        for (m in 1..12) {
            if (balance <= 0.0) break
            val intr = balance * monthlyRate
            val prin = (monthlyEmi - intr).coerceIn(0.0, balance)
            yrPrin += prin
            yrIntr += intr
            balance -= prin
        }
        return YearAmortization(yrPrin, yrIntr, balance)
    }

    /**
     * Computes yearly Principal vs. Interest payments and the year when principal exceeds interest.
     */
    fun computeAmortizationSummary(
        principal: Double,
        annualInterestRate: Double,
        tenureYears: Int,
        monthlyEmi: Double
    ): AmortizationSummary {
        if (!isValidScheduleInput(principal, annualInterestRate, tenureYears, monthlyEmi)) {
            return AmortizationSummary(yearlyBreakdown = emptyList(), crossoverYear = 0)
        }
        val safeYears = tenureYears.coerceAtMost(FinancialMathHelpers.MAX_SIMULATION_YEARS)
        val r = annualInterestRate / 12.0 / 100.0
        var balance = principal
        val yearly = mutableListOf<Pair<Double, Double>>()
        var crossover = 0

        for (yr in 1..safeYears) {
            if (balance <= 0.0) break
            val step = simulateAmortizationYear(balance, r, monthlyEmi)
            balance = step.remainingBalance
            if (step.principal > 0.0 || step.interest > 0.0) {
                yearly.add(step.principal to step.interest)
                if (crossover == 0 && step.principal > step.interest) {
                    crossover = yearly.size
                }
            }
        }

        return AmortizationSummary(yearlyBreakdown = yearly, crossoverYear = crossover)
    }

    private data class LoanMonthStep(val principalPaid: Double, val interestPaid: Double, val nextBalance: Double)

    private fun simulateScheduleMonth(
        balance: Double,
        monthlyRate: Double,
        monthlyEmi: Double,
        extraPayment: Double
    ): LoanMonthStep {
        val intr = balance * monthlyRate
        val baseDue = (monthlyEmi - intr).coerceAtLeast(0.0)
        val prinPaid = (baseDue + extraPayment).coerceIn(0.0, balance)
        return LoanMonthStep(prinPaid, intr, balance - prinPaid)
    }

    private fun extraAnnualPayment(extraEmiEachYear: Boolean, month: Int, monthlyEmi: Double): Double =
        if (extraEmiEachYear && month % 12 == 0) monthlyEmi else 0.0

    private fun isScheduleYearEnd(month: Int, balance: Double, maxMonths: Int): Boolean =
        month % 12 == 0 || balance <= 0.01 || month == maxMonths

    /**
     * Simulates a home loan repayment schedule with an optional extra EMI paid every 12th month.
     */
    fun simulateHomeLoanSchedule(
        principal: Double,
        annualRate: Double,
        tenureYears: Int,
        monthlyEmi: Double,
        extraEmiEachYear: Boolean
    ): HomeLoanSchedule {
        if (!isValidScheduleInput(principal, annualRate, tenureYears, monthlyEmi)) {
            return HomeLoanSchedule(emptyList(), crossoverYear = 0, totalInterest = 0.0, totalMonths = 0)
        }
        val maxMonths = tenureYears.coerceAtMost(FinancialMathHelpers.MAX_SIMULATION_YEARS) * 12
        val r = annualRate / 12.0 / 100.0
        var balance = principal
        var cumInterest = 0.0
        var monthsUsed = 0
        val yearly = mutableListOf<Pair<Double, Double>>()
        var yrPrin = 0.0
        var yrIntr = 0.0

        for (m in 1..maxMonths) {
            monthsUsed = m
            val step = simulateScheduleMonth(balance, r, monthlyEmi, extraAnnualPayment(extraEmiEachYear, m, monthlyEmi))
            balance = step.nextBalance
            cumInterest += step.interestPaid
            yrPrin += step.principalPaid
            yrIntr += step.interestPaid

            if (isScheduleYearEnd(m, balance, maxMonths)) {
                yearly.add(yrPrin to yrIntr)
                yrPrin = 0.0
                yrIntr = 0.0
                if (balance <= 0.01) break
            }
        }

        val crossover = yearly.indexOfFirst { (prin, intr) -> prin > intr } + 1
        return HomeLoanSchedule(yearly, crossover, cumInterest, monthsUsed.coerceAtLeast(1))
    }
}
