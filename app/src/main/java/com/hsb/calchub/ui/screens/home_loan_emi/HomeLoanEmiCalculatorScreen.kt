package com.hsb.calchub.ui.screens.home_loan_emi

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.data.repository.RecentCalculation
import com.hsb.calchub.data.repository.SavedScenario
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.domain.logic.VerdictCardData
import com.hsb.calchub.domain.logic.loan.LoanScheduleCalculator
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.LoanAmortizationChart
import com.hsb.calchub.ui.components.SegmentedPillGroup
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.screens.emi.LoanDonutCard
import com.hsb.calchub.ui.screens.emi.LoanInputsCard
import com.hsb.calchub.ui.screens.emi.ResultCardWithLabels
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val ROUTE_HOME_LOAN_EMI = "home_loan_emi"

private enum class HomeLoanPlanMode(@StringRes val labelRes: Int) {
    STANDARD(R.string.home_loan_mode_standard),
    EXTRA_EMI(R.string.home_loan_mode_extra)
}

/**
 * Home Loan EMI calculator with optional 1-extra-EMI-per-year prepayment simulator,
 * yearly amortization bars, and principal/interest crossover marker.
 */
@Composable
fun HomeLoanEmiCalculatorScreen(onBackClick: () -> Unit) {
    val userDataRepository = LocalAppContainer.current.userDataRepository
    val resources = LocalResources.current

    var mode by rememberSaveable { mutableStateOf(HomeLoanPlanMode.STANDARD) }
    var loanAmount by rememberSaveable { mutableDoubleStateOf(5_000_000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(8.5) }
    var tenureYears by rememberSaveable { mutableDoubleStateOf(20.0) }

    LearnPresetEffect(calculatorId = ROUTE_HOME_LOAN_EMI) { inputs ->
        mode = HomeLoanPlanMode.STANDARD
        inputs["principal"]?.let { loanAmount = it.coerceIn(100_000.0, 100_000_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(1.0, 30.0) }
        inputs["years"]?.let { tenureYears = it.coerceIn(1.0, 30.0) }
    }

    val (emi, baseTotalInterest, baseTotalPayment) = remember(loanAmount, interestRate, tenureYears) {
        CalculatorLogic.calculateHomeLoanEMI(loanAmount, interestRate, tenureYears)
    }

    val yearsInt = tenureYears.roundToInt().coerceAtLeast(1)
    val baseSchedule = remember(loanAmount, interestRate, yearsInt, emi) {
        LoanScheduleCalculator.simulateHomeLoanSchedule(loanAmount, interestRate, yearsInt, emi, extraEmiEachYear = false)
    }
    val prepaySchedule = remember(loanAmount, interestRate, yearsInt, emi) {
        LoanScheduleCalculator.simulateHomeLoanSchedule(loanAmount, interestRate, yearsInt, emi, extraEmiEachYear = true)
    }

    val isPrepay = mode == HomeLoanPlanMode.EXTRA_EMI
    val activeSchedule = if (isPrepay) prepaySchedule else baseSchedule
    val displayedInterest = if (isPrepay) prepaySchedule.totalInterest else baseTotalInterest
    val displayedTotal = if (isPrepay) loanAmount + prepaySchedule.totalInterest else baseTotalPayment
    val interestSaved = (baseTotalInterest - prepaySchedule.totalInterest).coerceAtLeast(0.0)
    val monthsSaved = (yearsInt * 12 - prepaySchedule.totalMonths).coerceAtLeast(0)

    val inrFormat = rememberInrFormat()
    val compactLoan = remember(loanAmount) { formatCompactINR(loanAmount, inrFormat) }
    val compactSaved = remember(interestSaved) { formatCompactINR(interestSaved, inrFormat) }
    val compactEmi = remember(emi) { formatCompactINR(emi, inrFormat) }
    val compactInterest = remember(displayedInterest) { formatCompactINR(displayedInterest, inrFormat) }
    val compactTotal = remember(displayedTotal) { formatCompactINR(displayedTotal, inrFormat) }
    val verdictHeadline = remember(isPrepay, compactEmi, compactInterest, yearsInt, compactSaved, monthsSaved) {
        if (isPrepay) {
            "Extra EMI/yr cuts $monthsSaved mo and saves $compactSaved in interest."
        } else {
            "Monthly EMI is $compactEmi with $compactInterest total interest over ${yearsInt}y."
        }
    }
    val verdictCardData = remember(verdictHeadline, compactEmi, compactLoan, compactInterest, compactTotal) {
        VerdictCardData(
            calculatorTitle = resources.getString(R.string.home_loan_title),
            categoryLabel = "Loan",
            verdictHeadline = verdictHeadline,
            primaryLabel = resources.getString(R.string.label_monthly_emi),
            primaryValue = compactEmi,
            kpis = listOf(
                resources.getString(R.string.label_principal_amount) to compactLoan,
                resources.getString(R.string.label_total_interest) to compactInterest,
                resources.getString(R.string.home_loan_total_outflow) to compactTotal
            )
        )
    }

    LaunchedEffect(loanAmount, interestRate, yearsInt, emi, resources) {
        userDataRepository.updateLastUsed(
            RecentCalculation(
                route = ROUTE_HOME_LOAN_EMI,
                calculatorName = resources.getString(R.string.home_loan_title),
                paramsSummary = resources.getString(
                    R.string.emi_recent_params,
                    compactLoan,
                    String.format(Locale.US, "%.1f", interestRate),
                    yearsInt
                ),
                formattedValue = resources.getString(R.string.format_per_month, inrFormat.format(emi)),
                secondarySummary = resources.getString(R.string.home_loan_recent_secondary, compactSaved)
            )
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val currentInputs = mapOf(
        "principal" to loanAmount,
        "rate" to interestRate,
        "years" to tenureYears
    )

    val saveToVault: () -> Unit = {
        userDataRepository.saveScenario(
            SavedScenario(
                id = "home_loan_${System.currentTimeMillis()}",
                route = ROUTE_HOME_LOAN_EMI,
                title = resources.getString(R.string.home_loan_vault_title, compactLoan),
                summary = resources.getString(
                    R.string.emi_vault_summary,
                    String.format(Locale.US, "%.1f", interestRate),
                    yearsInt
                ),
                resultFormatted = resources.getString(R.string.format_per_month, inrFormat.format(emi)),
                inputs = currentInputs
            )
        )
        scope.launch {
            snackbarHostState.showSnackbar(resources.getString(R.string.home_loan_vault_snackbar))
        }
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.home_loan_title),
        onBackClick = onBackClick,
        calculatorId = ROUTE_HOME_LOAN_EMI,
        onSaveScenario = saveToVault,
        verticalSpacing = 14.dp,
        bottomSpacerHeight = 24.dp,
        learnMetrics = emi to displayedInterest,
        verdictHeadline = verdictHeadline,
        verdictCardData = verdictCardData,
        chainInputs = currentInputs
    ) {
        val tokens = LocalCalcHubTokens.current
        val standardLabel = stringResource(HomeLoanPlanMode.STANDARD.labelRes)
        val extraLabel = stringResource(HomeLoanPlanMode.EXTRA_EMI.labelRes)
        SegmentedPillGroup(
            options = HomeLoanPlanMode.entries,
            selectedOption = mode,
            onOptionSelected = { mode = it },
            labelProvider = { if (it == HomeLoanPlanMode.STANDARD) standardLabel else extraLabel },
            modifier = Modifier.fillMaxWidth()
        )

        ResultCardWithLabels(
            label1 = stringResource(R.string.label_monthly_emi),
            value1 = emi,
            label2 = stringResource(R.string.label_principal_amount),
            value2 = loanAmount,
            label3 = if (isPrepay) {
                stringResource(R.string.home_loan_interest_extra)
            } else {
                stringResource(R.string.label_total_interest)
            },
            value3 = displayedInterest,
            label4 = stringResource(R.string.home_loan_total_outflow),
            value4 = displayedTotal
        )

        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = tokens.gainBg,
            border = BorderStroke(1.dp, tokens.gainInk.copy(alpha = 0.30f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPrepay) {
                            stringResource(R.string.home_loan_prepay_active)
                        } else {
                            stringResource(R.string.home_loan_prepay_hack)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.gainInk
                    )
                    val yrsOff = monthsSaved / 12
                    val mosOff = monthsSaved % 12
                    Text(
                        text = stringResource(
                            R.string.home_loan_closes_sooner,
                            yrsOff,
                            mosOff,
                            prepaySchedule.totalMonths,
                            yearsInt * 12
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                Text(
                    text = "-$compactSaved",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.gainInk
                )
            }
        }

        LoanInputsCard(
            loanAmount = loanAmount,
            onLoanAmountChange = { loanAmount = it },
            interestRate = interestRate,
            onInterestRateChange = { interestRate = it },
            tenureYears = tenureYears,
            onTenureYearsChange = { tenureYears = it },
            loanLabel = stringResource(R.string.home_loan_amount_label),
            loanRange = 500_000.0..50_000_000.0,
            rateRange = 6.0..15.0,
            tenureLabel = stringResource(R.string.label_tenure),
            tenureRange = 5.0..30.0
        )

        LoanAmortizationChart(
            yearlyBreakdown = activeSchedule.yearlyBreakdown,
            crossoverYear = activeSchedule.crossoverYear
        )

        LoanDonutCard(
            principal = loanAmount,
            interest = displayedInterest
        )

        SnackbarHost(hostState = snackbarHostState)
    }
}
