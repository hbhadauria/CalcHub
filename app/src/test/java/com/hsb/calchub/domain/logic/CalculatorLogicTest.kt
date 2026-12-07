package com.hsb.calchub.domain.logic

import com.hsb.calchub.domain.logic.loan.BuyVsRentCalculator
import com.hsb.calchub.domain.logic.retirement.FireCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Tests all [CalculatorLogic] facade wrappers, default arguments, and parity against shared
 * cross-platform test vectors (`CalcHub-Web/shared/test-vectors.json`).
 */
class CalculatorLogicTest {

    private fun assertDoubleEquals(expected: Double, actual: Double, delta: Double = 0.01) {
        assertTrue(
            "Expected $expected but got $actual (diff=${abs(expected - actual)})",
            actual.isFinite() && abs(expected - actual) < delta
        )
    }

    private fun assertTripleEquals(
        expectedFirst: Double,
        expectedSecond: Double,
        expectedThird: Double,
        actual: Triple<Double, Double, Double>,
        delta: Double = 0.01
    ) {
        assertDoubleEquals(expectedFirst, actual.first, delta)
        assertDoubleEquals(expectedSecond, actual.second, delta)
        assertDoubleEquals(expectedThird, actual.third, delta)
    }

    // --- Cross-platform parity vectors (CalcHub-Web/shared/test-vectors.json) ---

    @Test
    fun parityTestVectors_sip() {
        assertTripleEquals(1200000.0, 1123390.76, 2323390.76, CalculatorLogic.calculateSIP(10000.0, 12.0, 10.0))
        assertTripleEquals(300000.0, 0.0, 300000.0, CalculatorLogic.calculateSIP(5000.0, 0.0, 5.0))
    }

    @Test
    fun parityTestVectors_lumpsum() {
        assertTripleEquals(100000.0, 76234.17, 176234.17, CalculatorLogic.calculateLumpsum(100000.0, 12.0, 5.0))
        assertTripleEquals(100000.0, 0.0, 100000.0, CalculatorLogic.calculateLumpsum(100000.0, 12.0, 0.0))
    }

    @Test
    fun parityTestVectors_fd() {
        assertTripleEquals(100000.0, 41477.82, 141477.82, CalculatorLogic.calculateFD(100000.0, 7.0, 5.0, 4))
        assertTripleEquals(50000.0, 0.0, 50000.0, CalculatorLogic.calculateFD(50000.0, 0.0, 3.0, 4))
    }

    @Test
    fun parityTestVectors_emi() {
        assertTripleEquals(21247.04, 274822.68, 1274822.68, CalculatorLogic.calculateEMI(1000000.0, 10.0, 5.0))
        assertTripleEquals(10000.0, 0.0, 120000.0, CalculatorLogic.calculateEMI(120000.0, 0.0, 1.0))
    }

    @Test
    fun parityTestVectors_cagr() {
        assertTripleEquals(14.87, 100.0, 100000.0, CalculatorLogic.calculateCAGR(100000.0, 200000.0, 5.0))
    }

    @Test
    fun parityTestVectors_simpleInterest() {
        assertTripleEquals(100000.0, 30000.0, 130000.0, CalculatorLogic.calculateSimpleInterest(100000.0, 6.0, 5.0))
    }

    @Test
    fun parityTestVectors_compoundInterest() {
        assertTripleEquals(100000.0, 61051.0, 161051.0, CalculatorLogic.calculateCompoundInterest(100000.0, 10.0, 5.0, 1))
        assertTripleEquals(100000.0, 17165.94, 117165.94, CalculatorLogic.calculateCompoundInterest(100000.0, 8.0, 2.0, 4))
    }

    // --- All remaining CalculatorLogic facade wrappers & defaults ---

    @Test
    fun facadeWrappers_investmentCalculators() {
        val stepUp = CalculatorLogic.calculateStepUpSIP(10_000.0, 10.0, 12.0, 15)
        assertTrue(stepUp.totalValue > CalculatorLogic.calculateSIP(10_000.0, 12.0, 15.0).third)

        val fdDefault = CalculatorLogic.calculateFD(100_000.0, 7.0, 5.0)
        assertDoubleEquals(141_477.82, fdDefault.third)

        val ppfDefault = CalculatorLogic.calculatePPF(150_000.0, 7.1)
        assertDoubleEquals(150_000.0 * 15, ppfDefault.first)
        assertTrue(ppfDefault.second > 0.0)

        val rd = CalculatorLogic.calculateRD(5_000.0, 6.5, 5.0)
        assertDoubleEquals(300_000.0, rd.first)
        assertTrue(rd.third > rd.first)

        val nscDefault = CalculatorLogic.calculateNSC(100_000.0)
        assertDoubleEquals(100_000.0, nscDefault.first)
        assertTrue(nscDefault.third > 140_000.0)

        val epfDefault = CalculatorLogic.calculateEPF(10_000.0, timePeriodYears = 20.0)
        assertDoubleEquals(10_000.0 * 240, epfDefault.first)
        assertTrue(epfDefault.second > 0.0)

        val ssyDefault = CalculatorLogic.calculateSSY(100_000.0)
        assertDoubleEquals(1_500_000.0, ssyDefault.first)
        assertTrue(ssyDefault.third > ssyDefault.first)

        val swp = CalculatorLogic.calculateSWP(1_000_000.0, 6_000.0, 8.0, 5.0)
        assertDoubleEquals(360_000.0, swp.second)
        assertTrue(swp.third > 0.0)

        val goalSip = CalculatorLogic.calculateGoalSIP(1_000_000.0, 12.0, 10.0)
        assertTrue(goalSip.requiredMonthlySip > 0.0)

        val spendVsInvest = CalculatorLogic.calculateSpendVsInvest(5_000.0, 12.0, 10.0, 6.0)
        assertDoubleEquals(600_000.0, spendVsInvest.totalSpent)
        assertTrue(spendVsInvest.futureValueIfInvested > spendVsInvest.inflationAdjustedValue)
    }

    @Test
    fun facadeWrappers_loanAndRetirementCalculators() {
        val emi = CalculatorLogic.calculateEMI(1_000_000.0, 10.0, 5.0)
        val homeEmi = CalculatorLogic.calculateHomeLoanEMI(1_000_000.0, 10.0, 5.0)
        val carEmi = CalculatorLogic.calculateCarLoanEMI(1_000_000.0, 10.0, 5.0)
        assertEquals(emi, homeEmi)
        assertEquals(emi, carEmi)

        val flatVsReducing = CalculatorLogic.calculateFlatVsReducing(500_000.0, 10.0, 3.0)
        assertTrue(flatVsReducing.first > flatVsReducing.second)
        assertDoubleEquals(flatVsReducing.first - flatVsReducing.second, flatVsReducing.third)

        val prepay = CalculatorLogic.calculateLoanPrepayment(1_000_000.0, 9.0, 10.0, 2_000.0, 50_000.0)
        assertTrue(prepay.interestSaved > 0.0)

        val card = CalculatorLogic.calculateCreditCardPayoff(50_000.0, 36.0, 5_000.0)
        assertTrue(card.willPayOffFixed)

        val buyVsRent = CalculatorLogic.calculateBuyVsRent(
            BuyVsRentCalculator.BuyVsRentInput(
                propertyPrice = 8_000_000.0,
                downPaymentPct = 20.0,
                loanRatePct = 8.5,
                tenureYears = 20,
                monthlyRent = 25_000.0,
                rentEscalationPct = 5.0,
                propertyAppreciationPct = 6.0,
                sipReturnPct = 12.0
            )
        )
        assertTrue(buyVsRent.monthlyEmi > 0.0)

        val nps = CalculatorLogic.calculateNPS(5_000.0, 10.0, 30.0)
        assertDoubleEquals(5_000.0 * 360, nps.first)
        assertTrue(nps.third > nps.first)

        val retirement = CalculatorLogic.calculateRetirement(30.0, 60.0, 50_000.0)
        assertTrue(retirement.second > 0.0)

        val apy = CalculatorLogic.calculateAPY(25.0)
        assertDoubleEquals(376.0, apy.first)
        assertDoubleEquals(5000.0, apy.third)

        val gratuity = CalculatorLogic.calculateGratuity(80_000.0, 10.0)
        assertTrue(gratuity.first > 400_000.0)

        val fire = CalculatorLogic.calculateFire(
            FireCalculator.FireInput(
                currentAge = 30,
                monthlyExpenses = 50_000.0,
                currentCorpus = 1_000_000.0,
                monthlySip = 40_000.0,
                expectedReturnPct = 12.0,
                inflationPct = 6.0
            )
        )
        assertTrue(fire.fireNumber > 0.0)
    }

    @Test
    fun facadeWrappers_taxTradingAndOtherCalculators() {
        val oldTax = CalculatorLogic.calculateIncomeTax(1_200_000.0, 150_000.0)
        assertTrue(oldTax.second > 0.0)

        val fy26Tax = CalculatorLogic.calculateIncomeTaxNewRegimeFy26(1_800_000.0)
        assertDoubleEquals(150_800.0, fy26Tax.second, 1.0)

        val hra = CalculatorLogic.calculateHRA(60_000.0, 25_000.0, 22_000.0, isMetroCity = true)
        assertDoubleEquals(25_000.0, hra.first)
        assertDoubleEquals(16_000.0, hra.second)
        assertDoubleEquals(9_000.0, hra.third)

        val gst = CalculatorLogic.calculateGST(1000.0)
        assertDoubleEquals(180.0, gst.second)
        assertDoubleEquals(1180.0, gst.third)

        val tds = CalculatorLogic.calculateTDS(100_000.0)
        assertDoubleEquals(10_000.0, tds.second)
        assertDoubleEquals(90_000.0, tds.third)

        val capitalGains = CalculatorLogic.calculateCapitalGains(300_000.0, 550_000.0, 18, isEquity = true)
        assertDoubleEquals(16_250.0, capitalGains.totalTax)

        val freelance = CalculatorLogic.calculateFreelanceTax(2_000_000.0)
        assertFalse(freelance.exceeds44AdaLimit)
        assertTrue(freelance.annualTakeHome > 0.0)

        val brokerage = CalculatorLogic.calculateBrokerage(100_000.0)
        assertTrue(brokerage.second > 0.0)

        val margin = CalculatorLogic.calculateMargin(100.0, 500.0)
        assertDoubleEquals(10_000.0, margin.first)

        val stockAvg = CalculatorLogic.calculateStockAverage(10.0, 100.0, 10.0, 200.0)
        assertDoubleEquals(20.0, stockAvg.first)
        assertDoubleEquals(150.0, stockAvg.second)
        assertDoubleEquals(3_000.0, stockAvg.third)

        val xirr = CalculatorLogic.calculateXIRR(listOf(50_000.0, 50_000.0), 120_000.0)
        assertDoubleEquals(100_000.0, xirr.first)
        assertDoubleEquals(20_000.0, xirr.second)
        assertDoubleEquals(20.0, xirr.third)

        val ciDefault = CalculatorLogic.calculateCompoundInterest(100_000.0, 10.0, 2.0)
        assertDoubleEquals(121_000.0, ciDefault.third)

        val salary = CalculatorLogic.calculateSalary(50_000.0, 20_000.0, 10_000.0, 1_800.0)
        assertDoubleEquals(78_000.0, salary.third)

        val ctc = CalculatorLogic.calculateSalaryFromCtc(1_200_000.0)
        assertTrue(ctc.monthlyInHand > 0.0)

        val inflation = CalculatorLogic.calculateInflation(100.0, 6.0, 10.0)
        assertTrue(inflation.third > 170.0)
        val discounted = CalculatorLogic.adjustForInflation(100_000.0, 6.0, 10.0)
        assertDoubleEquals(55_839.48, discounted, 1.0)

        val mis = CalculatorLogic.calculatePostOfficeMIS(900_000.0)
        assertDoubleEquals(900_000.0, mis.first)
        assertDoubleEquals(5_550.0, mis.second)

        val scss = CalculatorLogic.calculateSCSS(1_500_000.0)
        assertDoubleEquals(1_500_000.0, scss.first)
        assertDoubleEquals(615_000.0, scss.second)
    }
}
