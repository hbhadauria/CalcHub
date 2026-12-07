package com.hsb.calchub.ui.screens.hra

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.hsb.calchub.ui.components.ThemedCheckboxRow
import com.hsb.calchub.ui.components.rememberInrFormat

/**
 * Screen for calculating House Rent Allowance (HRA) exemption.
 */
@Composable
fun HraCalculatorScreen(onBackClick: () -> Unit) {
    var basicSalary by rememberSaveable { mutableDoubleStateOf(500000.0) }
    var hraReceived by rememberSaveable { mutableDoubleStateOf(200000.0) }
    var rentPaid by rememberSaveable { mutableDoubleStateOf(180000.0) }
    var isMetroCity by rememberSaveable { mutableStateOf(true) }

    LearnPresetEffect(calculatorId = "hra") { inputs ->
        inputs["basic"]?.let { basicSalary = it.coerceIn(100_000.0, 5_000_000.0) }
        inputs["hra"]?.let { hraReceived = it.coerceIn(0.0, 2_000_000.0) }
        inputs["rent"]?.let { rentPaid = it.coerceIn(0.0, 2_000_000.0) }
        inputs["metro"]?.let { isMetroCity = it > 0.5 }
    }

    val results = remember(basicSalary, hraReceived, rentPaid, isMetroCity) {
        CalculatorLogic.calculateHRA(basicSalary, hraReceived, rentPaid, isMetroCity)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.hra_title),
        calculatorId = "hra",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.hra_received), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.hra_exempted), currencyFormat.format(results.second), isTotal = true)
            ResultRow(stringResource(R.string.hra_taxable), currencyFormat.format(results.third))
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.hra_basic_annual), basicSalary, { basicSalary = it }, 100000.0..5000000.0, "₹")
            CalculatorInput(stringResource(R.string.hra_received_annual), hraReceived, { hraReceived = it }, 0.0..2000000.0, "₹")
            CalculatorInput(stringResource(R.string.hra_rent_annual), rentPaid, { rentPaid = it }, 0.0..2000000.0, "₹")
            ThemedCheckboxRow(
                label = stringResource(R.string.hra_metro_city),
                checked = isMetroCity,
                onCheckedChange = { isMetroCity = it }
            )
        }
    )
}
