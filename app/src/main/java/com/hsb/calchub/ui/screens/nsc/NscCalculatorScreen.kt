package com.hsb.calchub.ui.screens.nsc

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

/**
 * Screen for calculating National Savings Certificate (NSC) returns.
 */
@Composable
fun NscCalculatorScreen(onBackClick: () -> Unit) {
    var investment by rememberSaveable { mutableDoubleStateOf(100000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(7.7) }

    LearnPresetEffect(calculatorId = "nsc") { inputs ->
        inputs["principal"]?.let { investment = it.coerceIn(1_000.0, 10_000_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(1.0, 15.0) }
    }

    val results = remember(investment, interestRate) {
        CalculatorLogic.calculateNSC(investment, interestRate)
    }

    StandardInvestmentCalculatorLayout(
        title = stringResource(R.string.nsc_title),
        calculatorId = "nsc",
        onBackClick = onBackClick,
        investedAmount = results.first,
        estimatedReturns = results.second,
        totalValue = results.third
    ) {
        val tokens = LocalCalcHubTokens.current
        CalculatorInput(
            label = stringResource(R.string.label_investment_amount),
            value = investment,
            onValueChange = { investment = it },
            range = 1000.0..10000000.0,
            symbol = "₹"
        )
        CalculatorInput(
            label = stringResource(R.string.label_interest_rate_pa),
            value = interestRate,
            onValueChange = { interestRate = it },
            range = 1.0..15.0,
            symbol = "%"
        )
        Text(
            text = stringResource(R.string.nsc_lock_in_note),
            style = MaterialTheme.typography.labelMedium,
            color = tokens.inkSecondary
        )
    }
}
