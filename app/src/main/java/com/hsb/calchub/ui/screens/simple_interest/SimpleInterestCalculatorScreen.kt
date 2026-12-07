package com.hsb.calchub.ui.screens.simple_interest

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
import com.hsb.calchub.ui.components.StandardInvestmentCalculatorLayout

/**
 * Screen for Simple Interest calculation.
 */
@Composable
fun SimpleInterestCalculatorScreen(onBackClick: () -> Unit) {
    var principal by rememberSaveable { mutableDoubleStateOf(100000.0) }
    var rate by rememberSaveable { mutableDoubleStateOf(8.0) }
    var timeYears by rememberSaveable { mutableDoubleStateOf(5.0) }

    LearnPresetEffect(calculatorId = "simple_interest") { inputs ->
        inputs["principal"]?.let { principal = it.coerceIn(1_000.0, 10_000_000.0) }
        inputs["rate"]?.let { rate = it.coerceIn(1.0, 30.0) }
        inputs["years"]?.let { timeYears = it.coerceIn(1.0, 30.0) }
    }
    val results = remember(principal, rate, timeYears) {
        CalculatorLogic.calculateSimpleInterest(principal, rate, timeYears)
    }

    StandardInvestmentCalculatorLayout(
        title = stringResource(R.string.simple_interest_title),
        calculatorId = "simple_interest",
        onBackClick = onBackClick,
        investedAmount = results.first,
        estimatedReturns = results.second,
        totalValue = results.third,
        investedLabel = stringResource(R.string.label_principal),
        returnsLabel = stringResource(R.string.label_interest)
    ) {
        CalculatorInput(stringResource(R.string.label_principal_amount), principal, { principal = it }, 1000.0..10000000.0, "₹")
        CalculatorInput(stringResource(R.string.label_interest_rate), rate, { rate = it }, 1.0..30.0, "%")
        CalculatorInput(stringResource(R.string.label_time_period), timeYears, { timeYears = it }, 1.0..30.0, "Yr")
    }
}
