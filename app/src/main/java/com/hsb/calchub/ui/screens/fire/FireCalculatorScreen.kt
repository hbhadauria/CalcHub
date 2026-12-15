package com.hsb.calchub.ui.screens.fire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.domain.logic.VerdictCardData
import com.hsb.calchub.domain.logic.retirement.FireCalculator
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.FinanceTermTooltip
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StarterPreset
import com.hsb.calchub.ui.components.StarterPresetChips
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlin.math.roundToInt

/**
 * Screen for FIRE & Coast-FIRE planning in inflation-adjusted real terms.
 */
@Composable
fun FireCalculatorScreen(onBackClick: () -> Unit) {
    val resources = LocalResources.current
    var currentAge by rememberSaveable { mutableDoubleStateOf(26.0) }
    var monthlyExpenses by rememberSaveable { mutableDoubleStateOf(50_000.0) }
    var currentCorpus by rememberSaveable { mutableDoubleStateOf(500_000.0) }
    var monthlySip by rememberSaveable { mutableDoubleStateOf(25_000.0) }
    var expectedReturnPct by rememberSaveable { mutableDoubleStateOf(12.0) }
    var inflationPct by rememberSaveable { mutableDoubleStateOf(6.0) }
    var safeWithdrawalRatePct by rememberSaveable { mutableDoubleStateOf(4.0) }

    LearnPresetEffect(calculatorId = "fire") { inputs ->
        inputs["age"]?.let { currentAge = it.coerceIn(18.0, 55.0) }
        inputs["expense"]?.let { monthlyExpenses = it.coerceIn(10_000.0, 500_000.0) }
        inputs["corpus"]?.let { currentCorpus = it.coerceIn(0.0, 50_000_000.0) }
        inputs["sip"]?.let { monthlySip = it.coerceIn(0.0, 500_000.0) }
        inputs["rate"]?.let { expectedReturnPct = it.coerceIn(4.0, 24.0) }
        inputs["inflation"]?.let { inflationPct = it.coerceIn(2.0, 12.0) }
    }

    val result = remember(
        currentAge,
        monthlyExpenses,
        currentCorpus,
        monthlySip,
        expectedReturnPct,
        inflationPct,
        safeWithdrawalRatePct
    ) {
        CalculatorLogic.calculateFire(
            FireCalculator.FireInput(
                currentAge = currentAge.roundToInt(),
                monthlyExpenses = monthlyExpenses,
                currentCorpus = currentCorpus,
                monthlySip = monthlySip,
                expectedReturnPct = expectedReturnPct,
                inflationPct = inflationPct,
                safeWithdrawalRatePct = safeWithdrawalRatePct
            )
        )
    }

    val currencyFormat = rememberInrFormat()

    val fireTimelineLabel = if (result.yearsToFire == 0) {
        stringResource(R.string.fire_achieved_now)
    } else {
        stringResource(R.string.fire_timeline_format, result.yearsToFire, result.fireAge)
    }

    val coastStatusLabel = if (result.isCoastFireReached) {
        stringResource(R.string.fire_coast_reached)
    } else {
        stringResource(R.string.fire_coast_gap, formatCompactINR(result.coastFireGap, currencyFormat))
    }

    val compactFireNumber = remember(result.fireNumber) { formatCompactINR(result.fireNumber, currencyFormat) }
    val compactCoastNumber = remember(result.coastFireNumber) { formatCompactINR(result.coastFireNumber, currencyFormat) }
    val compactSip = remember(monthlySip) { formatCompactINR(monthlySip, currencyFormat) }
    val verdictHeadline = remember(compactFireNumber, fireTimelineLabel) {
        "Your FIRE target is $compactFireNumber — $fireTimelineLabel to financial independence."
    }
    val verdictCardData = remember(verdictHeadline, compactFireNumber, fireTimelineLabel, compactCoastNumber, compactSip) {
        VerdictCardData(
            calculatorTitle = resources.getString(R.string.fire_title),
            categoryLabel = "Retirement",
            verdictHeadline = verdictHeadline,
            primaryLabel = resources.getString(R.string.fire_target_corpus),
            primaryValue = compactFireNumber,
            kpis = listOf(
                resources.getString(R.string.fire_time_to_fire) to fireTimelineLabel,
                resources.getString(R.string.fire_coast_target) to compactCoastNumber,
                resources.getString(R.string.fire_monthly_sip) to compactSip
            )
        )
    }

    val shareSummary = remember(monthlyExpenses, currentCorpus, monthlySip, result, fireTimelineLabel, coastStatusLabel, resources) {
        resources.getString(
            R.string.fire_share_body,
            currencyFormat.format(monthlyExpenses),
            formatCompactINR(result.fireNumber, currencyFormat),
            fireTimelineLabel,
            formatCompactINR(result.coastFireNumber, currencyFormat),
            coastStatusLabel
        )
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.fire_title),
        onBackClick = onBackClick,
        calculatorId = "fire",
        shareSummary = shareSummary,
        learnMetrics = result.fireNumber to 0.0,
        verdictHeadline = verdictHeadline,
        verdictCardData = verdictCardData,
        chainInputs = mapOf(
            "primary" to result.fireNumber,
            "rate" to expectedReturnPct
        )
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(stringResource(R.string.fire_target_corpus), formatCompactINR(result.fireNumber, currencyFormat), isTotal = true)
            HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
            ResultRow(stringResource(R.string.fire_time_to_fire), fireTimelineLabel)
            ResultRow(stringResource(R.string.fire_coast_target), formatCompactINR(result.coastFireNumber, currencyFormat))
            ResultRow(stringResource(R.string.fire_coast_status), coastStatusLabel)
        }

        StarterPresetChips(
            presets = listOf(
                StarterPreset(stringResource(R.string.fire_preset_starter)) {
                    currentAge = 24.0
                    monthlyExpenses = 40_000.0
                    currentCorpus = 200_000.0
                    monthlySip = 15_000.0
                },
                StarterPreset(stringResource(R.string.fire_preset_metro)) {
                    currentAge = 27.0
                    monthlyExpenses = 80_000.0
                    currentCorpus = 1_000_000.0
                    monthlySip = 35_000.0
                },
                StarterPreset(stringResource(R.string.fire_preset_fat)) {
                    currentAge = 30.0
                    monthlyExpenses = 150_000.0
                    currentCorpus = 3_000_000.0
                    monthlySip = 75_000.0
                }
            )
        )

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(stringResource(R.string.label_current_age), currentAge, { currentAge = it }, 18.0..55.0, "Yr")
                CalculatorInput(stringResource(R.string.fire_monthly_expenses), monthlyExpenses, { monthlyExpenses = it }, 10_000.0..500_000.0, "₹")
                CalculatorInput(stringResource(R.string.fire_existing_portfolio), currentCorpus, { currentCorpus = it }, 0.0..50_000_000.0, "₹")
                CalculatorInput(stringResource(R.string.fire_monthly_sip), monthlySip, { monthlySip = it }, 0.0..500_000.0, "₹")
                CalculatorInput(stringResource(R.string.label_expected_return_pa), expectedReturnPct, { expectedReturnPct = it }, 4.0..24.0, "%")
                CalculatorInput(stringResource(R.string.label_inflation_rate), inflationPct, { inflationPct = it }, 2.0..12.0, "%")
                CalculatorInput(stringResource(R.string.fire_swr), safeWithdrawalRatePct, { safeWithdrawalRatePct = it }, 2.5..6.0, "%")
                FinanceTermTooltip(
                    term = stringResource(R.string.fire_tooltip_term),
                    explanation = stringResource(R.string.fire_tooltip_body)
                )
            }
        }

        InvestedReturnsDonutCard(
            invested = currentCorpus.coerceAtLeast(0.0),
            returns = (result.fireNumber - currentCorpus).coerceAtLeast(0.0),
            investedLabel = stringResource(R.string.label_current),
            returnsLabel = stringResource(R.string.fire_donut_grow),
            centerLabelText = stringResource(R.string.fire_donut_center)
        )
    }
}
