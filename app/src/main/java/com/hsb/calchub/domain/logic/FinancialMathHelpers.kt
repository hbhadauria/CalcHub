package com.hsb.calchub.domain.logic

import kotlin.math.expm1
import kotlin.math.ln1p

/**
 * Shared numerical-stability helpers and safe loop bounds for CalcHub financial engines.
 */
object FinancialMathHelpers {

    /** Upper bound on year-by-year / month-by-month simulation loops to prevent ANR or OOM. */
    const val MAX_SIMULATION_YEARS = 100

    /**
     * Numerically stable annuity-due accumulation factor: ((1 + r)^n - 1) / r * (1 + r).
     * Avoids catastrophic cancellation when [ratePerPeriod] is near zero and returns
     * [Double.POSITIVE_INFINITY] on exponential overflow instead of NaN.
     */
    fun annuityDueFactor(ratePerPeriod: Double, periods: Double): Double {
        if (!ratePerPeriod.isFinite() || !periods.isFinite() || periods <= 0.0 || ratePerPeriod < 0.0) {
            return 0.0
        }
        if (ratePerPeriod == 0.0) return periods
        val growthMinusOne = expm1(periods * ln1p(ratePerPeriod))
        if (growthMinusOne == 0.0) return periods
        if (!growthMinusOne.isFinite()) return Double.POSITIVE_INFINITY
        val factor = (growthMinusOne / ratePerPeriod) * (1.0 + ratePerPeriod)
        return if (factor.isFinite()) factor else Double.POSITIVE_INFINITY
    }

    /**
     * Numerically stable EMI factor: P * r / (1 - (1 + r)^(-n)).
     * Returns monthly EMI (0.0 on overflow) while avoiding Infinity/Infinity NaN on large inputs
     * and division-by-zero when [monthlyRate] is near zero.
     */
    fun computeStableEmi(principal: Double, monthlyRate: Double, months: Double): Double {
        if (!principal.isFinite() || !monthlyRate.isFinite() || !months.isFinite() ||
            principal <= 0.0 || months <= 0.0 || monthlyRate < 0.0
        ) {
            return 0.0
        }
        if (monthlyRate == 0.0) return safeFinite(principal / months)
        val denom = -expm1(-months * ln1p(monthlyRate))
        if (denom == 0.0) return safeFinite(principal / months)
        return safeFinite((principal * monthlyRate) / denom)
    }

    /** Returns [value] if finite, otherwise [fallback]. */
    fun safeFinite(value: Double, fallback: Double = 0.0): Double =
        if (value.isFinite()) value else fallback
}
