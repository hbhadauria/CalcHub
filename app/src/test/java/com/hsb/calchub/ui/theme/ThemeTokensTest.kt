package com.hsb.calchub.ui.theme

import androidx.compose.ui.graphics.Color
import com.hsb.calchub.domain.model.CalculatorCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ThemeTokensTest {

    private fun isNeutralColor(color: Color): Boolean {
        val tol = 0.04f
        return abs(color.red - color.green) <= tol && abs(color.green - color.blue) <= tol
    }

    @Test
    fun allFourSkins_buildValidTokensAcrossPolarities() {
        for (skin in CalcHubSkin.entries) {
            for (dark in listOf(false, true)) {
                val tokens = buildCalcHubTokens(
                    skin = skin,
                    isDark = dark,
                    gradientMode = GradientMode.AUTO_BY_SCREEN,
                    category = CalculatorCategory.INVESTMENT
                )
                assertEquals(skin, tokens.skin)
                assertEquals(dark, tokens.isDark)
            }
        }
    }

    @Test
    fun ledgerPaper_lightAndDarkUseRefinedEditorialTokensWithoutGradientFill() {
        val light = buildCalcHubTokens(
            skin = CalcHubSkin.LEDGER,
            isDark = false,
            gradientMode = GradientMode.AUTO_BY_SCREEN,
            category = CalculatorCategory.INVESTMENT
        )
        assertEquals(Color(0xFFF6F2E9), light.appBackground)
        assertEquals(Color(0xFF0F5C44), light.accentPrimary)
        assertEquals(Color(0xFFB54826), light.lossInk)
        assertFalse(light.useGradientFill)

        val dark = buildCalcHubTokens(
            skin = CalcHubSkin.LEDGER,
            isDark = true,
            gradientMode = GradientMode.AUTO_BY_SCREEN,
            category = CalculatorCategory.INVESTMENT
        )
        assertEquals(Color(0xFF131210), dark.appBackground)
        assertEquals(Color(0xFF34D399), dark.accentPrimary)
        assertFalse(dark.useGradientFill)
    }

    @Test
    fun minimalBlack_staysStrictlyNeutralMonochrome() {
        for (dark in listOf(false, true)) {
            val tokens = buildCalcHubTokens(
                skin = CalcHubSkin.MINIMAL_BLACK,
                isDark = dark,
                gradientMode = GradientMode.AUTO_BY_SCREEN,
                category = CalculatorCategory.LOAN
            )
            val checkedColors = listOf(
                tokens.appBackground,
                tokens.surfaceLowest,
                tokens.surfaceLow,
                tokens.surfaceContainer,
                tokens.inkPrimary,
                tokens.inkSecondary,
                tokens.accentPrimary,
                tokens.gainInk,
                tokens.lossInk,
                tokens.chartStart,
                tokens.chartEnd
            )
            for (c in checkedColors) {
                assertTrue("Expected monochrome color for MINIMAL_BLACK dark=$dark", isNeutralColor(c))
            }
        }
    }
}
