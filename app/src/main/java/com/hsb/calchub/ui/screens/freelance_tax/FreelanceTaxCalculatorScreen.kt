package com.hsb.calchub.ui.screens.freelance_tax

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Screen for Section 44ADA freelance / side-hustle tax estimation and post-tax hourly rate.
 */
@Composable
fun FreelanceTaxCalculatorScreen(onBackClick: () -> Unit) {
    val resources = LocalResources.current
    var annualGrossReceipts by rememberSaveable { mutableDoubleStateOf(1_800_000.0) }
    var billableHoursPerWeek by rememberSaveable { mutableDoubleStateOf(30.0) }
    var workingWeeksPerYear by rememberSaveable { mutableDoubleStateOf(48.0) }

    LearnPresetEffect(calculatorId = "freelance_tax") { inputs ->
        inputs["receipts"]?.let { annualGrossReceipts = it.coerceIn(100_000.0, 10_000_000.0) }
        inputs["hours"]?.let { billableHoursPerWeek = it.coerceIn(5.0, 70.0) }
        inputs["weeks"]?.let { workingWeeksPerYear = it.coerceIn(12.0, 52.0) }
    }

    val result = remember(annualGrossReceipts, billableHoursPerWeek, workingWeeksPerYear) {
        CalculatorLogic.calculateFreelanceTax(
            annualGrossReceipts = annualGrossReceipts,
            billableHoursPerWeek = billableHoursPerWeek,
            workingWeeksPerYear = workingWeeksPerYear.roundToInt()
        )
    }

    val currencyFormat = rememberInrFormat()

    val shareSummary = remember(annualGrossReceipts, result, resources) {
        resources.getString(
            R.string.freelance_share_body,
            formatCompactINR(result.grossReceipts, currencyFormat),
            currencyFormat.format(result.monthlyTakeHome),
            currencyFormat.format(result.estimatedTax),
            String.format(Locale.US, "%.1f", result.effectiveTaxRatePct),
            currencyFormat.format(result.postTaxHourlyRate)
        )
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.freelance_title),
        onBackClick = onBackClick,
        calculatorId = "freelance_tax",
        shareSummary = shareSummary
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(
                stringResource(R.string.freelance_monthly_take_home),
                currencyFormat.format(result.monthlyTakeHome),
                isTotal = true
            )
            HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
            ResultRow(
                stringResource(R.string.freelance_taxable_profit),
                formatCompactINR(result.presumptiveTaxableIncome, currencyFormat)
            )
            ResultRow(
                label = stringResource(
                    R.string.freelance_fy26_tax,
                    String.format(Locale.US, "%.1f", result.effectiveTaxRatePct)
                ),
                value = currencyFormat.format(result.estimatedTax)
            )
            ResultRow(
                stringResource(R.string.freelance_post_tax_hourly),
                stringResource(R.string.freelance_hourly_format, currencyFormat.format(result.postTaxHourlyRate))
            )
            ResultRow(
                stringResource(R.string.freelance_tax_saved),
                formatCompactINR(result.taxSavedVsRegular, currencyFormat)
            )
            if (result.exceeds44AdaLimit) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.freelance_limit_warning),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.lossInk
                )
            }
        }

        StarterPresetChips(
            presets = listOf(
                StarterPreset(stringResource(R.string.freelance_preset_8l)) {
                    annualGrossReceipts = 800_000.0
                    billableHoursPerWeek = 15.0
                },
                StarterPreset(stringResource(R.string.freelance_preset_18l)) {
                    annualGrossReceipts = 1_800_000.0
                    billableHoursPerWeek = 30.0
                },
                StarterPreset(stringResource(R.string.freelance_preset_40l)) {
                    annualGrossReceipts = 4_000_000.0
                    billableHoursPerWeek = 35.0
                }
            )
        )

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(stringResource(R.string.freelance_gross_receipts), annualGrossReceipts, { annualGrossReceipts = it }, 100_000.0..10_000_000.0, "₹")
                CalculatorInput(stringResource(R.string.freelance_hours_week), billableHoursPerWeek, { billableHoursPerWeek = it }, 5.0..70.0, "Hr")
                CalculatorInput(stringResource(R.string.freelance_weeks_year), workingWeeksPerYear, { workingWeeksPerYear = it }, 12.0..52.0, "Wk")
                FinanceTermTooltip(
                    term = stringResource(R.string.freelance_tooltip_term),
                    explanation = stringResource(R.string.freelance_tooltip_body)
                )
            }
        }

        InvestedReturnsDonutCard(
            invested = result.annualTakeHome,
            returns = result.estimatedTax,
            investedLabel = stringResource(R.string.freelance_donut_take_home),
            returnsLabel = stringResource(R.string.label_tax),
            centerLabelText = stringResource(R.string.freelance_donut_center),
            useGainLossColors = true
        )
    }
}
