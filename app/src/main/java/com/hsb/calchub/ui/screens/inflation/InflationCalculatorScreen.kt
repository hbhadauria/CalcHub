package com.hsb.calchub.ui.screens.inflation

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
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StandardResultsCalculatorLayout
import com.hsb.calchub.ui.components.rememberInrFormat

/**
 * Screen for calculating the impact of inflation over time.
 */
@Composable
fun InflationCalculatorScreen(onBackClick: () -> Unit) {
    var currentPrice by rememberSaveable { mutableDoubleStateOf(10000.0) }
    var inflationRate by rememberSaveable { mutableDoubleStateOf(6.0) }
    var years by rememberSaveable { mutableDoubleStateOf(10.0) }

    LearnPresetEffect(calculatorId = "inflation") { inputs ->
        inputs["price"]?.let { currentPrice = it.coerceIn(100.0, 10_000_000.0) }
        inputs["rate"]?.let { inflationRate = it.coerceIn(1.0, 20.0) }
        inputs["years"]?.let { years = it.coerceIn(1.0, 50.0) }
    }
    val results = remember(currentPrice, inflationRate, years) {
        CalculatorLogic.calculateInflation(currentPrice, inflationRate, years)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.inflation_title),
        calculatorId = "inflation",
        onBackClick = onBackClick,
        learnMetrics = results.third to 0.0,
        resultsContent = {
            ResultRow(stringResource(R.string.inflation_current_price), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.inflation_price_increase), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.inflation_future_price), currencyFormat.format(results.third), isTotal = true)
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.inflation_current_price), currentPrice, { currentPrice = it }, 100.0..10000000.0, "₹")
            CalculatorInput(stringResource(R.string.label_inflation_rate), inflationRate, { inflationRate = it }, 1.0..20.0, "%")
            CalculatorInput(stringResource(R.string.label_time_period), years, { years = it }, 1.0..50.0, "Yr")
        },
        footerContent = {
            InvestedReturnsDonutCard(
                invested = currentPrice,
                returns = results.second,
                investedLabel = stringResource(R.string.label_current),
                returnsLabel = stringResource(R.string.inflation_donut_increase)
            )
        }
    )
}
