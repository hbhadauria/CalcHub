package com.hsb.calchub.domain.logic

import com.hsb.calchub.domain.learn.LearnSlugMapper
import com.hsb.calchub.domain.logic.loan.BuyVsRentCalculator
import com.hsb.calchub.domain.logic.retirement.FireCalculator
import com.hsb.calchub.domain.model.allCalculators
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Validates strict cross-platform mathematical parity across all 42 calculators against
 * the shared `test-vectors.json` schema synchronized with CalcHub Web.
 */
@RunWith(RobolectricTestRunner::class)
class SharedTestVectorsParityTest {

    private object Keys {
        const val INVESTED_AMOUNT = "investedAmount"
        const val ESTIMATED_RETURNS = "estimatedReturns"
        const val TOTAL_VALUE = "totalValue"
        const val EXPECTED_RETURN_RATE = "expectedReturnRate"
        const val TIME_PERIOD_YEARS = "timePeriodYears"
        const val TOTAL_INVESTMENT = "totalInvestment"
        const val INTEREST_RATE = "interestRate"
        const val YEARLY_DEPOSIT = "yearlyDeposit"
        const val MONTHLY_CONTRIBUTION = "monthlyContribution"
        const val INVESTMENT = "investment"
        const val YEARS = "years"
        const val INFLATION_RATE = "inflationRate"
        const val EXPECTED_RETURN_PCT = "expectedReturnPct"
        const val LOAN_AMOUNT = "loanAmount"
        const val TENURE_YEARS = "tenureYears"
        const val CURRENT_AGE = "currentAge"
        const val MONTHLY_EXPENSES = "monthlyExpenses"
        const val TOTAL_AMOUNT = "totalAmount"
        const val PRINCIPAL = "principal"
    }

    private fun loadTestVectorsJson(): JSONObject {
        val stream = javaClass.classLoader?.getResourceAsStream("test-vectors.json")
        if (stream != null) {
            return JSONObject(stream.bufferedReader().use { it.readText() })
        }
        val fallback = listOf(
            File("src/test/resources/test-vectors.json"),
            File("app/src/test/resources/test-vectors.json")
        ).firstOrNull { it.isFile }
            ?: error("Unable to locate test-vectors.json in test resources")
        return JSONObject(fallback.readText())
    }

    private fun Triple<Double, Double, Double>.toMap(
        firstKey: String,
        secondKey: String,
        thirdKey: String
    ): Map<String, Any> = mapOf(
        firstKey to first,
        secondKey to second,
        thirdKey to third
    )

    private fun Triple<Double, Double, Double>.toInvestmentMap(): Map<String, Any> =
        toMap(Keys.INVESTED_AMOUNT, Keys.ESTIMATED_RETURNS, Keys.TOTAL_VALUE)

    private fun evaluateInvestment(slug: String, input: JSONObject): Map<String, Any>? = when (slug) {
        "sip" -> CalculatorLogic.calculateSIP(
            input.getDouble("monthlyInvestment"),
            input.getDouble(Keys.EXPECTED_RETURN_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).toInvestmentMap()

        "step-up-sip" -> CalculatorLogic.calculateStepUpSIP(
            input.getDouble("initialMonthly"),
            input.getDouble("annualStepUpPct"),
            input.getDouble("annualReturnPct"),
            input.getInt(Keys.YEARS)
        ).let {
            mapOf(
                Keys.INVESTED_AMOUNT to it.investedAmount,
                Keys.ESTIMATED_RETURNS to it.estimatedReturns,
                Keys.TOTAL_VALUE to it.totalValue,
                "finalMonthlySip" to it.finalMonthlySip
            )
        }

        "lumpsum" -> CalculatorLogic.calculateLumpsum(
            input.getDouble(Keys.TOTAL_INVESTMENT),
            input.getDouble(Keys.EXPECTED_RETURN_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).toInvestmentMap()

        "fd" -> CalculatorLogic.calculateFD(
            input.getDouble(Keys.TOTAL_INVESTMENT),
            input.getDouble("rateOfInterest"),
            input.getDouble(Keys.TIME_PERIOD_YEARS),
            input.getInt("compoundingFrequency")
        ).toInvestmentMap()

        "ppf" -> CalculatorLogic.calculatePPF(
            input.getDouble("yearlyInvestment"),
            input.getDouble(Keys.INTEREST_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).toInvestmentMap()

        "rd" -> CalculatorLogic.calculateRD(
            input.getDouble("monthlyDeposit"),
            input.getDouble(Keys.INTEREST_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).toInvestmentMap()

        "ssy" -> CalculatorLogic.calculateSSY(
            input.getDouble(Keys.YEARLY_DEPOSIT),
            input.getDouble(Keys.INTEREST_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).toInvestmentMap()

        "epf" -> CalculatorLogic.calculateEPF(
            input.getDouble(Keys.MONTHLY_CONTRIBUTION),
            input.getDouble(Keys.INTEREST_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).toInvestmentMap()

        "nsc" -> CalculatorLogic.calculateNSC(
            input.getDouble(Keys.INVESTMENT),
            input.getDouble(Keys.INTEREST_RATE)
        ).toInvestmentMap()

        "swp" -> CalculatorLogic.calculateSWP(
            input.getDouble(Keys.TOTAL_INVESTMENT),
            input.getDouble("withdrawalPerMonth"),
            input.getDouble(Keys.EXPECTED_RETURN_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).toMap("initialInvestment", "totalWithdrawn", "finalBalance")

        "mf-returns" -> CalculatorLogic.calculateLumpsum(
            input.getDouble(Keys.TOTAL_INVESTMENT),
            input.getDouble(Keys.EXPECTED_RETURN_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS)
        ).let { base ->
            val absPct = if (base.first > 0.0) (base.second / base.first) * 100.0 else 0.0
            mapOf(
                Keys.INVESTED_AMOUNT to base.first,
                Keys.ESTIMATED_RETURNS to base.second,
                Keys.TOTAL_VALUE to base.third,
                "absoluteReturnPct" to absPct
            )
        }

        "goal-sip" -> CalculatorLogic.calculateGoalSIP(
            input.getDouble("targetCorpus"),
            input.getDouble(Keys.EXPECTED_RETURN_RATE),
            input.getDouble(Keys.TIME_PERIOD_YEARS),
            input.getDouble(Keys.INFLATION_RATE)
        ).let {
            mapOf(
                "requiredMonthlySip" to it.requiredMonthlySip,
                "inflationAdjustedTarget" to it.inflationAdjustedTarget,
                "totalInvested" to it.totalInvested,
                "wealthGain" to it.wealthGain
            )
        }

        "spend-vs-invest" -> CalculatorLogic.calculateSpendVsInvest(
            input.getDouble("monthlySpend"),
            input.getDouble(Keys.EXPECTED_RETURN_PCT),
            input.getDouble(Keys.YEARS),
            input.getDouble("inflationPct")
        ).let {
            mapOf(
                "totalSpent" to it.totalSpent,
                "futureValueIfInvested" to it.futureValueIfInvested,
                "opportunityCostGain" to it.opportunityCostGain,
                "inflationAdjustedValue" to it.inflationAdjustedValue
            )
        }

        else -> null
    }

    private fun evaluateLoan(slug: String, input: JSONObject): Map<String, Any>? = when (slug) {
        "emi", "home-loan-emi", "car-loan-emi" -> CalculatorLogic.calculateEMI(
            input.getDouble(Keys.LOAN_AMOUNT),
            input.getDouble(Keys.INTEREST_RATE),
            input.getDouble(Keys.TENURE_YEARS)
        ).toMap("monthlyEmi", "totalInterest", "totalPayable")

        "flat-vs-reducing" -> CalculatorLogic.calculateFlatVsReducing(
            input.getDouble(Keys.LOAN_AMOUNT),
            input.getDouble("flatRate"),
            input.getDouble(Keys.TENURE_YEARS)
        ).let { res ->
            val n = input.getDouble(Keys.TENURE_YEARS) * 12.0
            mapOf(
                "flatEmi" to res.first,
                "reducingEmi" to res.second,
                "monthlyDifference" to res.third,
                "totalSaved" to (res.third * n).coerceAtLeast(0.0)
            )
        }

        "loan-prepayment" -> CalculatorLogic.calculateLoanPrepayment(
            input.getDouble(Keys.LOAN_AMOUNT),
            input.getDouble(Keys.INTEREST_RATE),
            input.getDouble(Keys.TENURE_YEARS),
            input.getDouble("extraMonthlyPayment"),
            input.getDouble("lumpSumPrepayment"),
            input.getInt("lumpSumAtMonth")
        ).let {
            mapOf(
                "baseEmi" to it.baseEmi,
                "baseTotalInterest" to it.baseTotalInterest,
                "newTotalInterest" to it.newTotalInterest,
                "interestSaved" to it.interestSaved,
                "baseMonths" to it.baseMonths.toDouble(),
                "newMonths" to it.newMonths.toDouble(),
                "monthsSaved" to it.monthsSaved.toDouble()
            )
        }

        "credit-card-emi" -> CalculatorLogic.calculateCreditCardPayoff(
            input.getDouble("balance"),
            input.getDouble("annualInterestRate"),
            input.getDouble("monthlyPayment"),
            input.getDouble("minDuePercent")
        ).let {
            mapOf(
                "fixedMonths" to it.fixedMonths.toDouble(),
                "fixedTotalInterest" to it.fixedTotalInterest,
                "fixedTotalPaid" to it.fixedTotalPaid,
                "minDueMonths" to it.minDueMonths.toDouble(),
                "minDueTotalInterest" to it.minDueTotalInterest,
                "minDueTotalPaid" to it.minDueTotalPaid,
                "interestSaved" to it.interestSaved,
                "willPayOffFixed" to it.willPayOffFixed
            )
        }

        "buy-vs-rent" -> CalculatorLogic.calculateBuyVsRent(
            BuyVsRentCalculator.BuyVsRentInput(
                propertyPrice = input.getDouble("propertyPrice"),
                downPaymentPct = input.getDouble("downPaymentPct"),
                loanRatePct = input.getDouble("loanRatePct"),
                tenureYears = input.getInt(Keys.TENURE_YEARS),
                monthlyRent = input.getDouble("monthlyRent"),
                rentEscalationPct = input.getDouble("rentEscalationPct"),
                propertyAppreciationPct = input.getDouble("propertyAppreciationPct"),
                sipReturnPct = input.getDouble("sipReturnPct")
            )
        ).let {
            mapOf(
                "buyNetWealth" to it.buyNetWealth,
                "rentInvestNetWealth" to it.rentInvestNetWealth,
                "monthlyEmi" to it.monthlyEmi,
                "futurePropertyValue" to it.futurePropertyValue,
                "totalRentPaid" to it.totalRentPaid,
                "wealthDifference" to it.wealthDifference,
                "isBuyingBetter" to it.isBuyingBetter
            )
        }

        else -> null
    }

    private fun evaluateTax(slug: String, input: JSONObject): Map<String, Any>? = when (slug) {
        "income-tax" -> {
            val income = input.getDouble("annualIncome")
            val deductions = input.getDouble("deductions")
            val oldRes = CalculatorLogic.calculateIncomeTax(income, deductions)
            val newRes = CalculatorLogic.calculateIncomeTaxNewRegimeFy26(income)
            mapOf(
                "oldTaxPayable" to oldRes.second,
                "oldNetIncome" to oldRes.third,
                "newTaxPayable" to newRes.second,
                "newNetIncome" to newRes.third
            )
        }

        "gst" -> CalculatorLogic.calculateGST(
            input.getDouble("amount"),
            input.getDouble("gstRate"),
            input.getBoolean("isInclusive")
        ).toMap("baseAmount", "gstAmount", Keys.TOTAL_AMOUNT)

        "hra" -> CalculatorLogic.calculateHRA(
            input.getDouble("basicSalary"),
            input.getDouble("hraReceived"),
            input.getDouble("rentPaid"),
            input.getBoolean("isMetroCity")
        ).toMap("hraReceived", "exemptAmount", "taxableHra")

        "tds" -> CalculatorLogic.calculateTDS(
            input.getDouble("amount"),
            input.getDouble("tdsRate")
        ).toMap("grossAmount", "tdsDeducted", "netAmount")

        "capital-gains" -> CalculatorLogic.calculateCapitalGains(
            input.getDouble("purchaseValue"),
            input.getDouble("saleValue"),
            input.getInt("holdingMonths"),
            input.getBoolean("isEquity")
        ).let {
            mapOf(
                "capitalGain" to it.capitalGain,
                "taxableGain" to it.taxableGain,
                "totalTax" to it.totalTax,
                "netProceeds" to it.netProceeds,
                "isLongTerm" to it.isLongTerm,
                "baseRatePercent" to it.baseRatePercent
            )
        }

        "freelance-tax" -> CalculatorLogic.calculateFreelanceTax(
            input.getDouble("annualGrossReceipts"),
            input.getDouble("billableHoursPerWeek"),
            input.getInt("workingWeeksPerYear")
        ).let {
            mapOf(
                "grossReceipts" to it.grossReceipts,
                "presumptiveTaxableIncome" to it.presumptiveTaxableIncome,
                "estimatedTax" to it.estimatedTax,
                "effectiveTaxRatePct" to it.effectiveTaxRatePct,
                "annualTakeHome" to it.annualTakeHome,
                "monthlyTakeHome" to it.monthlyTakeHome,
                "postTaxHourlyRate" to it.postTaxHourlyRate,
                "taxSavedVsRegular" to it.taxSavedVsRegular,
                "exceeds44AdaLimit" to it.exceeds44AdaLimit
            )
        }

        else -> null
    }

    private fun evaluateRetirement(slug: String, input: JSONObject): Map<String, Any>? = when (slug) {
        "nps" -> CalculatorLogic.calculateNPS(
            input.getDouble(Keys.MONTHLY_CONTRIBUTION),
            input.getDouble(Keys.EXPECTED_RETURN_RATE),
            input.getDouble(Keys.CURRENT_AGE),
            input.getDouble("retirementAge")
        ).toInvestmentMap()

        "retirement" -> CalculatorLogic.calculateRetirement(
            input.getDouble(Keys.CURRENT_AGE),
            input.getDouble("retirementAge"),
            input.getDouble(Keys.MONTHLY_EXPENSES),
            input.getDouble(Keys.INFLATION_RATE),
            input.getDouble("expectedReturn")
        ).toMap("monthlySipRequired", "corpusNeeded", "futureAnnualExpenses")

        "gratuity" -> CalculatorLogic.calculateGratuity(
            input.getDouble("lastSalary"),
            input.getDouble("yearsOfService")
        ).toMap("totalGratuity", "taxExempt", "taxable")

        "apy" -> CalculatorLogic.calculateAPY(
            input.getDouble(Keys.CURRENT_AGE),
            input.getDouble("pensionAmount")
        ).toMap(Keys.MONTHLY_CONTRIBUTION, "totalContribution", "snappedPension")

        "fire" -> CalculatorLogic.calculateFire(
            FireCalculator.FireInput(
                currentAge = input.getDouble(Keys.CURRENT_AGE).roundToInt(),
                monthlyExpenses = input.getDouble(Keys.MONTHLY_EXPENSES),
                currentCorpus = input.getDouble("currentCorpus"),
                monthlySip = input.getDouble("monthlySip"),
                expectedReturnPct = input.getDouble(Keys.EXPECTED_RETURN_PCT),
                inflationPct = input.getDouble("inflationPct"),
                safeWithdrawalRatePct = input.getDouble("safeWithdrawalRatePct"),
                targetRetirementAge = input.getDouble("targetRetirementAge").roundToInt()
            )
        ).let {
            mapOf(
                "fireNumber" to it.fireNumber,
                "yearsToFire" to it.yearsToFire.toDouble(),
                "fireAge" to it.fireAge.toDouble(),
                "coastFireNumber" to it.coastFireNumber,
                "isCoastFireReached" to it.isCoastFireReached,
                "coastFireGap" to it.coastFireGap,
                "projectedCorpusAtFire" to it.projectedCorpusAtFire
            )
        }

        else -> null
    }

    private fun evaluateTrading(slug: String, input: JSONObject): Map<String, Any>? = when (slug) {
        "brokerage" -> evaluateBrokerageVector(input)

        "stock-average" -> CalculatorLogic.calculateStockAverage(
            input.getDouble("firstQuantity"),
            input.getDouble("firstPrice"),
            input.getDouble("secondQuantity"),
            input.getDouble("secondPrice")
        ).toMap("totalQuantity", "averagePrice", Keys.TOTAL_INVESTMENT)

        "cagr" -> CalculatorLogic.calculateCAGR(
            input.getDouble("initialValue"),
            input.getDouble("finalValue"),
            input.getDouble(Keys.YEARS)
        ).toMap("cagrPct", "totalReturnPct", "absoluteProfit")

        "xirr" -> {
            val invArr = input.getJSONArray("investments")
            val investments = List(invArr.length()) { idx -> invArr.getDouble(idx) }
            CalculatorLogic.calculateXIRR(investments, input.getDouble("returns"))
                .toMap("totalInvested", "profit", "returnPct")
        }

        "margin" -> evaluateMarginVector(input)

        else -> null
    }

    private fun evaluateBrokerageVector(input: JSONObject): Map<String, Any> {
        val tv = input.getDouble("tradeValue")
        val rate = input.getDouble("brokerageRate")
        val isIntraday = input.getBoolean("isIntraday")
        val res = CalculatorLogic.calculateBrokerage(tv, rate, isIntraday)
        val valid = tv > 0.0 && rate >= 0.0
        val brok = if (valid) tv * (rate / 100.0) else 0.0
        val stt = if (valid) (if (isIntraday) tv * 0.00025 else tv * 0.001) else 0.0
        return mapOf(
            "tradeValue" to res.first,
            "brokerage" to brok,
            "stt" to stt,
            "totalCharges" to res.second,
            "netValue" to res.third
        )
    }

    private fun evaluateMarginVector(input: JSONObject): Map<String, Any> {
        val qty = input.getDouble("quantity")
        val price = input.getDouble("price")
        val levInput = input.getDouble("leverage")
        val res = CalculatorLogic.calculateMargin(qty, price, levInput)
        val lev = if (qty > 0.0 && price > 0.0 && levInput > 0.0) levInput else 0.0
        return mapOf(
            "marginRequired" to res.first,
            "totalExposure" to res.second,
            "leverage" to lev
        )
    }

    private fun evaluateOther(slug: String, input: JSONObject): Map<String, Any>? = when (slug) {
        "simple-interest" -> CalculatorLogic.calculateSimpleInterest(
            input.getDouble(Keys.PRINCIPAL),
            input.getDouble("rate"),
            input.getDouble("timeYears")
        ).toMap(Keys.PRINCIPAL, "interest", Keys.TOTAL_AMOUNT)

        "compound-interest" -> CalculatorLogic.calculateCompoundInterest(
            input.getDouble(Keys.PRINCIPAL),
            input.getDouble("rate"),
            input.getDouble("timeYears"),
            input.getInt("compoundingFrequency")
        ).toMap(Keys.PRINCIPAL, "interest", Keys.TOTAL_AMOUNT)

        "salary" -> CalculatorLogic.calculateSalaryFromCtc(
            input.getDouble("annualCtc"),
            input.getDouble("variableBonusPct"),
            input.getDouble("basicPctOfFixed"),
            input.getDouble("pfMonthlyCap"),
            input.getDouble("monthlyProfTax")
        ).let {
            mapOf(
                "annualCtc" to it.annualCtc,
                "monthlyGross" to it.monthlyGross,
                "monthlyPf" to it.monthlyPf,
                "monthlyProfTax" to it.monthlyProfTax,
                "monthlyIncomeTax" to it.monthlyIncomeTax,
                "monthlyInHand" to it.monthlyInHand,
                "annualInHand" to it.annualInHand
            )
        }

        "inflation" -> CalculatorLogic.calculateInflation(
            input.getDouble("currentPrice"),
            input.getDouble(Keys.INFLATION_RATE),
            input.getDouble(Keys.YEARS)
        ).toMap("currentPrice", "costIncrease", "futurePrice")

        "post-office-mis" -> CalculatorLogic.calculatePostOfficeMIS(
            input.getDouble(Keys.INVESTMENT),
            input.getDouble(Keys.INTEREST_RATE)
        ).toMap(Keys.INVESTMENT, "monthlyIncome", "totalIncome5Years")

        "scss" -> CalculatorLogic.calculateSCSS(
            input.getDouble(Keys.INVESTMENT),
            input.getDouble(Keys.INTEREST_RATE)
        ).let { res ->
            mapOf(
                Keys.INVESTMENT to res.first,
                "quarterlyInterest" to (res.second / 20.0),
                "totalInterest5Years" to res.second,
                "maturityValue" to res.third
            )
        }

        else -> null
    }

    private fun evaluateVector(slug: String, input: JSONObject): Map<String, Any> =
        evaluateInvestment(slug, input)
            ?: evaluateLoan(slug, input)
            ?: evaluateTax(slug, input)
            ?: evaluateRetirement(slug, input)
            ?: evaluateTrading(slug, input)
            ?: evaluateOther(slug, input)
            ?: error("Unhandled slug in SharedTestVectorsParityTest: $slug")

    private fun assertCaseMatches(slug: String, tc: JSONObject, tolerance: Double) {
        val caseName = tc.getString("name")
        val input = tc.getJSONObject("input")
        val expected = tc.getJSONObject("expected")
        val actual = evaluateVector(slug, input)

        for (field in expected.keys()) {
            val expVal = expected.get(field)
            val actVal = actual[field]
                ?: error("Missing field '$field' in Android result for $slug [$caseName]")
            if (expVal is Boolean) {
                assertEquals("$slug [$caseName] -> $field", expVal, actVal)
            } else {
                val expNum = (expVal as Number).toDouble()
                val actNum = (actVal as Number).toDouble()
                assertTrue(
                    "$slug [$caseName] -> $field: expected $expNum, got $actNum",
                    actNum.isFinite() && abs(actNum - expNum) <= tolerance
                )
            }
        }
    }

    @Test
    fun all42Calculators_matchSharedTestVectorsWithinTolerance() {
        val root = loadTestVectorsJson()
        val tolerance = root.getDouble("tolerance")
        val vectorsObj = root.getJSONObject("vectors")

        val catalogSlugs = allCalculators.map { LearnSlugMapper.routeToSlug(it.route) }.toSet()
        val vectorSlugs = vectorsObj.keys().asSequence().toSet()
        assertEquals("Expected all 42 calculators in test-vectors.json", 42, catalogSlugs.size)
        assertEquals("Shared test-vectors.json slugs must match Android 42 calculators", catalogSlugs, vectorSlugs)

        for (slug in catalogSlugs.sorted()) {
            val cases = vectorsObj.getJSONArray(slug)
            assertTrue("Expected at least 2 cases for $slug", cases.length() >= 2)
            for (i in 0 until cases.length()) {
                assertCaseMatches(slug, cases.getJSONObject(i), tolerance)
            }
        }
    }
}
