package com.hsb.calchub.ui.screens.apy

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
 * Screen for calculating Atal Pension Yojana (APY) contributions and returns.
 */
@Composable
fun ApyCalculatorScreen(onBackClick: () -> Unit) {
    var currentAge by rememberSaveable { mutableDoubleStateOf(25.0) }
    var pensionAmount by rememberSaveable { mutableDoubleStateOf(5000.0) }

    LearnPresetEffect(calculatorId = "apy") { inputs ->
        inputs["age"]?.let { currentAge = it.coerceIn(18.0, 40.0) }
        inputs["pension"]?.let { pensionAmount = it.coerceIn(1000.0, 5000.0) }
    }
    val results = remember(currentAge, pensionAmount) {
        CalculatorLogic.calculateAPY(currentAge, pensionAmount)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.apy_title),
        calculatorId = "apy",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.label_monthly_contribution), currencyFormat.format(results.first), isTotal = true)
            ResultRow(stringResource(R.string.apy_total_contribution), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.apy_monthly_pension_60), currencyFormat.format(results.third))
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.label_current_age), currentAge, { currentAge = it }, 18.0..40.0, "Yr")
            CalculatorInput(stringResource(R.string.apy_desired_pension), pensionAmount, { pensionAmount = it }, 1000.0..5000.0, "₹")
        }
    )
}
