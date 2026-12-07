package com.hsb.calchub.ui.screens.flat_vs_reducing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.hsb.calchub.R
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StandardResultsCalculatorLayout
import com.hsb.calchub.ui.components.rememberInrFormat

/**
 * Screen for comparing Flat Rate vs Reducing Rate loans.
 */
@Composable
fun FlatVsReducingCalculatorScreen(onBackClick: () -> Unit) {
    var loanAmount by rememberSaveable { mutableDoubleStateOf(500000.0) }
    var flatRate by rememberSaveable { mutableDoubleStateOf(10.0) }
    var tenureYears by rememberSaveable { mutableDoubleStateOf(5.0) }

    LearnPresetEffect(calculatorId = "flat_vs_reducing") { inputs ->
        inputs["principal"]?.let { loanAmount = it.coerceIn(10_000.0, 10_000_000.0) }
        inputs["rate"]?.let { flatRate = it.coerceIn(1.0, 30.0) }
        inputs["years"]?.let { tenureYears = it.coerceIn(1.0, 30.0) }
    }
    val results = remember(loanAmount, flatRate, tenureYears) {
        CalculatorLogic.calculateFlatVsReducing(loanAmount, flatRate, tenureYears)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.flat_vs_reducing_title),
        calculatorId = "flat_vs_reducing",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.flat_vs_reducing_flat_emi), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.flat_vs_reducing_reducing_emi), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.flat_vs_reducing_monthly_savings), currencyFormat.format(results.third), isTotal = true)
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.label_loan_amount), loanAmount, { loanAmount = it }, 10000.0..10000000.0, "₹")
            CalculatorInput(stringResource(R.string.flat_vs_reducing_annual_rate), flatRate, { flatRate = it }, 1.0..30.0, "%")
            CalculatorInput(stringResource(R.string.label_tenure), tenureYears, { tenureYears = it }, 1.0..30.0, "Yr")
        }
    )
}
