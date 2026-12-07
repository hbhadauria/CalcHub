package com.hsb.calchub.ui.screens.loan_prepayment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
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
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

/**
 * Screen for simulating Loan Prepayment savings from extra monthly EMIs and lump-sum prepayments.
 */
@Composable
fun LoanPrepaymentCalculatorScreen(onBackClick: () -> Unit) {
    var loanAmount by rememberSaveable { mutableDoubleStateOf(3_000_000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(8.5) }
    var tenureYears by rememberSaveable { mutableDoubleStateOf(20.0) }
    var extraMonthly by rememberSaveable { mutableDoubleStateOf(5_000.0) }
    var lumpSum by rememberSaveable { mutableDoubleStateOf(200_000.0) }

    LearnPresetEffect(calculatorId = "loan_prepayment") { inputs ->
        inputs["principal"]?.let { loanAmount = it.coerceIn(100_000.0, 50_000_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(5.0, 20.0) }
        inputs["years"]?.let { tenureYears = it.coerceIn(1.0, 30.0) }
        inputs["extra"]?.let { extraMonthly = it.coerceIn(0.0, 200_000.0) }
        inputs["lump"]?.let { lumpSum = it.coerceIn(0.0, 5_000_000.0) }
    }

    val result = remember(loanAmount, interestRate, tenureYears, extraMonthly, lumpSum) {
        CalculatorLogic.calculateLoanPrepayment(
            loanAmount = loanAmount,
            interestRate = interestRate,
            tenureYears = tenureYears,
            extraMonthlyPayment = extraMonthly,
            lumpSumPrepayment = lumpSum
        )
    }
    val currencyFormat = rememberInrFormat()

    CalculatorScrollScaffold(
        title = stringResource(R.string.prepay_title),
        onBackClick = onBackClick,
        calculatorId = "loan_prepayment",
        learnMetrics = result.interestSaved to 0.0
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(stringResource(R.string.prepay_interest_saved), formatCompactINR(result.interestSaved, currencyFormat), isTotal = true)
            HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
            val yrsSaved = result.monthsSaved / 12
            val mosSaved = result.monthsSaved % 12
            ResultRow(
                stringResource(R.string.prepay_tenure_reduced),
                stringResource(R.string.prepay_tenure_reduced_val, yrsSaved, mosSaved, result.monthsSaved)
            )
            ResultRow(
                stringResource(R.string.prepay_base_emi),
                stringResource(R.string.format_per_month, currencyFormat.format(result.baseEmi))
            )
            ResultRow(stringResource(R.string.prepay_new_interest), formatCompactINR(result.newTotalInterest, currencyFormat))
        }

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(stringResource(R.string.label_loan_amount), loanAmount, { loanAmount = it }, 100_000.0..50_000_000.0, "₹")
                CalculatorInput(stringResource(R.string.label_interest_rate_pa), interestRate, { interestRate = it }, 5.0..20.0, "%")
                CalculatorInput(stringResource(R.string.label_tenure), tenureYears, { tenureYears = it }, 1.0..30.0, "Yr")
                HorizontalDivider(color = tokens.cardBorder)
                CalculatorInput(stringResource(R.string.prepay_extra_monthly), extraMonthly, { extraMonthly = it }, 0.0..200_000.0, "₹")
                CalculatorInput(stringResource(R.string.prepay_lump_sum), lumpSum, { lumpSum = it }, 0.0..5_000_000.0, "₹")
            }
        }

        InvestedReturnsDonutCard(
            invested = result.interestSaved,
            returns = result.newTotalInterest,
            investedLabel = stringResource(R.string.prepay_donut_saved),
            returnsLabel = stringResource(R.string.prepay_donut_paid),
            centerLabelText = stringResource(R.string.prepay_donut_center),
            useGainLossColors = true
        )
    }
}
