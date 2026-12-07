package com.hsb.calchub.ui.screens.tds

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
 * Screen for Tax Deducted at Source (TDS) calculation.
 */
@Composable
fun TdsCalculatorScreen(onBackClick: () -> Unit) {
    var amount by rememberSaveable { mutableDoubleStateOf(100000.0) }
    var tdsRate by rememberSaveable { mutableDoubleStateOf(10.0) }

    LearnPresetEffect(calculatorId = "tds") { inputs ->
        inputs["gross"]?.let { amount = it.coerceIn(1_000.0, 10_000_000.0) }
        inputs["rate"]?.let { tdsRate = it.coerceIn(1.0, 30.0) }
    }
    val results = remember(amount, tdsRate) {
        CalculatorLogic.calculateTDS(amount, tdsRate)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.tds_title),
        calculatorId = "tds",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.tds_gross_amount), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.tds_deducted), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.label_net_amount), currencyFormat.format(results.third), isTotal = true)
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.tds_gross_amount), amount, { amount = it }, 1000.0..10000000.0, "₹")
            CalculatorInput(stringResource(R.string.tds_rate), tdsRate, { tdsRate = it }, 1.0..30.0, "%")
        },
        footerContent = {
            InvestedReturnsDonutCard(
                invested = results.third,
                returns = results.second,
                investedLabel = stringResource(R.string.label_net_amount),
                returnsLabel = stringResource(R.string.tds_label),
                useGainLossColors = true
            )
        }
    )
}
