package com.hsb.calchub

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import com.hsb.calchub.data.repository.LearnProgressRepository
import com.hsb.calchub.data.repository.ThemeRepository
import com.hsb.calchub.data.repository.UserDataRepository
import com.hsb.calchub.ui.theme.CalcHubSkin
import com.hsb.calchub.ui.theme.GradientMode
import com.hsb.calchub.ui.theme.ThemePolarity
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * JVM-based Robolectric UI verification mirroring [CalcHubEspressoAndComposeTest] so Compose +
 * Espresso navigation and persistence assertions run on every CI build without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class CalcHubRobolectricUiTest {

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetAppState() {
        val app = ApplicationProvider.getApplicationContext<Application>() as CalcHubApplication
        app.getSharedPreferences(ThemeRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.getSharedPreferences(UserDataRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.getSharedPreferences(LearnProgressRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.container.learnProgressRepository.reloadFromPrefs()
        app.container.learnSessionStore.clearActiveMission()
        app.container.themeRepository.setSkin(CalcHubSkin.AURORA)
        app.container.themeRepository.setPolarity(ThemePolarity.SYSTEM)
        app.container.themeRepository.setGradientMode(GradientMode.AUTO_BY_SCREEN)
        app.container.userDataRepository.setSelectedToolsTab(0)
        composeRule.waitForIdle()
    }

    @Test
    fun homeHeader_hidesThemeName_and_opensFriendlyPrivacyDialog() {
        Espresso.onView(isRoot()).check(matches(isDisplayed()))

        composeRule.onNodeWithText("Home").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("CalcHub").assertIsDisplayed()
        composeRule.onNodeWithText("40+ Financial Calculators").assertIsDisplayed()
        composeRule.onNodeWithText("Aurora", substring = true).assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Offline privacy status").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Private & Works Offline").assertIsDisplayed()
        composeRule.onNodeWithText("Every calculator works 100% offline, anytime.").assertIsDisplayed()
        composeRule.onNodeWithText("Got it").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun appearanceSheet_showsFriendlyNonTechnicalCopy_and_switchesTheme() {
        Espresso.onView(isRoot()).check(matches(isDisplayed()))

        composeRule.onNodeWithContentDescription("Customize appearance and theme").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Appearance & Theme").assertIsDisplayed()
        composeRule.onNodeWithText("Choose your preferred style and color mode").assertIsDisplayed()
        composeRule.onNodeWithText("Zero glassmorphism", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Vibrant colors with smooth modern cards").assertIsDisplayed()
        composeRule.onNodeWithText("Ledger Paper").assertIsDisplayed()
        composeRule.onNodeWithText("Dot Matrix").assertIsDisplayed()
        composeRule.onNodeWithText("Minimal Black").assertIsDisplayed()

        composeRule.onNodeWithText("Minimal Black").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Background gradients apply to Aurora style.").assertIsDisplayed()
        composeRule.onNodeWithText("Ledger Paper").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Vibrant colors with smooth modern cards").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("About CalcHub").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Rate App").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun toolsTab_remembersSelectedOption_afterReturningFromDetailScreen() {
        composeRule.onNodeWithText("Tools").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("SIP vs Home Loan Prepay").assertIsDisplayed()
        composeRule.onNodeWithText("2 · SIP vs Home Loan Prepay").assertDoesNotExist()

        composeRule.onNodeWithText("Open SIP").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("SIP Calculator").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Share calculation summary").assertIsDisplayed()
        composeRule.onNodeWithText("₹5K Starter").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        Espresso.pressBack()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("SIP vs Home Loan Prepay").assertIsDisplayed()

        // Also survives switching bottom hub tabs (Tools -> Home -> Tools)
        composeRule.onNodeWithText("Home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tools").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("SIP vs Home Loan Prepay").assertIsDisplayed()

        composeRule.onNodeWithText("Utilities").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("INR Units & Indian Words").assertIsDisplayed()
    }

    @Test
    fun home_showsOnlyHeartFavorites_and_opensSearchResultViaEspressoBack() {
        composeRule.onNodeWithText("Home").performClick()
        composeRule.waitForIdle()

        // Popular is selected by default on Home
        composeRule.onNodeWithText("14 tools").assertIsDisplayed()
        composeRule.onAllNodesWithText("Monthly wealth builder").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Senior citizen 8.2%").assertDoesNotExist()

        // Switch to All orb, verify All Calculators, and switch back to Popular
        composeRule.onNodeWithContentDescription("All,", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("All Calculators").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Popular,", substring = true).performClick()
        composeRule.waitForIdle()

        // Search still searches across all 42 calculators even when Popular is active
        composeRule.onNodeWithText("Search 40+ calculators (SIP, Tax, EMI…)").performTextInput("Car Loan")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Auto EMI & interest").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("EMI Calculator").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Share calculation summary").assertIsDisplayed()

        Espresso.pressBack()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("40+ Financial Calculators").assertIsDisplayed()
    }

    @Test
    fun learnTab_supportsZeroTypingMythGuessAndMissionFlow() {
        composeRule.onNodeWithText("Learn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Curious Explorer").assertIsDisplayed()
        composeRule.onNodeWithText("First Paycheck Pack").assertIsDisplayed()

        // Switch to Myths tab, tap an option without typing, and swipe to next myth
        composeRule.onNodeWithText("Myths").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Myth").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("✓ Spot On!").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("learn_myth_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 / 12", substring = true).performScrollTo().assertIsDisplayed()

        // Switch to Guess tab, verify horizontal swipe works, then lock intuition guess
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Guess").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 / 10", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("learn_guess_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 / 10", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("learn_guess_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 / 10", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("₹60 L").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Lock Guess & Reveal").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bullseye Intuition!").performScrollTo().assertIsDisplayed()

        // Switch to Missions tab and launch first sandbox mission
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Missions").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Launch Sandbox").onFirst().performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("SIP Calculator").assertIsDisplayed()
        composeRule.onNodeWithText("SANDBOX MISSION").assertIsDisplayed()
    }
}
