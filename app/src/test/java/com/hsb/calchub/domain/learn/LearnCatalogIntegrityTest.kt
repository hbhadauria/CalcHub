package com.hsb.calchub.domain.learn

import com.hsb.calchub.data.learn.LearnCatalogLoader
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.domain.logic.retirement.FireCalculator
import com.hsb.calchub.domain.model.allCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Verifies cross-platform integrity between `app/src/main/assets/learn.json`, Android's 42-calculator
 * registry (`allCalculators`), and Android `CalculatorLogic` math for every Mission and Guess challenge.
 */
@RunWith(RobolectricTestRunner::class)
class LearnCatalogIntegrityTest {

    private fun loadBundledCatalog(): LearnCatalog {
        val candidates = listOf(
            File("src/main/assets/learn.json"),
            File("app/src/main/assets/learn.json")
        )
        val assetFile = candidates.firstOrNull { it.isFile }
            ?: error("Unable to locate app/src/main/assets/learn.json from ${File(".").absolutePath}")
        return LearnCatalogLoader.parseJson(assetFile.readText())
    }

    private fun evaluateForSlug(slug: String, inputs: Map<String, Double>): Pair<Double, Double> {
        fun v(key: String, def: Double = 0.0): Double = inputs[key] ?: def
        return when (slug) {
            "sip" -> {
                val res = CalculatorLogic.calculateSIP(v("monthly"), v("rate"), v("years"))
                res.third to res.second
            }
            "step-up-sip" -> {
                val res = CalculatorLogic.calculateStepUpSIP(v("monthly"), v("stepUp"), v("rate"), v("years").roundToInt())
                res.totalValue to res.estimatedReturns
            }
            "goal-sip" -> {
                val res = CalculatorLogic.calculateGoalSIP(v("target"), v("rate"), v("years"), v("inflation"))
                res.requiredMonthlySip to res.wealthGain
            }
            "spend-vs-invest" -> {
                val res = CalculatorLogic.calculateSpendVsInvest(v("monthly"), v("rate"), v("years"), v("inflation"))
                res.futureValueIfInvested to res.opportunityCostGain
            }
            "home-loan-emi" -> {
                val res = CalculatorLogic.calculateHomeLoanEMI(v("principal"), v("rate"), v("years"))
                res.first to res.second
            }
            "loan-prepayment" -> {
                val res = CalculatorLogic.calculateLoanPrepayment(
                    loanAmount = v("principal"),
                    interestRate = v("rate"),
                    tenureYears = v("years"),
                    extraMonthlyPayment = v("extra"),
                    lumpSumPrepayment = v("lump")
                )
                res.interestSaved to res.newTotalInterest
            }
            "credit-card-emi" -> {
                val res = CalculatorLogic.calculateCreditCardPayoff(v("balance"), v("rate"), v("payment"))
                res.interestSaved to res.fixedTotalInterest
            }
            "income-tax" -> {
                val oldTax = CalculatorLogic.calculateIncomeTax(v("income"), v("deductions")).second
                val newTax = CalculatorLogic.calculateIncomeTaxNewRegimeFy26(v("income")).second
                minOf(oldTax, newTax) to 0.0
            }
            "capital-gains" -> {
                val res = CalculatorLogic.calculateCapitalGains(
                    purchaseValue = v("buy"),
                    saleValue = v("sell"),
                    holdingMonths = v("months").roundToInt(),
                    isEquity = v("equity", 1.0) > 0.5
                )
                res.totalTax to 0.0
            }
            "fire" -> {
                val res = CalculatorLogic.calculateFire(
                    FireCalculator.FireInput(
                        currentAge = v("age", 30.0).roundToInt(),
                        monthlyExpenses = v("expense"),
                        currentCorpus = v("corpus"),
                        monthlySip = v("sip"),
                        expectedReturnPct = v("rate"),
                        inflationPct = v("inflation"),
                        safeWithdrawalRatePct = 4.0
                    )
                )
                res.fireNumber to 0.0
            }
            "cagr" -> {
                val res = CalculatorLogic.calculateCAGR(v("initial"), v("final"), v("years"))
                res.first to res.third
            }
            "inflation" -> {
                val res = CalculatorLogic.calculateInflation(v("price"), v("rate"), v("years"))
                res.third to res.second
            }
            "flat-vs-reducing" -> {
                val res = CalculatorLogic.calculateFlatVsReducing(v("principal"), v("rate"), v("years"))
                (res.first - res.second) to res.second
            }
            else -> error("Unhandled calcSlug in LearnCatalogIntegrityTest: $slug")
        }
    }

    @Test
    fun catalogCoversAll42CalculatorsAndValidPlaybookReferences() {
        val catalog = loadBundledCatalog()
        assertEquals(6, catalog.ranks.size)
        assertEquals(6, catalog.medals.size)
        assertEquals(5, catalog.playbooks.size)
        assertEquals(10, catalog.guesses.size)
        assertEquals(12, catalog.myths.size)
        assertEquals(12, catalog.missions.size)
        assertEquals(42, catalog.insights.size)

        val routes = allCalculators.map { it.route }.toSet()
        assertEquals(42, routes.size)
        val insightRoutes = catalog.insights.map { LearnSlugMapper.slugToRoute(it.calcSlug) }.toSet()
        assertEquals(routes, insightRoutes)

        val missionIds = catalog.missions.map { it.id }.toSet()
        val guessIds = catalog.guesses.map { it.id }.toSet()
        val mythIds = catalog.myths.map { it.id }.toSet()
        val insightSlugs = catalog.insights.map { it.calcSlug }.toSet()

        catalog.playbooks.forEach { pb ->
            assertEquals(4, pb.steps.size)
            pb.steps.forEach { step ->
                val exists = when (step.kind) {
                    PlaybookStepKind.INSIGHT -> insightSlugs.contains(step.refId)
                    PlaybookStepKind.MISSION -> missionIds.contains(step.refId)
                    PlaybookStepKind.GUESS -> guessIds.contains(step.refId)
                    PlaybookStepKind.MYTH -> mythIds.contains(step.refId)
                }
                assertTrue("Broken playbook ref ${pb.id} -> ${step.kind}:${step.refId}", exists)
            }
        }
    }

    @Test
    fun all12Missions_startUnsolved_andSolveWithHintUnderAndroidLogic() {
        val catalog = loadBundledCatalog()
        assertEquals(12, catalog.missions.size)
        catalog.missions.forEach { mission ->
            val (startPrimary, startSecondary) = evaluateForSlug(mission.calcSlug, mission.startInputs)
            val startEval = LearnEngine.evaluateMission(
                mission = mission,
                primaryValue = startPrimary,
                donutSecondary = startSecondary
            )
            assertFalse("Mission ${mission.id} should start unsolved", startEval.solved)

            val (hintPrimary, hintSecondary) = evaluateForSlug(mission.calcSlug, mission.hint.applyInputs)
            val hintEval = LearnEngine.evaluateMission(
                mission = mission,
                primaryValue = hintPrimary,
                donutSecondary = hintSecondary
            )
            assertTrue(
                "Mission ${mission.id} hint failed to solve (primary=$hintPrimary, secondary=$hintSecondary, target=${mission.target})",
                hintEval.solved
            )
        }
    }

    @Test
    fun all10Guesses_matchAndroidCalculatorLogicWithinTwoPercent() {
        val catalog = loadBundledCatalog()
        assertEquals(10, catalog.guesses.size)
        catalog.guesses.forEach { guess ->
            val (computedPrimary, computedSecondary) = evaluateForSlug(guess.calcSlug, guess.inputs)
            val actualComputed = if (guess.metric == LearnMetricKey.DONUT_SECONDARY) computedSecondary else computedPrimary
            val relDiff = abs(actualComputed - guess.actualValue) / kotlin.math.max(1.0, abs(guess.actualValue))
            assertTrue(
                "Guess ${guess.id} mismatch: expected~=${guess.actualValue}, android=$actualComputed",
                relDiff <= 0.02
            )
        }
    }
}
