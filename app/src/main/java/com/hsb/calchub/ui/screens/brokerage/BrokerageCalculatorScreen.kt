package com.hsb.calchub.ui.screens.brokerage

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
 * Screen for calculating Stock Brokerage charges.
 */
@Composable
fun BrokerageCalculatorScreen(onBackClick: () -> Unit) {
    var tradeValue by rememberSaveable { mutableDoubleStateOf(100000.0) }
    var brokerageRate by rememberSaveable { mutableDoubleStateOf(0.03) }
    var isIntraday by rememberSaveable { mutableStateOf(false) }

    LearnPresetEffect(calculatorId = "brokerage") { inputs ->
        inputs["value"]?.let { tradeValue = it.coerceIn(1_000.0, 10_000_000.0) }
        inputs["rate"]?.let { brokerageRate = it.coerceIn(0.01, 1.0) }
        inputs["intraday"]?.let { isIntraday = it > 0.5 }
    }
    val results = remember(tradeValue, brokerageRate, isIntraday) {
        CalculatorLogic.calculateBrokerage(tradeValue, brokerageRate, isIntraday)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.brokerage_title),
        calculatorId = "brokerage",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.brokerage_trade_value), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.brokerage_total_charges), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.label_net_amount), currencyFormat.format(results.third), isTotal = true)
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.brokerage_trade_value), tradeValue, { tradeValue = it }, 1000.0..10000000.0, "₹")
            CalculatorInput(stringResource(R.string.brokerage_rate), brokerageRate, { brokerageRate = it }, 0.01..1.0, "%")
            ThemedCheckboxRow(
                label = stringResource(R.string.brokerage_intraday),
                checked = isIntraday,
                onCheckedChange = { isIntraday = it }
            )
        }
    )
}
