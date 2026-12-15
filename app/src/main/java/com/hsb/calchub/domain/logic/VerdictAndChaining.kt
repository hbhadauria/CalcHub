package com.hsb.calchub.domain.logic

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

@Immutable
data class ChainedNextStep(
    val targetRoute: String,
    val title: String,
    val subtitle: String,
    val prefillInputs: Map<String, Double> = emptyMap()
)

@Immutable
data class VerdictCardData(
    val calculatorTitle: String,
    val categoryLabel: String,
    val verdictHeadline: String,
    val primaryLabel: String,
    val primaryValue: String,
    val kpis: List<Pair<String, String>>
)

/**
 * Pure-Kotlin outcome summaries and contextual calculator chaining across CalcHub routes.
 */
object VerdictAndChaining {

    private const val ROUTE_HOME_LOAN = "home_loan_emi"
    private const val ROUTE_LOAN_PREPAYMENT = "loan_prepayment"
    private const val ROUTE_INCOME_TAX = "income_tax"
    private const val ROUTE_SALARY = "salary"
    private const val KEY_MONTHLY = "monthly"
    private const val KEY_RATE = "rate"
    private const val KEY_YEARS = "years"
    private const val KEY_PRINCIPAL = "principal"
    private const val KEY_EXTRA = "extra"
    private const val KEY_LUMP = "lump"
    private const val KEY_STEP_UP = "stepUp"
    private const val KEY_PRIMARY = "primary"
    private const val KEY_INCOME = "income"
    private const val KEY_CTC = "ctc"
    private const val DEFAULT_SIP_RATE = 12.0
    private const val DEFAULT_SIP_YEARS = 15.0

    fun defaultVerdictHeadline(
        calculatorId: String,
        calculatorName: String,
        subtitle: String
    ): String = when (calculatorId) {
        "sip" -> "Project monthly compounding wealth and compare long-term returns."
        ROUTE_HOME_LOAN -> "Compare monthly EMI outflow and interest saved with +1 extra EMI/yr."
        ROUTE_INCOME_TAX -> "Compare FY26 New Regime vs. Old Regime tax liability side by side."
        ROUTE_SALARY -> "Estimate monthly take-home pay after PF, professional tax, and FY26 tax."
        "fire" -> "Find your financial independence target and Coast-FIRE timeline."
        else -> "$calculatorName — $subtitle"
    }

    fun chainedStepsFor(
        calculatorId: String,
        currentInputs: Map<String, Double> = emptyMap()
    ): List<ChainedNextStep> = when (calculatorId) {
        "sip", "step_up_sip", "lumpsum", "ppf", "fd", "mf_returns" ->
            investmentChains(calculatorId, currentInputs)
        ROUTE_HOME_LOAN, "emi", "car_loan_emi", ROUTE_LOAN_PREPAYMENT, "credit_card_emi" ->
            loanChains(calculatorId, currentInputs)
        ROUTE_INCOME_TAX, ROUTE_SALARY, "freelance_tax" ->
            taxAndIncomeChains(calculatorId, currentInputs)
        "fire", "retirement", "spend_vs_invest" ->
            goalAndPlanningChains(calculatorId, currentInputs)
        else -> emptyList()
    }

    private fun investmentChains(
        calculatorId: String,
        inputs: Map<String, Double>
    ): List<ChainedNextStep> {
        if (calculatorId == "sip") {
            val monthly = (inputs[KEY_MONTHLY] ?: 10_000.0).coerceIn(500.0, 100_000.0)
            val rate = (inputs[KEY_RATE] ?: DEFAULT_SIP_RATE).coerceIn(1.0, 30.0)
            val years = (inputs[KEY_YEARS] ?: DEFAULT_SIP_YEARS).coerceIn(1.0, 40.0)
            return listOf(
                ChainedNextStep(
                    targetRoute = "step_up_sip",
                    title = "Add +10% Annual Step-Up",
                    subtitle = "See how salary-linked annual top-ups grow your corpus.",
                    prefillInputs = mapOf(
                        KEY_MONTHLY to monthly,
                        KEY_STEP_UP to 10.0,
                        KEY_RATE to rate,
                        KEY_YEARS to years
                    )
                ),
                ChainedNextStep(
                    targetRoute = "fire",
                    title = "Check FIRE Timeline",
                    subtitle = "See how soon this monthly SIP hits independence.",
                    prefillInputs = mapOf("sip" to monthly, KEY_RATE to rate)
                )
            )
        }
        val corpus = (inputs[KEY_PRIMARY] ?: 2_000_000.0).coerceIn(200_000.0, 10_000_000.0)
        val withdrawal = ((corpus * 0.005) / 1000.0).roundToInt().times(1000.0).coerceIn(5_000.0, 100_000.0)
        return listOf(
            ChainedNextStep(
                targetRoute = "swp",
                title = "Plan Monthly SWP Drawdown",
                subtitle = "Test how long this projected corpus sustains payouts.",
                prefillInputs = mapOf(
                    KEY_PRINCIPAL to corpus,
                    "withdrawal" to withdrawal,
                    KEY_RATE to 8.0,
                    KEY_YEARS to DEFAULT_SIP_YEARS
                )
            )
        )
    }

    private fun loanChains(
        calculatorId: String,
        inputs: Map<String, Double>
    ): List<ChainedNextStep> {
        val principal = (inputs[KEY_PRINCIPAL] ?: 5_000_000.0).coerceIn(100_000.0, 50_000_000.0)
        val rate = (inputs[KEY_RATE] ?: 8.5).coerceIn(5.0, 20.0)
        val years = (inputs[KEY_YEARS] ?: 20.0).coerceIn(1.0, 30.0)
        return when (calculatorId) {
            ROUTE_HOME_LOAN -> listOf(
                ChainedNextStep(
                    targetRoute = ROUTE_LOAN_PREPAYMENT,
                    title = "Simulate Extra Prepayments",
                    subtitle = "Apply extra monthly or lump-sum payments to cut interest.",
                    prefillInputs = mapOf(
                        KEY_PRINCIPAL to principal,
                        KEY_RATE to rate,
                        KEY_YEARS to years,
                        KEY_EXTRA to 5_000.0,
                        KEY_LUMP to 100_000.0
                    )
                ),
                ChainedNextStep(
                    targetRoute = "buy_vs_rent",
                    title = "Compare Buying vs. Renting",
                    subtitle = "Test renting plus SIP against owning at this loan rate.",
                    prefillInputs = mapOf(
                        "price" to (principal * 1.25).coerceIn(2_000_000.0, 50_000_000.0),
                        "loanRate" to rate,
                        KEY_YEARS to years.coerceIn(5.0, 30.0)
                    )
                )
            )
            "emi", "car_loan_emi" -> listOf(
                ChainedNextStep(
                    targetRoute = ROUTE_LOAN_PREPAYMENT,
                    title = "Test Loan Prepayment Savings",
                    subtitle = "See how extra monthly payments shorten this loan.",
                    prefillInputs = mapOf(
                        KEY_PRINCIPAL to principal,
                        KEY_RATE to rate,
                        KEY_YEARS to years,
                        KEY_EXTRA to 3_000.0,
                        KEY_LUMP to 50_000.0
                    )
                ),
                ChainedNextStep(
                    targetRoute = "flat_vs_reducing",
                    title = "Check Flat vs. Reducing Rate",
                    subtitle = "Compare flat dealer quotes against reducing balance.",
                    prefillInputs = mapOf(
                        KEY_PRINCIPAL to principal.coerceIn(10_000.0, 10_000_000.0),
                        KEY_RATE to rate,
                        KEY_YEARS to years
                    )
                )
            )
            ROUTE_LOAN_PREPAYMENT -> listOf(
                ChainedNextStep(
                    targetRoute = "sip",
                    title = "Compare vs. Investing in SIP",
                    subtitle = "Check if investing extra monthly cash beats loan rate.",
                    prefillInputs = mapOf(
                        KEY_MONTHLY to (inputs[KEY_EXTRA] ?: 5_000.0).coerceIn(500.0, 100_000.0),
                        KEY_RATE to DEFAULT_SIP_RATE,
                        KEY_YEARS to years
                    )
                )
            )
            else -> listOf(
                ChainedNextStep(
                    targetRoute = "sip",
                    title = "Redirect Freed Payment to SIP",
                    subtitle = "Turn debt payoff cashflow into compounding wealth.",
                    prefillInputs = mapOf(
                        KEY_MONTHLY to (inputs["payment"] ?: 10_000.0).coerceIn(500.0, 100_000.0),
                        KEY_RATE to DEFAULT_SIP_RATE,
                        KEY_YEARS to 10.0
                    )
                )
            )
        }
    }

    private fun taxAndIncomeChains(
        calculatorId: String,
        inputs: Map<String, Double>
    ): List<ChainedNextStep> = when (calculatorId) {
        ROUTE_INCOME_TAX -> {
            val income = (inputs[KEY_INCOME] ?: 1_800_000.0).coerceIn(300_000.0, 10_000_000.0)
            val surplus = ((income / 12.0) * 0.2).coerceIn(2_000.0, 100_000.0)
            listOf(
                ChainedNextStep(
                    targetRoute = "sip",
                    title = "Invest Monthly Surplus in SIP",
                    subtitle = "Put 20% of monthly income to work at 12% p.a.",
                    prefillInputs = mapOf(KEY_MONTHLY to surplus, KEY_RATE to DEFAULT_SIP_RATE, KEY_YEARS to DEFAULT_SIP_YEARS)
                ),
                ChainedNextStep(
                    targetRoute = ROUTE_SALARY,
                    title = "Break Down CTC to Monthly In-Hand",
                    subtitle = "View monthly gross, PF, tax, and net pay for this income.",
                    prefillInputs = mapOf(KEY_CTC to income)
                )
            )
        }
        ROUTE_SALARY -> {
            val ctc = (inputs[KEY_CTC] ?: 1_200_000.0).coerceIn(300_000.0, 10_000_000.0)
            val monthlyInHand = inputs[KEY_PRIMARY] ?: (ctc / 14.0)
            val sipAmt = (monthlyInHand * 0.2).coerceIn(2_000.0, 100_000.0)
            listOf(
                ChainedNextStep(
                    targetRoute = "sip",
                    title = "Invest 20% of Take-Home in SIP",
                    subtitle = "Build automated monthly wealth from your paycheck.",
                    prefillInputs = mapOf(KEY_MONTHLY to sipAmt, KEY_RATE to DEFAULT_SIP_RATE, KEY_YEARS to DEFAULT_SIP_YEARS)
                ),
                ChainedNextStep(
                    targetRoute = ROUTE_INCOME_TAX,
                    title = "Compare Old vs. New Tax Regime",
                    subtitle = "See whether deductions beat FY26 New Regime slabs.",
                    prefillInputs = mapOf(KEY_INCOME to ctc)
                )
            )
        }
        else -> {
            val monthlyTakeHome = inputs[KEY_PRIMARY] ?: 100_000.0
            listOf(
                ChainedNextStep(
                    targetRoute = "sip",
                    title = "Invest Freelance Surplus in SIP",
                    subtitle = "Compound Section 44ADA tax savings in equity SIP.",
                    prefillInputs = mapOf(
                        KEY_MONTHLY to (monthlyTakeHome * 0.25).coerceIn(2_000.0, 100_000.0),
                        KEY_RATE to DEFAULT_SIP_RATE,
                        KEY_YEARS to DEFAULT_SIP_YEARS
                    )
                ),
                ChainedNextStep(
                    targetRoute = "ppf",
                    title = "Max Out ₹1.5L Tax-Free PPF",
                    subtitle = "Build a long-horizon tax-free reserve.",
                    prefillInputs = mapOf("yearly" to 150_000.0, KEY_RATE to 7.1, KEY_YEARS to DEFAULT_SIP_YEARS)
                )
            )
        }
    }

    private fun goalAndPlanningChains(
        calculatorId: String,
        inputs: Map<String, Double>
    ): List<ChainedNextStep> = when (calculatorId) {
        "fire", "retirement" -> listOf(
            ChainedNextStep(
                targetRoute = "goal_sip",
                title = "Plan Monthly SIP for Target Corpus",
                subtitle = "Find exact monthly SIP needed to reach your corpus goal.",
                prefillInputs = mapOf(
                    "target" to (inputs[KEY_PRIMARY] ?: 20_000_000.0).coerceIn(100_000.0, 100_000_000.0),
                    KEY_RATE to DEFAULT_SIP_RATE,
                    KEY_YEARS to DEFAULT_SIP_YEARS
                )
            )
        )
        else -> listOf(
            ChainedNextStep(
                targetRoute = "sip",
                title = "Start This Monthly SIP",
                subtitle = "Redirect recurring monthly spend into wealth compounding.",
                prefillInputs = mapOf(
                    KEY_MONTHLY to (inputs[KEY_MONTHLY] ?: 5_000.0).coerceIn(500.0, 100_000.0),
                    KEY_RATE to (inputs[KEY_RATE] ?: DEFAULT_SIP_RATE).coerceIn(1.0, 30.0),
                    KEY_YEARS to (inputs[KEY_YEARS] ?: DEFAULT_SIP_YEARS).coerceIn(1.0, 40.0)
                )
            )
        )
    }
}
