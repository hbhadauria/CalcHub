package com.hsb.calchub.ui.screens.fd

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
import kotlin.math.roundToInt

/**
 * Screen for calculating Fixed Deposit (FD) returns.
 */
@Composable
fun FdCalculatorScreen(onBackClick: () -> Unit) {
    var totalInvestment by rememberSaveable { mutableDoubleStateOf(100000.0) }
    var rateOfInterest by rememberSaveable { mutableDoubleStateOf(6.5) }
    var timePeriodYears by rememberSaveable { mutableDoubleStateOf(5.0) }
    var compoundingFrequency by rememberSaveable { mutableDoubleStateOf(4.0) }

    LearnPresetEffect(calculatorId = "fd") { inputs ->
        inputs["principal"]?.let { totalInvestment = it.coerceIn(5_000.0, 10_000_000.0) }
        inputs["rate"]?.let { rateOfInterest = it.coerceIn(1.0, 15.0) }
        inputs["years"]?.let { timePeriodYears = it.coerceIn(1.0, 25.0) }
        inputs["freq"]?.let { compoundingFrequency = it.coerceIn(1.0, 12.0) }
    }

    val results = remember(totalInvestment, rateOfInterest, timePeriodYears, compoundingFrequency) {
        CalculatorLogic.calculateFD(
            totalInvestment = totalInvestment,
            rateOfInterest = rateOfInterest,
            timePeriodYears = timePeriodYears,
            compoundingFrequency = compoundingFrequency.roundToInt().coerceIn(1, 12)
        )
    }

    StandardInvestmentCalculatorLayout(
        title = stringResource(R.string.fd_title),
        calculatorId = "fd",
        onBackClick = onBackClick,
        investedAmount = results.first,
        estimatedReturns = results.second,
        totalValue = results.third
    ) {
        CalculatorInput(
            label = stringResource(R.string.label_total_investment),
            value = totalInvestment,
            onValueChange = { totalInvestment = it },
            range = 5000.0..10000000.0,
            symbol = "₹"
        )
        CalculatorInput(
            label = stringResource(R.string.fd_rate_of_interest),
            value = rateOfInterest,
            onValueChange = { rateOfInterest = it },
            range = 1.0..15.0,
            symbol = "%"
        )
        CalculatorInput(
            label = stringResource(R.string.label_time_period),
            value = timePeriodYears,
            onValueChange = { timePeriodYears = it },
            range = 1.0..25.0,
            symbol = "Yr"
        )
        CalculatorInput(
            label = stringResource(R.string.compound_interest_freq),
            value = compoundingFrequency,
            onValueChange = { compoundingFrequency = it },
            range = 1.0..12.0,
            symbol = "/yr"
        )
    }
}
