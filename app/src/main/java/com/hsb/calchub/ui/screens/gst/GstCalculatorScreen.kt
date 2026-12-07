package com.hsb.calchub.ui.screens.gst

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
 * Screen for calculating Goods and Services Tax (GST).
 */
@Composable
fun GstCalculatorScreen(onBackClick: () -> Unit) {
    var amount by rememberSaveable { mutableDoubleStateOf(10000.0) }
    var gstRate by rememberSaveable { mutableDoubleStateOf(18.0) }
    var isInclusive by rememberSaveable { mutableStateOf(false) }

    LearnPresetEffect(calculatorId = "gst") { inputs ->
        inputs["amount"]?.let { amount = it.coerceIn(100.0, 10_000_000.0) }
        inputs["rate"]?.let { gstRate = it.coerceIn(0.0, 28.0) }
        inputs["inclusive"]?.let { isInclusive = it > 0.5 }
    }
    val results = remember(amount, gstRate, isInclusive) {
        CalculatorLogic.calculateGST(amount, gstRate, isInclusive)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.gst_title),
        calculatorId = "gst",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.gst_base_amount), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.gst_amount), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.gst_total_amount), currencyFormat.format(results.third), isTotal = true)
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.gst_input_amount), amount, { amount = it }, 100.0..10000000.0, "₹")
            CalculatorInput(stringResource(R.string.gst_rate), gstRate, { gstRate = it }, 0.0..28.0, "%")
            ThemedCheckboxRow(
                label = stringResource(R.string.gst_inclusive),
                checked = isInclusive,
                onCheckedChange = { isInclusive = it }
            )
        }
    )
}
