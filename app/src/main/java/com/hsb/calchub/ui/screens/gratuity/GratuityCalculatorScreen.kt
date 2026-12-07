package com.hsb.calchub.ui.screens.gratuity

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
 * Screen for calculating Gratuity benefits based on salary and tenure.
 */
@Composable
fun GratuityCalculatorScreen(onBackClick: () -> Unit) {
    var lastSalary by rememberSaveable { mutableDoubleStateOf(50000.0) }
    var yearsOfService by rememberSaveable { mutableDoubleStateOf(10.0) }

    LearnPresetEffect(calculatorId = "gratuity") { inputs ->
        inputs["salary"]?.let { lastSalary = it.coerceIn(10_000.0, 500_000.0) }
        inputs["years"]?.let { yearsOfService = it.coerceIn(1.0, 40.0) }
    }
    val results = remember(lastSalary, yearsOfService) {
        CalculatorLogic.calculateGratuity(lastSalary, yearsOfService)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.gratuity_title),
        calculatorId = "gratuity",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.gratuity_total), currencyFormat.format(results.first), isTotal = true)
            ResultRow(stringResource(R.string.gratuity_tax_free), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.gratuity_taxable), currencyFormat.format(results.third))
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.gratuity_last_salary), lastSalary, { lastSalary = it }, 10000.0..500000.0, "₹")
            CalculatorInput(stringResource(R.string.gratuity_years_service), yearsOfService, { yearsOfService = it }, 1.0..40.0, "Yr")
        }
    )
}
