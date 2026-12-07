package com.hsb.calchub.ui.screens.ssy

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
 * Screen for Sukanya Samriddhi Yojana (SSY) calculation.
 */
@Composable
fun SsyCalculatorScreen(onBackClick: () -> Unit) {
    var yearlyDeposit by rememberSaveable { mutableDoubleStateOf(50000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(8.2) }
    var timePeriodYears by rememberSaveable { mutableDoubleStateOf(21.0) }

    LearnPresetEffect(calculatorId = "ssy") { inputs ->
        inputs["yearly"]?.let { yearlyDeposit = it.coerceIn(250.0, 150_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(1.0, 15.0) }
        inputs["years"]?.let { timePeriodYears = it.coerceIn(15.0, 21.0) }
    }

    val results = remember(yearlyDeposit, interestRate, timePeriodYears) {
        CalculatorLogic.calculateSSY(yearlyDeposit, interestRate, timePeriodYears)
    }

    StandardInvestmentCalculatorLayout(
        title = stringResource(R.string.ssy_title),
        calculatorId = "ssy",
        onBackClick = onBackClick,
        investedAmount = results.first,
        estimatedReturns = results.second,
        totalValue = results.third
    ) {
        CalculatorInput(
            label = stringResource(R.string.ssy_yearly_deposit),
            value = yearlyDeposit,
            onValueChange = { yearlyDeposit = it },
            range = 250.0..150000.0,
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
            label = stringResource(R.string.ssy_maturity_period),
            value = timePeriodYears,
            onValueChange = { timePeriodYears = it },
            range = 15.0..21.0,
            symbol = "Yr"
        )
    }
}
