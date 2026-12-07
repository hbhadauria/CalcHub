package com.hsb.calchub.ui.screens.margin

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
 * Screen for calculating margin requirements for trading.
 */
@Composable
fun MarginCalculatorScreen(onBackClick: () -> Unit) {
    var quantity by rememberSaveable { mutableDoubleStateOf(100.0) }
    var price by rememberSaveable { mutableDoubleStateOf(500.0) }
    var leverage by rememberSaveable { mutableDoubleStateOf(5.0) }

    LearnPresetEffect(calculatorId = "margin") { inputs ->
        inputs["qty"]?.let { quantity = it.coerceIn(1.0, 10_000.0) }
        inputs["price"]?.let { price = it.coerceIn(1.0, 100_000.0) }
        inputs["leverage"]?.let { leverage = it.coerceIn(1.0, 20.0) }
    }
    val results = remember(quantity, price, leverage) {
        CalculatorLogic.calculateMargin(quantity, price, leverage)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.margin_title),
        calculatorId = "margin",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.margin_required), currencyFormat.format(results.first), isTotal = true)
            ResultRow(stringResource(R.string.margin_exposure), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.label_total_value), currencyFormat.format(results.third))
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.label_quantity), quantity, { quantity = it }, 1.0..10000.0, "Qty")
            CalculatorInput(stringResource(R.string.label_price_per_share), price, { price = it }, 1.0..100000.0, "₹", allowDecimal = true)
            CalculatorInput(stringResource(R.string.margin_leverage), leverage, { leverage = it }, 1.0..20.0, "x")
        }
    )
}
