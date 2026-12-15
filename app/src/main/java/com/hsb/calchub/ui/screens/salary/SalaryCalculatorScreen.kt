package com.hsb.calchub.ui.screens.salary

import androidx.annotation.StringRes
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
import com.hsb.calchub.domain.logic.VerdictCardData
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.DonutChartData
import com.hsb.calchub.ui.components.FinanceTermTooltip
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.SegmentedPillGroup
import com.hsb.calchub.ui.components.StandardDonutCard
import com.hsb.calchub.ui.components.StarterPreset
import com.hsb.calchub.ui.components.StarterPresetChips
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

private enum class SalaryModeOption(@StringRes val labelRes: Int) {
    CTC(R.string.salary_mode_ctc),
    CUSTOM(R.string.salary_mode_custom)
}

/**
 * Screen for Salary calculation supporting instant CTC-to-in-hand estimation (FY26 New Regime)
 * as well as custom component breakdown.
 */
@Composable
fun SalaryCalculatorScreen(onBackClick: () -> Unit) {
    val resources = LocalResources.current
    var mode by rememberSaveable { mutableStateOf(SalaryModeOption.CTC) }

    var annualCtc by rememberSaveable { mutableDoubleStateOf(1_200_000.0) }
    var variableBonusPct by rememberSaveable { mutableDoubleStateOf(10.0) }
    var basicPctOfFixed by rememberSaveable { mutableDoubleStateOf(40.0) }
    var pfMonthlyCap by rememberSaveable { mutableDoubleStateOf(1800.0) }

    LearnPresetEffect(calculatorId = "salary") { inputs ->
        mode = SalaryModeOption.CTC
        inputs["ctc"]?.let { annualCtc = it.coerceIn(300_000.0, 10_000_000.0) }
        inputs["bonus"]?.let { variableBonusPct = it.coerceIn(0.0, 30.0) }
        inputs["pfCap"]?.let { pfMonthlyCap = it.coerceIn(0.0, 15_000.0) }
    }

    var basicSalary by rememberSaveable { mutableDoubleStateOf(40_000.0) }
    var hra by rememberSaveable { mutableDoubleStateOf(16_000.0) }
    var otherAllowances by rememberSaveable { mutableDoubleStateOf(5_000.0) }
    var pf by rememberSaveable { mutableDoubleStateOf(1800.0) }

    val ctcResult = remember(annualCtc, variableBonusPct, basicPctOfFixed, pfMonthlyCap) {
        CalculatorLogic.calculateSalaryFromCtc(
            annualCtc = annualCtc,
            variableBonusPct = variableBonusPct,
            basicPctOfFixed = basicPctOfFixed,
            pfMonthlyCap = pfMonthlyCap
        )
    }
    val customResults = remember(basicSalary, hra, otherAllowances, pf) {
        CalculatorLogic.calculateSalary(basicSalary, hra, otherAllowances, pf)
    }

    val currencyFormat = rememberInrFormat()
    val compactCtc = remember(ctcResult.annualCtc) { formatCompactINR(ctcResult.annualCtc, currencyFormat) }
    val compactMonthlyInHand = remember(ctcResult.monthlyInHand) { formatCompactINR(ctcResult.monthlyInHand, currencyFormat) }
    val compactAnnualInHand = remember(ctcResult.annualInHand) { formatCompactINR(ctcResult.annualInHand, currencyFormat) }
    val compactMonthlyTax = remember(ctcResult.monthlyIncomeTax) { formatCompactINR(ctcResult.monthlyIncomeTax, currencyFormat) }
    val verdictHeadline = remember(compactMonthlyInHand, compactCtc, mode, customResults) {
        if (mode == SalaryModeOption.CTC) {
            "Estimated monthly take-home is $compactMonthlyInHand from a $compactCtc annual CTC."
        } else {
            "Net monthly take-home is ${formatCompactINR(customResults.third, currencyFormat)}."
        }
    }
    val verdictCardData = remember(
        verdictHeadline,
        mode,
        compactMonthlyInHand,
        compactMonthlyTax,
        compactAnnualInHand,
        customResults
    ) {
        val primaryVal = if (mode == SalaryModeOption.CTC) {
            compactMonthlyInHand
        } else {
            formatCompactINR(customResults.third, currencyFormat)
        }
        VerdictCardData(
            calculatorTitle = resources.getString(R.string.salary_title),
            categoryLabel = "Tax",
            verdictHeadline = verdictHeadline,
            primaryLabel = resources.getString(R.string.salary_monthly_in_hand),
            primaryValue = primaryVal,
            kpis = if (mode == SalaryModeOption.CTC) {
                listOf(
                    resources.getString(R.string.salary_annual_take_home) to compactAnnualInHand,
                    resources.getString(R.string.salary_income_tax_mo) to compactMonthlyTax,
                    resources.getString(R.string.salary_employee_pf) to formatCompactINR(ctcResult.monthlyPf, currencyFormat)
                )
            } else {
                listOf(
                    resources.getString(R.string.salary_monthly_gross) to formatCompactINR(customResults.first, currencyFormat),
                    resources.getString(R.string.salary_total_deductions) to formatCompactINR(customResults.second, currencyFormat)
                )
            }
        )
    }

    val shareSummary = remember(mode, ctcResult, customResults, resources) {
        if (mode == SalaryModeOption.CTC) {
            resources.getString(
                R.string.salary_share_ctc,
                formatCompactINR(ctcResult.annualCtc, currencyFormat),
                currencyFormat.format(ctcResult.monthlyInHand),
                currencyFormat.format(ctcResult.monthlyGross),
                currencyFormat.format(ctcResult.monthlyPf),
                currencyFormat.format(ctcResult.monthlyProfTax),
                currencyFormat.format(ctcResult.monthlyIncomeTax),
                formatCompactINR(ctcResult.annualInHand, currencyFormat)
            )
        } else {
            resources.getString(
                R.string.salary_share_custom,
                currencyFormat.format(customResults.first),
                currencyFormat.format(customResults.second),
                currencyFormat.format(customResults.third)
            )
        }
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.salary_title),
        onBackClick = onBackClick,
        calculatorId = "salary",
        shareSummary = shareSummary,
        verdictHeadline = verdictHeadline,
        verdictCardData = verdictCardData,
        chainInputs = mapOf(
            "ctc" to annualCtc,
            "primary" to if (mode == SalaryModeOption.CTC) ctcResult.monthlyInHand else customResults.third
        )
    ) {
        val tokens = LocalCalcHubTokens.current
        val ctcLabel = stringResource(SalaryModeOption.CTC.labelRes)
        val customLabel = stringResource(SalaryModeOption.CUSTOM.labelRes)
        SegmentedPillGroup(
            options = SalaryModeOption.entries,
            selectedOption = mode,
            onOptionSelected = { mode = it },
            labelProvider = { if (it == SalaryModeOption.CTC) ctcLabel else customLabel },
            modifier = Modifier.fillMaxWidth()
        )

        if (mode == SalaryModeOption.CTC) {
            CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
                ResultRow(stringResource(R.string.salary_monthly_in_hand), currencyFormat.format(ctcResult.monthlyInHand), isTotal = true)
                HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
                ResultRow(stringResource(R.string.salary_monthly_gross), currencyFormat.format(ctcResult.monthlyGross))
                ResultRow(stringResource(R.string.salary_employee_pf), currencyFormat.format(ctcResult.monthlyPf))
                ResultRow(stringResource(R.string.salary_prof_tax), currencyFormat.format(ctcResult.monthlyProfTax))
                ResultRow(stringResource(R.string.salary_income_tax_mo), currencyFormat.format(ctcResult.monthlyIncomeTax))
                ResultRow(stringResource(R.string.salary_annual_take_home), formatCompactINR(ctcResult.annualInHand, currencyFormat))
            }

            StarterPresetChips(
                presets = listOf(
                    StarterPreset(stringResource(R.string.salary_preset_6l)) {
                        annualCtc = 600_000.0
                        variableBonusPct = 0.0
                    },
                    StarterPreset(stringResource(R.string.salary_preset_10l)) {
                        annualCtc = 1_000_000.0
                        variableBonusPct = 10.0
                    },
                    StarterPreset(stringResource(R.string.salary_preset_15l)) {
                        annualCtc = 1_500_000.0
                        variableBonusPct = 10.0
                    },
                    StarterPreset(stringResource(R.string.salary_preset_24l)) {
                        annualCtc = 2_400_000.0
                        variableBonusPct = 15.0
                    }
                )
            )

            CalcHubCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalculatorInput(stringResource(R.string.salary_annual_ctc), annualCtc, { annualCtc = it }, 300_000.0..10_000_000.0, "₹")
                    CalculatorInput(stringResource(R.string.salary_variable_bonus), variableBonusPct, { variableBonusPct = it }, 0.0..30.0, "%")
                    CalculatorInput(stringResource(R.string.salary_basic_pct), basicPctOfFixed, { basicPctOfFixed = it }, 30.0..60.0, "%")
                    CalculatorInput(stringResource(R.string.salary_pf_cap), pfMonthlyCap, { pfMonthlyCap = it }, 0.0..15_000.0, "₹")
                    FinanceTermTooltip(
                        term = stringResource(R.string.salary_tooltip_term),
                        explanation = stringResource(R.string.salary_tooltip_body)
                    )
                }
            }

            StandardDonutCard(
                data = listOf(
                    DonutChartData(ctcResult.monthlyInHand, tokens.gainInk, stringResource(R.string.salary_donut_in_hand)),
                    DonutChartData(ctcResult.monthlyPf + ctcResult.monthlyProfTax, tokens.chartStart, stringResource(R.string.salary_donut_pf_pt)),
                    DonutChartData(ctcResult.monthlyIncomeTax, tokens.lossInk, stringResource(R.string.label_tax))
                ),
                centerLabelText = stringResource(R.string.salary_donut_center)
            )
        } else {
            CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
                ResultRow(stringResource(R.string.salary_gross_salary), currencyFormat.format(customResults.first))
                ResultRow(stringResource(R.string.salary_total_deductions), currencyFormat.format(customResults.second))
                ResultRow(stringResource(R.string.salary_net_salary), currencyFormat.format(customResults.third), isTotal = true)
            }

            CalcHubCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalculatorInput(stringResource(R.string.salary_basic_salary), basicSalary, { basicSalary = it }, 10_000.0..500_000.0, "₹")
                    CalculatorInput(stringResource(R.string.salary_hra), hra, { hra = it }, 0.0..200_000.0, "₹")
                    CalculatorInput(stringResource(R.string.salary_other_allowances), otherAllowances, { otherAllowances = it }, 0.0..100_000.0, "₹")
                    CalculatorInput(stringResource(R.string.salary_pf_deduction), pf, { pf = it }, 0.0..50_000.0, "₹")
                }
            }

            InvestedReturnsDonutCard(
                invested = customResults.third,
                returns = customResults.second,
                investedLabel = stringResource(R.string.salary_donut_take_home),
                returnsLabel = stringResource(R.string.salary_donut_deductions),
                centerLabelText = stringResource(R.string.salary_donut_pay_split),
                useGainLossColors = true
            )
        }
    }
}
