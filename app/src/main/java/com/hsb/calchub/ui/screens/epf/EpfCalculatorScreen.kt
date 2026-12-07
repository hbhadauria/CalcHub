package com.hsb.calchub.ui.screens.epf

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
 * Screen for calculating Employee Provident Fund (EPF) returns.
 */
@Composable
fun EpfCalculatorScreen(onBackClick: () -> Unit) {
    var monthlyContribution by rememberSaveable { mutableDoubleStateOf(5000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(8.25) }
    var timePeriodYears by rememberSaveable { mutableDoubleStateOf(20.0) }

    LearnPresetEffect(calculatorId = "epf") { inputs ->
        inputs["monthly"]?.let { monthlyContribution = it.coerceIn(500.0, 50_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(1.0, 15.0) }
        inputs["years"]?.let { timePeriodYears = it.coerceIn(1.0, 40.0) }
    }

    val results = remember(monthlyContribution, interestRate, timePeriodYears) {
        CalculatorLogic.calculateEPF(monthlyContribution, interestRate, timePeriodYears)
    }

    StandardInvestmentCalculatorLayout(
        title = stringResource(R.string.epf_title),
        calculatorId = "epf",
        onBackClick = onBackClick,
        investedAmount = results.first,
        estimatedReturns = results.second,
        totalValue = results.third
    ) {
        CalculatorInput(
            label = stringResource(R.string.label_monthly_contribution),
            value = monthlyContribution,
            onValueChange = { monthlyContribution = it },
            range = 500.0..50000.0,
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
            range = 1.0..40.0,
            symbol = "Yr"
        )
    }
}
