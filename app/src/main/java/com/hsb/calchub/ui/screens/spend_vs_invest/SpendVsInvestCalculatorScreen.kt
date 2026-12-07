package com.hsb.calchub.ui.screens.spend_vs_invest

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
import com.hsb.calchub.ui.components.FinanceTermTooltip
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
 * Screen quantifying the compounded SIP opportunity cost of recurring monthly discretionary spending.
 */
@Composable
fun SpendVsInvestCalculatorScreen(onBackClick: () -> Unit) {
    val resources = LocalResources.current
    var monthlySpend by rememberSaveable { mutableDoubleStateOf(3_000.0) }
    var expectedReturnPct by rememberSaveable { mutableDoubleStateOf(12.0) }
    var years by rememberSaveable { mutableDoubleStateOf(15.0) }
    var adjustForInflation by rememberSaveable { mutableStateOf(false) }
    var inflationPct by rememberSaveable { mutableDoubleStateOf(6.0) }

    LearnPresetEffect(calculatorId = "spend_vs_invest") { inputs ->
        inputs["monthly"]?.let { monthlySpend = it.coerceIn(500.0, 100_000.0) }
        inputs["rate"]?.let { expectedReturnPct = it.coerceIn(1.0, 25.0) }
        inputs["years"]?.let { years = it.coerceIn(1.0, 40.0) }
        inputs["inflation"]?.let {
            if (it > 0.0) {
                inflationPct = it.coerceIn(0.0, 15.0)
                adjustForInflation = true
            }
        }
    }

    val result = remember(monthlySpend, expectedReturnPct, years, adjustForInflation, inflationPct) {
        CalculatorLogic.calculateSpendVsInvest(
            monthlySpend = monthlySpend,
            expectedReturnPct = expectedReturnPct,
            years = years,
            inflationPct = if (adjustForInflation) inflationPct else 0.0
        )
    }

    val currencyFormat = rememberInrFormat()

    val shareSummary = remember(monthlySpend, expectedReturnPct, years, adjustForInflation, result, resources) {
        val realLine = if (adjustForInflation) {
            resources.getString(
                R.string.spend_vs_invest_share_real,
                formatCompactINR(result.inflationAdjustedValue, currencyFormat)
            )
        } else {
            ""
        }
        resources.getString(
            R.string.spend_vs_invest_share_body,
            currencyFormat.format(monthlySpend),
            years.roundToInt(),
            String.format(Locale.US, "%.1f", expectedReturnPct),
            formatCompactINR(result.futureValueIfInvested, currencyFormat),
            formatCompactINR(result.totalSpent, currencyFormat),
            formatCompactINR(result.opportunityCostGain, currencyFormat),
            realLine
        )
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.spend_vs_invest_title),
        onBackClick = onBackClick,
        calculatorId = "spend_vs_invest",
        shareSummary = shareSummary,
        learnMetrics = result.futureValueIfInvested to 0.0
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(
                stringResource(R.string.spend_vs_invest_if_invested),
                formatCompactINR(result.futureValueIfInvested, currencyFormat),
                isTotal = true
            )
            HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
            ResultRow(stringResource(R.string.spend_vs_invest_total_cash_spent), formatCompactINR(result.totalSpent, currencyFormat))
            ResultRow(stringResource(R.string.spend_vs_invest_missed_gains), formatCompactINR(result.opportunityCostGain, currencyFormat))
            if (adjustForInflation) {
                ResultRow(stringResource(R.string.spend_vs_invest_todays_value), formatCompactINR(result.inflationAdjustedValue, currencyFormat))
            }
        }

        StarterPresetChips(
            presets = listOf(
                StarterPreset(stringResource(R.string.spend_vs_invest_preset_ott)) { monthlySpend = 1_000.0 },
                StarterPreset(stringResource(R.string.spend_vs_invest_preset_coffee)) { monthlySpend = 3_000.0 },
                StarterPreset(stringResource(R.string.spend_vs_invest_preset_weekend)) { monthlySpend = 5_000.0 },
                StarterPreset(stringResource(R.string.spend_vs_invest_preset_upgrade)) { monthlySpend = 10_000.0 }
            )
        )

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(stringResource(R.string.spend_vs_invest_monthly_spend), monthlySpend, { monthlySpend = it }, 500.0..100_000.0, "₹")
                CalculatorInput(stringResource(R.string.label_expected_return_pa), expectedReturnPct, { expectedReturnPct = it }, 1.0..25.0, "%")
                CalculatorInput(stringResource(R.string.label_horizon), years, { years = it }, 1.0..40.0, "Yr")
                HorizontalDivider(color = tokens.cardBorder)
                InflationAdjustmentControl(
                    enabled = adjustForInflation,
                    onEnabledChange = { adjustForInflation = it },
                    inflationRate = inflationPct,
                    onInflationRateChange = { inflationPct = it }
                )
                FinanceTermTooltip(
                    term = stringResource(R.string.spend_vs_invest_tooltip_term),
                    explanation = stringResource(R.string.spend_vs_invest_tooltip_body)
                )
            }
        }

        InvestedReturnsDonutCard(
            invested = result.totalSpent,
            returns = result.opportunityCostGain,
            investedLabel = stringResource(R.string.spend_vs_invest_donut_invested),
            returnsLabel = stringResource(R.string.spend_vs_invest_donut_returns),
            centerLabelText = stringResource(R.string.spend_vs_invest_donut_center)
        )
    }
}
