package com.hsb.calchub.ui.screens.step_up_sip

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
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.InflationAdjustedSummaryCard
import com.hsb.calchub.ui.components.InflationAdjustmentControl
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultCard
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.SegmentedPillGroup
import com.hsb.calchub.ui.components.WealthGrowthSplineChart
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.screens.sip.SipCoreInputsSection
import com.hsb.calchub.ui.screens.sip.SipGainsDonut
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val ROUTE_STEP_UP_SIP = "step_up_sip"

private enum class StepUpSipMode(@StringRes val labelRes: Int) {
    STEP_UP(R.string.step_up_mode_step_up),
    REGULAR(R.string.step_up_mode_regular)
}

/**
 * Interactive Step-Up SIP Calculator with annual top-up compounding, Regular SIP delta comparison,
 * optional inflation adjustment, and Canvas + PathMeasure spline visualization.
 */
@Composable
fun StepUpSipCalculatorScreen(onBackClick: () -> Unit) {
    val userDataRepository = LocalAppContainer.current.userDataRepository
    val resources = LocalResources.current

    var mode by rememberSaveable { mutableStateOf(StepUpSipMode.STEP_UP) }
    var monthlyInvestment by rememberSaveable { mutableDoubleStateOf(10_000.0) }
    var annualStepUpPct by rememberSaveable { mutableDoubleStateOf(10.0) }
    var expectedReturnRate by rememberSaveable { mutableDoubleStateOf(12.0) }
    var timePeriodYears by rememberSaveable { mutableDoubleStateOf(15.0) }
    var adjustForInflation by rememberSaveable { mutableStateOf(false) }
    var inflationRate by rememberSaveable { mutableDoubleStateOf(6.0) }

    LearnPresetEffect(calculatorId = ROUTE_STEP_UP_SIP) { inputs ->
        mode = StepUpSipMode.STEP_UP
        inputs["monthly"]?.let { monthlyInvestment = it.coerceIn(500.0, 100_000.0) }
        inputs["stepUp"]?.let { annualStepUpPct = it.coerceIn(0.0, 30.0) }
        inputs["rate"]?.let { expectedReturnRate = it.coerceIn(1.0, 30.0) }
        inputs["years"]?.let { timePeriodYears = it.coerceIn(1.0, 40.0) }
    }

    val yearsInt = timePeriodYears.roundToInt().coerceAtLeast(1)
    val stepUpProj = remember(monthlyInvestment, annualStepUpPct, expectedReturnRate, yearsInt) {
        CalculatorLogic.calculateStepUpSIP(monthlyInvestment, annualStepUpPct, expectedReturnRate, yearsInt)
    }
    val (regInvested, regReturns, regTotal) = remember(monthlyInvestment, expectedReturnRate, timePeriodYears) {
        CalculatorLogic.calculateSIP(monthlyInvestment, expectedReturnRate, timePeriodYears)
    }
    val regularPoints = remember(monthlyInvestment, expectedReturnRate, yearsInt) {
        buildList {
            add(0.0 to 0.0)
            for (y in 1..yearsInt) {
                val (invY, _, valY) = CalculatorLogic.calculateSIP(
                    monthlyInvestment,
                    expectedReturnRate,
                    y.toDouble()
                )
                add(invY to valY)
            }
        }
    }

    val shownInvested = if (mode == StepUpSipMode.STEP_UP) stepUpProj.investedAmount else regInvested
    val shownReturns = if (mode == StepUpSipMode.STEP_UP) stepUpProj.estimatedReturns else regReturns
    val shownTotal = if (mode == StepUpSipMode.STEP_UP) stepUpProj.totalValue else regTotal
    val shownPoints = if (mode == StepUpSipMode.STEP_UP) stepUpProj.yearlyPoints else regularPoints
    val stepUpAdvantage = (stepUpProj.totalValue - regTotal).coerceAtLeast(0.0)

    val shownRealTotal = remember(shownTotal, inflationRate, yearsInt, adjustForInflation) {
        if (adjustForInflation) {
            CalculatorLogic.adjustForInflation(shownTotal, inflationRate, yearsInt.toDouble())
        } else {
            shownTotal
        }
    }

    val inrFormat = rememberInrFormat()
    val compactTotal = remember(shownTotal) { formatCompactINR(shownTotal, inrFormat) }
    val compactAdvantage = remember(stepUpAdvantage) { formatCompactINR(stepUpAdvantage, inrFormat) }

    LaunchedEffect(monthlyInvestment, annualStepUpPct, expectedReturnRate, yearsInt, compactTotal, resources) {
        userDataRepository.updateLastUsed(
            RecentCalculation(
                route = ROUTE_STEP_UP_SIP,
                calculatorName = resources.getString(R.string.step_up_recent_name),
                paramsSummary = resources.getString(
                    R.string.step_up_recent_params,
                    inrFormat.format(monthlyInvestment),
                    annualStepUpPct.roundToInt(),
                    yearsInt
                ),
                formattedValue = compactTotal,
                secondarySummary = resources.getString(R.string.step_up_recent_secondary, compactAdvantage)
            )
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val saveToVault: () -> Unit = {
        userDataRepository.saveScenario(
            SavedScenario(
                id = "step_up_sip_${System.currentTimeMillis()}",
                route = ROUTE_STEP_UP_SIP,
                title = resources.getString(R.string.step_up_vault_title, annualStepUpPct.roundToInt()),
                summary = resources.getString(
                    R.string.step_up_vault_summary,
                    inrFormat.format(monthlyInvestment),
                    yearsInt,
                    String.format(Locale.US, "%.1f", expectedReturnRate)
                ),
                resultFormatted = compactTotal,
                inputs = mapOf(
                    "monthly" to monthlyInvestment,
                    "stepUp" to annualStepUpPct,
                    "rate" to expectedReturnRate,
                    "years" to timePeriodYears
                )
            )
        )
        scope.launch {
            snackbarHostState.showSnackbar(resources.getString(R.string.step_up_vault_snackbar, compactTotal))
        }
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.step_up_title),
        onBackClick = onBackClick,
        calculatorId = ROUTE_STEP_UP_SIP,
        onSaveScenario = saveToVault,
        learnMetrics = stepUpProj.totalValue to stepUpProj.estimatedReturns,
        verticalSpacing = 14.dp,
        bottomSpacerHeight = 24.dp
    ) {
        val tokens = LocalCalcHubTokens.current
        val stepUpLabel = stringResource(StepUpSipMode.STEP_UP.labelRes)
        val regularLabel = stringResource(StepUpSipMode.REGULAR.labelRes)
        SegmentedPillGroup(
            options = StepUpSipMode.entries,
            selectedOption = mode,
            onOptionSelected = { mode = it },
            labelProvider = { if (it == StepUpSipMode.STEP_UP) stepUpLabel else regularLabel },
            modifier = Modifier.fillMaxWidth()
        )

        ResultCard(
            investedAmount = shownInvested,
            estimatedReturns = shownReturns,
            totalValue = shownTotal,
            primaryLabel = if (mode == StepUpSipMode.STEP_UP) {
                stringResource(R.string.step_up_primary_step_up)
            } else {
                stringResource(R.string.step_up_primary_regular)
            },
            investedLabel = stringResource(R.string.label_total_invested),
            returnsLabel = stringResource(R.string.label_est_returns)
        )

        if (adjustForInflation) {
            InflationAdjustedSummaryCard(
                nominalValue = shownTotal,
                realValue = shownRealTotal,
                investedAmount = shownInvested,
                inflationRate = inflationRate,
                years = yearsInt.toDouble()
            )
        }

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
                        text = stringResource(R.string.step_up_advantage_title, annualStepUpPct.roundToInt()),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.gainInk
                    )
                    Text(
                        text = stringResource(
                            R.string.step_up_final_sip,
                            yearsInt,
                            inrFormat.format(stepUpProj.finalMonthlySip)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                Text(
                    text = "+$compactAdvantage",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.gainInk
                )
            }
        }

        SipCoreInputsSection(
            monthlyInvestment = monthlyInvestment,
            onMonthlyInvestmentChange = { monthlyInvestment = it },
            expectedReturnRate = expectedReturnRate,
            onExpectedReturnRateChange = { expectedReturnRate = it },
            timePeriodYears = timePeriodYears,
            onTimePeriodYearsChange = { timePeriodYears = it },
            monthlyLabel = stringResource(R.string.step_up_starting_monthly),
            returnLabel = stringResource(R.string.label_expected_return_pa),
            afterMonthlyContent = {
                CalculatorInput(
                    label = stringResource(R.string.step_up_annual_pct),
                    value = annualStepUpPct,
                    onValueChange = { annualStepUpPct = it },
                    range = 0.0..30.0,
                    symbol = "%"
                )
            },
            footerContent = {
                InflationAdjustmentControl(
                    enabled = adjustForInflation,
                    onEnabledChange = { adjustForInflation = it },
                    inflationRate = inflationRate,
                    onInflationRateChange = { inflationRate = it }
                )
            }
        )

        WealthGrowthSplineChart(
            title = stringResource(R.string.step_up_chart_title),
            points = shownPoints
        )

        CalcHubCard {
            ResultRow(stringResource(R.string.step_up_flat_row), formatCompactINR(regTotal, inrFormat))
            ResultRow(stringResource(R.string.step_up_step_up_row), formatCompactINR(stepUpProj.totalValue, inrFormat), isTotal = true)
        }

        SipGainsDonut(
            invested = shownInvested,
            returns = shownReturns
        )

        SnackbarHost(hostState = snackbarHostState)
    }
}
