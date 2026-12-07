package com.hsb.calchub.ui.screens.cagr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.rememberInrFormat
import java.util.Locale

/**
 * Screen for calculating Compound Annual Growth Rate (CAGR).
 */
@Composable
fun CagrCalculatorScreen(onBackClick: () -> Unit) {
    var initialValue by rememberSaveable { mutableDoubleStateOf(100000.0) }
    var finalValue by rememberSaveable { mutableDoubleStateOf(200000.0) }
    var years by rememberSaveable { mutableDoubleStateOf(5.0) }

    LearnPresetEffect(calculatorId = "cagr") { inputs ->
        inputs["initial"]?.let { initialValue = it.coerceIn(1_000.0, 10_000_000.0) }
        inputs["final"]?.let { finalValue = it.coerceIn(1_000.0, 10_000_000.0) }
        inputs["years"]?.let { years = it.coerceIn(1.0, 30.0) }
    }
    val results = remember(initialValue, finalValue, years) {
        CalculatorLogic.calculateCAGR(initialValue, finalValue, years)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    CalculatorScrollScaffold(
        title = stringResource(R.string.cagr_title),
        onBackClick = onBackClick,
        calculatorId = "cagr",
        learnMetrics = results.first to 0.0
    ) {
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(stringResource(R.string.cagr_label), String.format(Locale.US, "%.2f%%", results.first), isTotal = true)
            ResultRow(stringResource(R.string.cagr_total_return), String.format(Locale.US, "%.2f%%", results.second))
            ResultRow(stringResource(R.string.cagr_absolute_gain), currencyFormat.format(results.third))
        }

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(stringResource(R.string.cagr_initial_value), initialValue, { initialValue = it }, 1000.0..10000000.0, "₹")
                CalculatorInput(stringResource(R.string.cagr_final_value), finalValue, { finalValue = it }, 1000.0..10000000.0, "₹")
                CalculatorInput(stringResource(R.string.label_time_period), years, { years = it }, 1.0..30.0, "Yr")
            }
        }

        InvestedReturnsDonutCard(
            invested = initialValue,
            returns = results.third,
            investedLabel = stringResource(R.string.cagr_donut_initial),
            returnsLabel = stringResource(R.string.cagr_donut_gain)
        )
    }
}
