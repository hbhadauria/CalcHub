package com.hsb.calchub.domain.logic

import com.hsb.calchub.domain.logic.investment.EpfCalculator
import com.hsb.calchub.domain.logic.investment.GoalSipCalculator
import com.hsb.calchub.domain.logic.investment.NscCalculator
import com.hsb.calchub.domain.logic.investment.PpfCalculator
import com.hsb.calchub.domain.logic.investment.RdCalculator
import com.hsb.calchub.domain.logic.investment.SipCalculator
import com.hsb.calchub.domain.logic.investment.SsyCalculator
import com.hsb.calchub.domain.logic.investment.StepUpSipCalculator
import com.hsb.calchub.domain.logic.investment.SwpCalculator
import com.hsb.calchub.domain.logic.loan.BuyVsRentCalculator
import com.hsb.calchub.domain.logic.loan.CreditCardCalculator
import com.hsb.calchub.domain.logic.loan.EmiCalculator
import com.hsb.calchub.domain.logic.loan.LoanPrepaymentCalculator
import com.hsb.calchub.domain.logic.loan.LoanScheduleCalculator
import com.hsb.calchub.domain.logic.other.SalaryCalculator
import com.hsb.calchub.domain.logic.retirement.ApyCalculator
import com.hsb.calchub.domain.logic.retirement.FireCalculator
import com.hsb.calchub.domain.logic.retirement.NpsCalculator
import com.hsb.calchub.domain.logic.retirement.RetirementCalculator
import com.hsb.calchub.domain.logic.tax.CapitalGainsCalculator
import com.hsb.calchub.domain.logic.tax.FreelanceTaxCalculator
import com.hsb.calchub.domain.logic.tax.GstCalculator
import com.hsb.calchub.domain.logic.tax.HraCalculator
import com.hsb.calchub.domain.logic.tax.IncomeTaxCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Adversarial edge-case tests verifying `NaN`/`±Infinity`/negative guards, tiny positive rates,
 * 100-year simulation loop caps, extreme-rate overflow guards, and uncovered branches across all calculators.
 */
class FinancialMathEdgeCasesTest {

    private fun assertFiniteTriple(t: Triple<Double, Double, Double>) {
        assertTrue("Expected finite first: ${t.first}", t.first.isFinite())
        assertTrue("Expected finite second: ${t.second}", t.second.isFinite())
        assertTrue("Expected finite third: ${t.third}", t.third.isFinite())
    }

    private fun assertDoubleEquals(expected: Double, actual: Double, delta: Double = 0.01) {
        assertTrue("Expected $expected but got $actual", actual.isFinite() && abs(expected - actual) <= delta)
    }

    @Test
    fun helpers_nanInfinityTinyRatesAndExtremeOverflow() {
        // Tiny positive rates should not produce NaN or divide by zero
        val tinySip = SipCalculator.calculate(5_000.0, 1e-15, 10.0)
        assertFiniteTriple(tinySip)
        assertDoubleEquals(600_000.0, tinySip.third, 1.0)

        val tinyEmi = EmiCalculator.calculate(120_000.0, 1e-15, 1.0)
        assertFiniteTriple(tinyEmi)
        assertDoubleEquals(10_000.0, tinyEmi.first, 1.0)

        val tinyPpf = PpfCalculator.calculate(150_000.0, 1e-15, 15.0)
        assertFiniteTriple(tinyPpf)
        assertDoubleEquals(2_250_000.0, tinyPpf.third, 1.0)

        val tinySsy = SsyCalculator.calculate(100_000.0, 1e-15, 21.0)
        assertFiniteTriple(tinySsy)
        assertDoubleEquals(1_500_000.0, tinySsy.third, 1.0)

        val tinyNps = NpsCalculator.calculate(5_000.0, 1e-15, 30.0, 60.0)
        assertFiniteTriple(tinyNps)
        assertDoubleEquals(1_800_000.0, tinyNps.third, 1.0)

        val tinyGoal = GoalSipCalculator.calculate(1_000_000.0, 1e-15, 10.0)
        assertTrue(tinyGoal.requiredMonthlySip.isFinite())
        assertDoubleEquals(1_000_000.0 / 120.0, tinyGoal.requiredMonthlySip, 1.0)

        // Extreme rate + extreme tenure must never emit Infinity/NaN
        assertFiniteTriple(SipCalculator.calculate(10_000.0, 500.0, 200.0))
        assertFiniteTriple(EmiCalculator.calculate(1_000_000.0, 500.0, 200.0))
        assertFiniteTriple(PpfCalculator.calculate(150_000.0, 500.0, 200.0))
        assertFiniteTriple(SsyCalculator.calculate(100_000.0, 500.0, 200.0))
        assertFiniteTriple(NpsCalculator.calculate(5_000.0, 500.0, 20.0, 60.0))
        assertFiniteTriple(RetirementCalculator.calculate(20.0, 60.0, 50_000.0, 500.0, 500.0))
        val extremeGoal = GoalSipCalculator.calculate(1_000_000.0, 500.0, 200.0, 50.0)
        assertTrue(extremeGoal.requiredMonthlySip.isFinite())

        // Direct NaN / Infinity rejection
        assertEquals(Triple(0.0, 0.0, 0.0), SipCalculator.calculate(Double.NaN, 12.0, 5.0))
        assertEquals(Triple(0.0, 0.0, 0.0), EmiCalculator.calculate(Double.POSITIVE_INFINITY, 10.0, 5.0))
        assertEquals(Triple(0.0, 0.0, 0.0), PpfCalculator.calculate(1000.0, Double.NaN, 15.0))
        assertEquals(Triple(0.0, 0.0, 0.0), SwpCalculator.calculate(Double.NaN, 1000.0, 8.0, 5.0))
        assertEquals(Triple(0.0, 0.0, 0.0), GstCalculator.calculate(Double.POSITIVE_INFINITY, 18.0, true))
    }

    @Test
    fun cappedSimulationLoops_respect100YearCeiling() {
        val rd = RdCalculator.calculate(1_000.0, 7.0, 500.0)
        assertFiniteTriple(rd)
        assertDoubleEquals(1_000.0 * 100 * 12, rd.first)

        val epf = EpfCalculator.calculate(5_000.0, 8.25, 500.0)
        assertFiniteTriple(epf)
        assertDoubleEquals(5_000.0 * 100 * 12, epf.first)

        val swp = SwpCalculator.calculate(1_000_000.0, 5_000.0, 8.0, 500.0)
        assertFiniteTriple(swp)
        assertDoubleEquals(5_000.0 * 100 * 12, swp.second)

        val stepUp = StepUpSipCalculator.calculate(5_000.0, 5.0, 12.0, 500)
        assertTrue(stepUp.totalValue.isFinite())
        assertTrue(stepUp.yearlyPoints.size <= FinancialMathHelpers.MAX_SIMULATION_YEARS + 1)

        val prepay = LoanPrepaymentCalculator.calculate(1_000_000.0, 9.0, 500.0, 1_000.0, 0.0)
        assertEquals(FinancialMathHelpers.MAX_SIMULATION_YEARS * 12, prepay.baseMonths)
        assertTrue(prepay.newTotalInterest.isFinite())

        val summary = LoanScheduleCalculator.computeAmortizationSummary(1_000_000.0, 9.0, 500, 10_000.0)
        assertTrue(summary.yearlyBreakdown.size <= FinancialMathHelpers.MAX_SIMULATION_YEARS)
    }

    @Test
    fun ageAndTenureGuards_andSsyMaturityDefault() {
        // Negative ages rejected cleanly
        assertEquals(Triple(0.0, 0.0, 0.0), NpsCalculator.calculate(5_000.0, 10.0, -5.0, 60.0))
        assertEquals(Triple(0.0, 0.0, 0.0), RetirementCalculator.calculate(-1.0, 60.0, 40_000.0))

        // SSY defaults to 21-year maturity (15 deposit years + 6 compounding years)
        val ssyDefault = SsyCalculator.calculate(100_000.0, 8.2)
        val ssyExplicit21 = SsyCalculator.calculate(100_000.0, 8.2, 21.0)
        assertEquals(ssyExplicit21, ssyDefault)
        assertDoubleEquals(1_500_000.0, ssyDefault.first)

        // SSY < 15 years deposits for tenure years, >= 15 caps deposits at 15
        val ssyShort = SsyCalculator.calculate(100_000.0, 8.2, 10.0)
        assertDoubleEquals(1_000_000.0, ssyShort.first)

        // Sub-month (< 0.5m rounds to 0) and fractional RD / EPF tenures
        val rdSubMonth = RdCalculator.calculate(5_000.0, 7.0, 0.02)
        assertDoubleEquals(0.0, rdSubMonth.third)
        val rdFractional = RdCalculator.calculate(5_000.0, 7.0, 1.5)
        assertDoubleEquals(5_000.0 * 18, rdFractional.first)

        val epfSubMonth = EpfCalculator.calculate(5_000.0, 8.25, 0.02)
        assertDoubleEquals(0.0, epfSubMonth.third)
        val epfFractional = EpfCalculator.calculate(5_000.0, 8.25, 1.5)
        assertDoubleEquals(5_000.0 * 18, epfFractional.first)

        // NSC invalid inputs and positive growth
        assertEquals(Triple(0.0, 0.0, 0.0), NscCalculator.calculate(0.0, 7.7))
        assertTrue(NscCalculator.calculate(10_000.0, 0.0).third == 10_000.0)
    }

    @Test
    fun creditCardAndLoanScheduleEdgeCases() {
        // Payment slightly beats first-month interest but still cannot amortize within 600-month cap
        val longPayoff = CreditCardCalculator.calculate(
            balance = 1_000_000.0,
            annualInterestRate = 12.0,
            monthlyPayment = 10_010.0 // monthly interest is 10_000.0
        )
        assertFalse(longPayoff.willPayOffFixed)
        assertEquals(600, longPayoff.fixedMonths)

        // Negative interest / invalid schedule inputs rejected
        val invalidSchedule = LoanScheduleCalculator.simulateHomeLoanSchedule(1_000_000.0, -5.0, 10, 10_000.0, false)
        assertTrue(invalidSchedule.yearlyBreakdown.isEmpty())
        assertEquals(0, invalidSchedule.crossoverYear)

        // Non-crossover high-interest 1-year simulation where interest exceeds principal -> crossover = 0
        val highRateSummary = LoanScheduleCalculator.computeAmortizationSummary(1_000_000.0, 30.0, 1, 25_000.0)
        assertEquals(0, highRateSummary.crossoverYear)

        // Early payoff stops trailing zero rows
        val earlyPayoff = LoanScheduleCalculator.computeAmortizationSummary(100_000.0, 0.0, 10, 20_000.0)
        assertEquals(1, earlyPayoff.yearlyBreakdown.size)
        assertEquals(1, earlyPayoff.crossoverYear)
    }

    @Test
    fun fireAndBuyVsRentEdgeCases() {
        // Negative real return (inflation > expected return) in Coast-FIRE still computes discounted value
        val negRealFire = FireCalculator.calculate(
            FireCalculator.FireInput(
                currentAge = 30,
                monthlyExpenses = 50_000.0,
                currentCorpus = 10_000_000.0,
                monthlySip = 50_000.0,
                expectedReturnPct = 4.0,
                inflationPct = 7.0,
                targetRetirementAge = 60
            )
        )
        assertTrue(negRealFire.coastFireNumber.isFinite())
        assertTrue(negRealFire.coastFireNumber > negRealFire.fireNumber)

        // Unreachable FIRE within 60-year simulation
        val unreachableFire = FireCalculator.calculate(
            FireCalculator.FireInput(
                currentAge = 35,
                monthlyExpenses = 200_000.0,
                currentCorpus = 0.0,
                monthlySip = 5_000.0,
                expectedReturnPct = 6.0,
                inflationPct = 5.0
            )
        )
        assertEquals(60, unreachableFire.yearsToFire)

        // BuyVsRent zero loan rate and extreme escalation overflow check
        val zeroLoanRate = BuyVsRentCalculator.calculate(
            BuyVsRentCalculator.BuyVsRentInput(
                propertyPrice = 5_000_000.0,
                downPaymentPct = 20.0,
                loanRatePct = 0.0,
                tenureYears = 10,
                monthlyRent = 20_000.0,
                rentEscalationPct = 0.0,
                propertyAppreciationPct = 5.0,
                sipReturnPct = 10.0
            )
        )
        assertTrue(zeroLoanRate.monthlyEmi > 0.0)
        assertTrue(zeroLoanRate.wealthDifference.isFinite())
    }

    @Test
    fun taxSalaryHraAndApyBranches() {
        // Old Regime 20% bracket (₹5L..₹10L) & <= ₹5L rebate & > ₹10L
        assertDoubleEquals(0.0, IncomeTaxCalculator.calculate(500_000.0).second)
        assertDoubleEquals((12_500.0 + 300_000.0 * 0.20) * 1.04, IncomeTaxCalculator.calculate(800_000.0).second)
        assertTrue(IncomeTaxCalculator.calculate(1_500_000.0).second > 0.0)

        // FY26 New Regime marginal relief cutoff band (taxable between ₹12L and ₹12.75L)
        val businessRelief = IncomeTaxCalculator.calculateFy26NewRegimeBusiness(1_220_000.0)
        assertDoubleEquals(20_000.0 * 1.04, businessRelief)
        assertDoubleEquals(0.0, IncomeTaxCalculator.calculateFy26NewRegimeBusiness(1_200_000.0))

        // Capital gains: exempt LTCG <= 1.25L, debt LTCG vs STCG, and loss (gain <= 0)
        val exemptEquityLtcg = CapitalGainsCalculator.calculate(200_000.0, 300_000.0, 12, isEquity = true)
        assertDoubleEquals(0.0, exemptEquityLtcg.totalTax)
        assertTrue(exemptEquityLtcg.isLongTerm)

        val debtLtcg = CapitalGainsCalculator.calculate(200_000.0, 300_000.0, 24, isEquity = false)
        assertDoubleEquals(12.5, debtLtcg.baseRatePercent)
        val debtStcg = CapitalGainsCalculator.calculate(200_000.0, 300_000.0, 23, isEquity = false)
        assertFalse(debtStcg.isLongTerm)
        val loss = CapitalGainsCalculator.calculate(300_000.0, 250_000.0, 18, isEquity = true)
        assertDoubleEquals(0.0, loss.totalTax)

        // Freelance tax zero billable hours
        val zeroHours = FreelanceTaxCalculator.calculate(1_500_000.0, billableHoursPerWeek = 0.0)
        assertDoubleEquals(0.0, zeroHours.postTaxHourlyRate)

        // Salary CTC low-income proportional PF (< ₹1800)
        val lowCtc = SalaryCalculator.calculateFromCtc(annualCtc = 300_000.0, basicPctOfFixed = 40.0, pfMonthlyCap = 1_800.0)
        assertDoubleEquals(1_200.0, lowCtc.monthlyPf)

        // HRA all 3 exemption clauses (second = exemption: actual HRA smallest, rent-10% smallest, 40%/50% basic smallest)
        val hraActualSmallest = HraCalculator.calculate(100_000.0, 5_000.0, 30_000.0, true).second
        assertDoubleEquals(5_000.0, hraActualSmallest)
        val hraRentSmallest = HraCalculator.calculate(100_000.0, 40_000.0, 20_000.0, false).second
        assertDoubleEquals(10_000.0, hraRentSmallest)
        val hraMetroCapSmallest = HraCalculator.calculate(50_000.0, 40_000.0, 35_000.0, false).second
        assertDoubleEquals(20_000.0, hraMetroCapSmallest)

        // APY age clamping (< 18 -> 18, > 40 -> 40) and slab tie-break
        assertDoubleEquals(42.0, ApyCalculator.calculate(12.0, 1000.0).first)
        assertDoubleEquals(291.0, ApyCalculator.calculate(45.0, 1000.0).first)
        assertDoubleEquals(1000.0, ApyCalculator.calculate(25.0, 1500.0).third)
    }
}
