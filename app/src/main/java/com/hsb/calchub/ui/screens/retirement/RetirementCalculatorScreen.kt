package com.hsb.calchub.ui.screens.retirement

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.data.repository.RecentCalculation
import com.hsb.calchub.data.repository.SavedScenario
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.FireTimelineChart
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.OdometerText
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val ROUTE_RETIREMENT = "retirement"

/**
 * Interactive Retirement & FIRE planner featuring target corpus verdict, Age 18–85 timeline chart,
 * total contribution vs growth breakdown, and safe age invariant guards.
 */
@Composable
fun RetirementCalculatorScreen(onBackClick: () -> Unit) {
    val userDataRepository = LocalAppContainer.current.userDataRepository
    val resources = LocalResources.current

    var currentAge by rememberSaveable { mutableDoubleStateOf(28.0) }
    var retirementAge by rememberSaveable { mutableDoubleStateOf(55.0) }
    var monthlyExpenses by rememberSaveable { mutableDoubleStateOf(60_000.0) }
    var inflationRate by rememberSaveable { mutableDoubleStateOf(6.0) }
    var expectedReturn by rememberSaveable { mutableDoubleStateOf(12.0) }

    LearnPresetEffect(calculatorId = ROUTE_RETIREMENT) { inputs ->
        inputs["age"]?.let { currentAge = it.coerceIn(18.0, 60.0) }
        inputs["retireAge"]?.let { retirementAge = it.coerceIn((currentAge + 1.0).coerceAtMost(74.0), 75.0) }
        inputs["expense"]?.let { monthlyExpenses = it.coerceIn(10_000.0, 300_000.0) }
        inputs["inflation"]?.let { inflationRate = it.coerceIn(3.0, 12.0) }
        inputs["rate"]?.let { expectedReturn = it.coerceIn(6.0, 18.0) }
    }

    val safeCurrentAge = currentAge.coerceIn(18.0, 69.0)
    val safeRetireAge = retirementAge.coerceIn(safeCurrentAge + 1.0, 75.0)
    val yearsToRetire = (safeRetireAge - safeCurrentAge).coerceAtLeast(1.0)

    val (monthlySip, corpusNeeded, futureAnnualExpenses) = remember(
        safeCurrentAge,
        safeRetireAge,
        monthlyExpenses,
        inflationRate,
        expectedReturn
    ) {
        CalculatorLogic.calculateRetirement(
            currentAge = safeCurrentAge,
            retirementAge = safeRetireAge,
            monthlyExpenses = monthlyExpenses,
            inflationRate = inflationRate,
            expectedReturn = expectedReturn
        )
    }

    val safeMonthlySip = if (monthlySip.isFinite()) monthlySip.coerceAtLeast(0.0) else 0.0
    val safeCorpus = if (corpusNeeded.isFinite()) corpusNeeded.coerceAtLeast(0.0) else 0.0
    val totalContributed = safeMonthlySip * yearsToRetire * 12.0
    val wealthCompounded = (safeCorpus - totalContributed).coerceAtLeast(0.0)

    val inrFormat = rememberInrFormat()
    val compactCorpus = remember(safeCorpus) { formatCompactINR(safeCorpus, inrFormat) }
    val compactSip = remember(safeMonthlySip) { formatCompactINR(safeMonthlySip, inrFormat) }

    LaunchedEffect(safeCurrentAge, safeRetireAge, monthlyExpenses, compactCorpus, resources) {
        userDataRepository.updateLastUsed(
            RecentCalculation(
                route = ROUTE_RETIREMENT,
                calculatorName = resources.getString(R.string.retirement_recent_name),
                paramsSummary = resources.getString(
                    R.string.retirement_recent_params,
                    safeCurrentAge.roundToInt(),
                    safeRetireAge.roundToInt(),
                    inrFormat.format(monthlyExpenses)
                ),
                formattedValue = compactCorpus,
                secondarySummary = resources.getString(R.string.retirement_recent_secondary, compactSip)
            )
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val saveToVault: () -> Unit = {
        userDataRepository.saveScenario(
            SavedScenario(
                id = "fire_${System.currentTimeMillis()}",
                route = ROUTE_RETIREMENT,
                title = resources.getString(R.string.retirement_vault_title, safeRetireAge.roundToInt()),
                summary = resources.getString(R.string.retirement_vault_summary, inrFormat.format(monthlyExpenses)),
                resultFormatted = compactCorpus,
                inputs = mapOf(
                    "age" to safeCurrentAge,
                    "retireAge" to safeRetireAge,
                    "expense" to monthlyExpenses,
                    "inflation" to inflationRate,
                    "rate" to expectedReturn
                )
            )
        )
        scope.launch {
            snackbarHostState.showSnackbar(resources.getString(R.string.retirement_vault_snackbar, compactCorpus))
        }
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.retirement_title),
        onBackClick = onBackClick,
        calculatorId = ROUTE_RETIREMENT,
        onSaveScenario = saveToVault,
        verticalSpacing = 14.dp,
        bottomSpacerHeight = 24.dp
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            useGradientBorder = true
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tokens.accentPrimary)
                )
                Text(
                    text = stringResource(R.string.retirement_target_corpus_at, safeRetireAge.roundToInt()),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.accentPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            OdometerText(
                text = compactCorpus,
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = tokens.inkPrimary,
                highlightLedger = true,
                useDotMatrixInMatrixSkin = true
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = tokens.cardBorder)
            Spacer(modifier = Modifier.height(10.dp))
            ResultRow(
                stringResource(R.string.retirement_monthly_sip_needed),
                stringResource(R.string.format_per_month, inrFormat.format(safeMonthlySip)),
                isTotal = true
            )
            ResultRow(
                stringResource(R.string.retirement_annual_expense_at, safeRetireAge.roundToInt()),
                formatCompactINR(if (futureAnnualExpenses.isFinite()) futureAnnualExpenses else 0.0, inrFormat)
            )
            ResultRow(
                stringResource(R.string.retirement_horizon),
                stringResource(R.string.format_years, yearsToRetire.roundToInt())
            )
        }

        CalcHubCard {
            CalculatorInput(
                label = stringResource(R.string.label_current_age),
                value = safeCurrentAge,
                onValueChange = { next ->
                    currentAge = next
                    if (retirementAge <= next) {
                        retirementAge = (next + 1.0).coerceAtMost(75.0)
                    }
                },
                range = 18.0..60.0,
                symbol = "Yr"
            )
            Spacer(modifier = Modifier.height(10.dp))
            CalculatorInput(
                label = stringResource(R.string.retirement_target_age),
                value = safeRetireAge,
                onValueChange = { next ->
                    retirementAge = next.coerceAtLeast(safeCurrentAge + 1.0)
                },
                range = (safeCurrentAge + 1.0).coerceAtMost(74.0)..75.0,
                symbol = "Yr"
            )
            Spacer(modifier = Modifier.height(10.dp))
            CalculatorInput(
                label = stringResource(R.string.retirement_current_expenses),
                value = monthlyExpenses,
                onValueChange = { monthlyExpenses = it },
                range = 10_000.0..300_000.0,
                symbol = "₹"
            )
            Spacer(modifier = Modifier.height(10.dp))
            CalculatorInput(
                label = stringResource(R.string.label_expected_inflation_pa),
                value = inflationRate,
                onValueChange = { inflationRate = it },
                range = 3.0..12.0,
                symbol = "%"
            )
            Spacer(modifier = Modifier.height(10.dp))
            CalculatorInput(
                label = stringResource(R.string.label_expected_return_pa),
                value = expectedReturn,
                onValueChange = { expectedReturn = it },
                range = 6.0..18.0,
                symbol = "%"
            )
        }

        FireTimelineChart(
            currentAge = safeCurrentAge.roundToInt(),
            retireAge = safeRetireAge.roundToInt()
        )

        InvestedReturnsDonutCard(
            invested = totalContributed,
            returns = wealthCompounded,
            investedLabel = stringResource(R.string.retirement_donut_invested),
            returnsLabel = stringResource(R.string.retirement_donut_returns),
            centerLabelText = stringResource(R.string.retirement_donut_center)
        )

        SnackbarHost(hostState = snackbarHostState)
    }
}
