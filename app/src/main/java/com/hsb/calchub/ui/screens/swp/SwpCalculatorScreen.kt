package com.hsb.calchub.ui.screens.swp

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
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.rememberInrFormat

/**
 * Screen for Systematic Withdrawal Plan (SWP) calculation.
 */
@Composable
fun SwpCalculatorScreen(onBackClick: () -> Unit) {
    var totalInvestment by rememberSaveable { mutableDoubleStateOf(500000.0) }
    var withdrawalPerMonth by rememberSaveable { mutableDoubleStateOf(5000.0) }
    var expectedReturnRate by rememberSaveable { mutableDoubleStateOf(8.0) }
    var timePeriodYears by rememberSaveable { mutableDoubleStateOf(10.0) }

    LearnPresetEffect(calculatorId = "swp") { inputs ->
        inputs["principal"]?.let { totalInvestment = it.coerceIn(10_000.0, 10_000_000.0) }
        inputs["withdrawal"]?.let { withdrawalPerMonth = it.coerceIn(500.0, 100_000.0) }
        inputs["rate"]?.let { expectedReturnRate = it.coerceIn(1.0, 30.0) }
        inputs["years"]?.let { timePeriodYears = it.coerceIn(1.0, 30.0) }
    }

    val results = remember(totalInvestment, withdrawalPerMonth, expectedReturnRate, timePeriodYears) {
        CalculatorLogic.calculateSWP(totalInvestment, withdrawalPerMonth, expectedReturnRate, timePeriodYears)
    }
    val currencyFormat = rememberInrFormat()

    CalculatorScrollScaffold(
        title = stringResource(R.string.swp_title),
        onBackClick = onBackClick,
        calculatorId = "swp"
    ) {
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(stringResource(R.string.swp_initial_investment), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.swp_total_withdrawn), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.swp_final_balance), currencyFormat.format(results.third), isTotal = true)
        }

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(
                    label = stringResource(R.string.label_total_investment),
                    value = totalInvestment,
                    onValueChange = { totalInvestment = it },
                    range = 10000.0..10000000.0,
                    symbol = "₹"
                )
                CalculatorInput(
                    label = stringResource(R.string.swp_withdrawal_per_month),
                    value = withdrawalPerMonth,
                    onValueChange = { withdrawalPerMonth = it },
                    range = 500.0..100000.0,
                    symbol = "₹"
                )
                CalculatorInput(
                    label = stringResource(R.string.label_expected_return_rate_pa),
                    value = expectedReturnRate,
                    onValueChange = { expectedReturnRate = it },
                    range = 1.0..30.0,
                    symbol = "%"
                )
                CalculatorInput(
                    label = stringResource(R.string.label_time_period),
                    value = timePeriodYears,
                    onValueChange = { timePeriodYears = it },
                    range = 1.0..30.0,
                    symbol = "Yr"
                )
            }
        }
    }
}
