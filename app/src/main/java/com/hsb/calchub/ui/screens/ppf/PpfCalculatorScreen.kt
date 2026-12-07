package com.hsb.calchub.ui.screens.ppf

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
 * Screen for Public Provident Fund (PPF) calculation.
 */
@Composable
fun PpfCalculatorScreen(onBackClick: () -> Unit) {
    var yearlyInvestment by rememberSaveable { mutableDoubleStateOf(100000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(7.1) }
    var timePeriodYears by rememberSaveable { mutableDoubleStateOf(15.0) }

    LearnPresetEffect(calculatorId = "ppf") { inputs ->
        inputs["yearly"]?.let { yearlyInvestment = it.coerceIn(500.0, 150_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(1.0, 15.0) }
        inputs["years"]?.let { timePeriodYears = it.coerceIn(15.0, 50.0) }
    }

    val results = remember(yearlyInvestment, interestRate, timePeriodYears) {
        CalculatorLogic.calculatePPF(yearlyInvestment, interestRate, timePeriodYears)
    }

    StandardInvestmentCalculatorLayout(
        title = stringResource(R.string.ppf_title),
        calculatorId = "ppf",
        onBackClick = onBackClick,
        investedAmount = results.first,
        estimatedReturns = results.second,
        totalValue = results.third
    ) {
        CalculatorInput(
            label = stringResource(R.string.label_yearly_investment),
            value = yearlyInvestment,
            onValueChange = { yearlyInvestment = it },
            range = 500.0..150000.0,
            symbol = "₹"
        )
        CalculatorInput(
            label = stringResource(R.string.label_interest_rate_pa),
            value = interestRate,
            onValueChange = { interestRate = it },
            range = 1.0..15.0,
            symbol = "%"
        )
        CalculatorInput(
            label = stringResource(R.string.label_time_period),
            value = timePeriodYears,
            onValueChange = { timePeriodYears = it },
            range = 15.0..50.0,
            symbol = "Yr"
        )
    }
}
