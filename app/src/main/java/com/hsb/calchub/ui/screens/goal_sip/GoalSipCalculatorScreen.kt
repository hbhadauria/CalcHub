package com.hsb.calchub.ui.screens.goal_sip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.InflationAdjustmentControl
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StarterPreset
import com.hsb.calchub.ui.components.StarterPresetChips
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Screen for Goal-Based (Reverse) SIP planning: computes monthly SIP needed to reach a target corpus.
 */
@Composable
fun GoalSipCalculatorScreen(onBackClick: () -> Unit) {
    val resources = LocalResources.current
    var targetCorpus by rememberSaveable { mutableDoubleStateOf(10_000_000.0) }
    var expectedReturnRate by rememberSaveable { mutableDoubleStateOf(12.0) }
    var timePeriodYears by rememberSaveable { mutableDoubleStateOf(15.0) }
    var adjustForInflation by rememberSaveable { mutableStateOf(false) }
    var inflationRate by rememberSaveable { mutableDoubleStateOf(6.0) }

    LearnPresetEffect(calculatorId = "goal_sip") { inputs ->
        inputs["target"]?.let { targetCorpus = it.coerceIn(100_000.0, 100_000_000.0) }
        inputs["rate"]?.let { expectedReturnRate = it.coerceIn(1.0, 30.0) }
        inputs["years"]?.let { timePeriodYears = it.coerceIn(1.0, 40.0) }
        inputs["inflation"]?.let {
            adjustForInflation = it > 0.0
            if (it > 0.0) inflationRate = it.coerceIn(0.0, 15.0)
        }
    }

    val result = remember(targetCorpus, expectedReturnRate, timePeriodYears, adjustForInflation, inflationRate) {
        CalculatorLogic.calculateGoalSIP(
            targetCorpus = targetCorpus,
            expectedReturnRate = expectedReturnRate,
            timePeriodYears = timePeriodYears,
            inflationRate = if (adjustForInflation) inflationRate else 0.0
        )
    }
    val currencyFormat = rememberInrFormat()

    val shareSummary = remember(targetCorpus, expectedReturnRate, timePeriodYears, adjustForInflation, inflationRate, result, resources) {
        resources.getString(
            R.string.goal_sip_share_body,
            currencyFormat.format(result.requiredMonthlySip),
            formatCompactINR(result.inflationAdjustedTarget, currencyFormat),
            timePeriodYears.roundToInt(),
            String.format(Locale.US, "%.1f", expectedReturnRate),
            formatCompactINR(result.totalInvested, currencyFormat),
            formatCompactINR(result.wealthGain, currencyFormat)
        )
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.goal_sip_title),
        onBackClick = onBackClick,
        calculatorId = "goal_sip",
        shareSummary = shareSummary,
        learnMetrics = result.requiredMonthlySip to 0.0
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(
                stringResource(R.string.goal_sip_monthly_required),
                stringResource(R.string.format_per_month, currencyFormat.format(result.requiredMonthlySip)),
                isTotal = true
            )
            HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
            ResultRow(
                label = if (adjustForInflation) {
                    stringResource(R.string.goal_sip_infl_adj_goal)
                } else {
                    stringResource(R.string.goal_sip_target_corpus)
                },
                value = formatCompactINR(result.inflationAdjustedTarget, currencyFormat)
            )
            ResultRow(stringResource(R.string.goal_sip_total_invested), formatCompactINR(result.totalInvested, currencyFormat))
            ResultRow(stringResource(R.string.goal_sip_est_gain), formatCompactINR(result.wealthGain, currencyFormat))
        }

        StarterPresetChips(
            presets = listOf(
                StarterPreset(stringResource(R.string.goal_sip_preset_car)) {
                    targetCorpus = 2_500_000.0
                    expectedReturnRate = 12.0
                    timePeriodYears = 7.0
                },
                StarterPreset(stringResource(R.string.goal_sip_preset_1cr)) {
                    targetCorpus = 10_000_000.0
                    expectedReturnRate = 12.0
                    timePeriodYears = 15.0
                },
                StarterPreset(stringResource(R.string.goal_sip_preset_5cr)) {
                    targetCorpus = 50_000_000.0
                    expectedReturnRate = 12.0
                    timePeriodYears = 25.0
                }
            )
        )

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(
                    label = stringResource(R.string.goal_sip_target_input),
                    value = targetCorpus,
                    onValueChange = { targetCorpus = it },
                    range = 100_000.0..100_000_000.0,
                    symbol = "₹"
                )
                CalculatorInput(
                    label = stringResource(R.string.label_expected_return_pa),
                    value = expectedReturnRate,
                    onValueChange = { expectedReturnRate = it },
                    range = 1.0..30.0,
                    symbol = "%"
                )
                CalculatorInput(
                    label = stringResource(R.string.goal_sip_time_horizon),
                    value = timePeriodYears,
                    onValueChange = { timePeriodYears = it },
                    range = 1.0..40.0,
                    symbol = "Yr"
                )
                HorizontalDivider(color = tokens.cardBorder)
                InflationAdjustmentControl(
                    enabled = adjustForInflation,
                    onEnabledChange = { adjustForInflation = it },
                    inflationRate = inflationRate,
                    onInflationRateChange = { inflationRate = it }
                )
            }
        }

        InvestedReturnsDonutCard(
            invested = result.totalInvested,
            returns = result.wealthGain,
            centerLabelText = stringResource(R.string.goal_sip_donut_center)
        )
    }
}
