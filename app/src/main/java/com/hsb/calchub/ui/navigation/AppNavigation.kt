package com.hsb.calchub.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.hsb.calchub.ui.components.LocalIsTwoPaneLayout
import com.hsb.calchub.ui.components.LocalNavigateToCalculator
import com.hsb.calchub.ui.screens.MainScreen
import com.hsb.calchub.ui.screens.apy.ApyCalculatorScreen
import com.hsb.calchub.ui.screens.brokerage.BrokerageCalculatorScreen
import com.hsb.calchub.ui.screens.buy_vs_rent.BuyVsRentCalculatorScreen
import com.hsb.calchub.ui.screens.cagr.CagrCalculatorScreen
import com.hsb.calchub.ui.screens.capital_gains.CapitalGainsCalculatorScreen
import com.hsb.calchub.ui.screens.car_loan_emi.CarLoanEmiCalculatorScreen
import com.hsb.calchub.ui.screens.compound_interest.CompoundInterestCalculatorScreen
import com.hsb.calchub.ui.screens.credit_card_emi.CreditCardEmiCalculatorScreen
import com.hsb.calchub.ui.screens.emi.EmiCalculatorScreen
import com.hsb.calchub.ui.screens.epf.EpfCalculatorScreen
import com.hsb.calchub.ui.screens.fd.FdCalculatorScreen
import com.hsb.calchub.ui.screens.fire.FireCalculatorScreen
import com.hsb.calchub.ui.screens.flat_vs_reducing.FlatVsReducingCalculatorScreen
import com.hsb.calchub.ui.screens.freelance_tax.FreelanceTaxCalculatorScreen
import com.hsb.calchub.ui.screens.goal_sip.GoalSipCalculatorScreen
import com.hsb.calchub.ui.screens.gratuity.GratuityCalculatorScreen
import com.hsb.calchub.ui.screens.gst.GstCalculatorScreen
import com.hsb.calchub.ui.screens.home_loan_emi.HomeLoanEmiCalculatorScreen
import com.hsb.calchub.ui.screens.hra.HraCalculatorScreen
import com.hsb.calchub.ui.screens.income_tax.IncomeTaxCalculatorScreen
import com.hsb.calchub.ui.screens.inflation.InflationCalculatorScreen
import com.hsb.calchub.ui.screens.loan_prepayment.LoanPrepaymentCalculatorScreen
import com.hsb.calchub.ui.screens.lumpsum.LumpsumCalculatorScreen
import com.hsb.calchub.ui.screens.margin.MarginCalculatorScreen
import com.hsb.calchub.ui.screens.mf_returns.MfReturnsCalculatorScreen
import com.hsb.calchub.ui.screens.nps.NpsCalculatorScreen
import com.hsb.calchub.ui.screens.nsc.NscCalculatorScreen
import com.hsb.calchub.ui.screens.post_office_mis.PostOfficeMisCalculatorScreen
import com.hsb.calchub.ui.screens.ppf.PpfCalculatorScreen
import com.hsb.calchub.ui.screens.rd.RdCalculatorScreen
import com.hsb.calchub.ui.screens.retirement.RetirementCalculatorScreen
import com.hsb.calchub.ui.screens.salary.SalaryCalculatorScreen
import com.hsb.calchub.ui.screens.scss.ScssCalculatorScreen
import com.hsb.calchub.ui.screens.simple_interest.SimpleInterestCalculatorScreen
import com.hsb.calchub.ui.screens.sip.SipCalculatorScreen
import com.hsb.calchub.ui.screens.spend_vs_invest.SpendVsInvestCalculatorScreen
import com.hsb.calchub.ui.screens.ssy.SsyCalculatorScreen
import com.hsb.calchub.ui.screens.step_up_sip.StepUpSipCalculatorScreen
import com.hsb.calchub.ui.screens.stock_average.StockAverageCalculatorScreen
import com.hsb.calchub.ui.screens.swp.SwpCalculatorScreen
import com.hsb.calchub.ui.screens.tds.TdsCalculatorScreen
import com.hsb.calchub.ui.screens.xirr.XirrCalculatorScreen
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/**
 * Type-safe Navigation 3 key hierarchy backed by [SnapshotStateList] and [rememberSaveable].
 */
@Immutable
sealed interface CalcNavKey {
    @Immutable
    data object MainHub : CalcNavKey

    @Immutable
    data class CalculatorDetail(val route: String) : CalcNavKey
}

private val CalcBackStackSaver = listSaver<SnapshotStateList<CalcNavKey>, String>(
    save = { list ->
        list.map { key ->
            when (key) {
                is CalcNavKey.MainHub -> "main"
                is CalcNavKey.CalculatorDetail -> "calc:${key.route}"
            }
        }
    },
    restore = { saved ->
        val restored = saved.mapNotNull { encoded ->
            when {
                encoded == "main" -> CalcNavKey.MainHub
                encoded.startsWith("calc:") -> CalcNavKey.CalculatorDetail(encoded.removePrefix("calc:"))
                else -> null
            }
        }
        mutableStateListOf<CalcNavKey>().apply {
            if (restored.isEmpty()) add(CalcNavKey.MainHub) else addAll(restored)
        }
    }
)

@Composable
fun rememberCalcBackStack(
    initialKey: CalcNavKey = CalcNavKey.MainHub
): SnapshotStateList<CalcNavKey> = rememberSaveable(saver = CalcBackStackSaver) {
    mutableStateListOf(initialKey)
}

/**
 * Adaptive Navigation 3 display host:
 * - Compact widths (< 600.dp): single pane with [PredictiveBackHandler] gesture preview.
 * - Expanded widths (>= 600.dp): persistent List-Detail two-pane scene strategy.
 */
@Composable
fun AppNavigation() {
    val backStack = rememberCalcBackStack()
    var selectedMainTab by rememberSaveable { mutableIntStateOf(0) }
    val tokens = LocalCalcHubTokens.current

    fun openCalculator(route: String) {
        val currentTop = backStack.lastOrNull()
        if (currentTop is CalcNavKey.CalculatorDetail && currentTop.route == route) return
        if (currentTop is CalcNavKey.CalculatorDetail) {
            backStack[backStack.lastIndex] = CalcNavKey.CalculatorDetail(route)
        } else {
            backStack.add(CalcNavKey.CalculatorDetail(route))
        }
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.appBackground)
    ) {
        val isExpanded = maxWidth >= 600.dp

        CompositionLocalProvider(LocalNavigateToCalculator provides ::openCalculator) {
            if (isExpanded) {
                val activeRoute = (backStack.lastOrNull() as? CalcNavKey.CalculatorDetail)?.route ?: "sip"

                PredictiveBackHandler(enabled = backStack.size > 1) { progress: Flow<BackEventCompat> ->
                    try {
                        progress.collect { }
                        navigateBack()
                    } catch (_: CancellationException) {
                        // Gesture cancelled by user; keep detail selection intact.
                    }
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 340.dp, max = 440.dp)
                            .weight(0.42f)
                            .fillMaxHeight()
                    ) {
                        MainScreen(
                            onCalculatorClick = ::openCalculator,
                            selectedTab = selectedMainTab,
                            onTabSelected = { selectedMainTab = it },
                            activeDetailRoute = activeRoute,
                            handleTabBack = false
                        )
                    }

                    VerticalDivider(color = tokens.cardBorder)

                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        CompositionLocalProvider(LocalIsTwoPaneLayout provides true) {
                            CalculatorRouteContent(
                                route = activeRoute,
                                onBackClick = ::navigateBack
                            )
                        }
                    }
                }
            } else {
                NavDisplay(
                    backStack = backStack,
                    onPop = ::navigateBack,
                    mainContent = {
                        MainScreen(
                            onCalculatorClick = ::openCalculator,
                            selectedTab = selectedMainTab,
                            onTabSelected = { selectedMainTab = it },
                            activeDetailRoute = null
                        )
                    },
                    detailContent = { route ->
                        CalculatorRouteContent(
                            route = route,
                            onBackClick = ::navigateBack
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun NavDisplay(
    backStack: SnapshotStateList<CalcNavKey>,
    onPop: () -> Unit,
    mainContent: @Composable () -> Unit,
    detailContent: @Composable (String) -> Unit
) {
    var predictiveProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = backStack.size > 1) { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { event ->
                predictiveProgress = event.progress.coerceIn(0f, 1f)
            }
            predictiveProgress = 0f
            onPop()
        } catch (_: CancellationException) {
            predictiveProgress = 0f
        }
    }

    val saveableStateHolder = rememberSaveableStateHolder()
    val currentKey = backStack.lastOrNull() ?: CalcNavKey.MainHub

    AnimatedContent(
        targetState = currentKey,
        transitionSpec = {
            if (targetState is CalcNavKey.CalculatorDetail) {
                (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                    (fadeOut(tween(180)))
            } else {
                fadeIn(tween(220)) togetherWith
                    (slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "nav3Display"
    ) { key ->
        when (key) {
            is CalcNavKey.MainHub -> saveableStateHolder.SaveableStateProvider("main_hub") {
                mainContent()
            }
            is CalcNavKey.CalculatorDetail -> {
                val corner = (predictiveProgress * 28f).dp
                val scale = 1f - predictiveProgress * 0.06f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = predictiveProgress * 36f
                        }
                        .clip(RoundedCornerShape(corner))
                ) {
                    detailContent(key.route)
                }
            }
        }
    }
}

private val CALCULATOR_SCREEN_MAP: Map<String, @Composable (() -> Unit) -> Unit> = mapOf(
    "sip" to { onBack -> SipCalculatorScreen(onBack) },
    "emi" to { onBack -> EmiCalculatorScreen(onBack) },
    "fd" to { onBack -> FdCalculatorScreen(onBack) },
    "ppf" to { onBack -> PpfCalculatorScreen(onBack) },
    "lumpsum" to { onBack -> LumpsumCalculatorScreen(onBack) },
    "swp" to { onBack -> SwpCalculatorScreen(onBack) },
    "rd" to { onBack -> RdCalculatorScreen(onBack) },
    "nsc" to { onBack -> NscCalculatorScreen(onBack) },
    "epf" to { onBack -> EpfCalculatorScreen(onBack) },
    "ssy" to { onBack -> SsyCalculatorScreen(onBack) },
    "nps" to { onBack -> NpsCalculatorScreen(onBack) },
    "mf_returns" to { onBack -> MfReturnsCalculatorScreen(onBack) },
    "compound_interest" to { onBack -> CompoundInterestCalculatorScreen(onBack) },
    "simple_interest" to { onBack -> SimpleInterestCalculatorScreen(onBack) },
    "step_up_sip" to { onBack -> StepUpSipCalculatorScreen(onBack) },
    "retirement" to { onBack -> RetirementCalculatorScreen(onBack) },
    "income_tax" to { onBack -> IncomeTaxCalculatorScreen(onBack) },
    "hra" to { onBack -> HraCalculatorScreen(onBack) },
    "gratuity" to { onBack -> GratuityCalculatorScreen(onBack) },
    "apy" to { onBack -> ApyCalculatorScreen(onBack) },
    "cagr" to { onBack -> CagrCalculatorScreen(onBack) },
    "gst" to { onBack -> GstCalculatorScreen(onBack) },
    "tds" to { onBack -> TdsCalculatorScreen(onBack) },
    "salary" to { onBack -> SalaryCalculatorScreen(onBack) },
    "inflation" to { onBack -> InflationCalculatorScreen(onBack) },
    "post_office_mis" to { onBack -> PostOfficeMisCalculatorScreen(onBack) },
    "scss" to { onBack -> ScssCalculatorScreen(onBack) },
    "stock_average" to { onBack -> StockAverageCalculatorScreen(onBack) },
    "xirr" to { onBack -> XirrCalculatorScreen(onBack) },
    "brokerage" to { onBack -> BrokerageCalculatorScreen(onBack) },
    "margin" to { onBack -> MarginCalculatorScreen(onBack) },
    "flat_vs_reducing" to { onBack -> FlatVsReducingCalculatorScreen(onBack) },
    "home_loan_emi" to { onBack -> HomeLoanEmiCalculatorScreen(onBack) },
    "car_loan_emi" to { onBack -> CarLoanEmiCalculatorScreen(onBack) },
    "capital_gains" to { onBack -> CapitalGainsCalculatorScreen(onBack) },
    "goal_sip" to { onBack -> GoalSipCalculatorScreen(onBack) },
    "loan_prepayment" to { onBack -> LoanPrepaymentCalculatorScreen(onBack) },
    "credit_card_emi" to { onBack -> CreditCardEmiCalculatorScreen(onBack) },
    "fire" to { onBack -> FireCalculatorScreen(onBack) },
    "buy_vs_rent" to { onBack -> BuyVsRentCalculatorScreen(onBack) },
    "spend_vs_invest" to { onBack -> SpendVsInvestCalculatorScreen(onBack) },
    "freelance_tax" to { onBack -> FreelanceTaxCalculatorScreen(onBack) }
)

@Composable
private fun CalculatorRouteContent(
    route: String,
    onBackClick: () -> Unit
) {
    val screen = CALCULATOR_SCREEN_MAP[route] ?: CALCULATOR_SCREEN_MAP.getValue("sip")
    screen(onBackClick)
}
