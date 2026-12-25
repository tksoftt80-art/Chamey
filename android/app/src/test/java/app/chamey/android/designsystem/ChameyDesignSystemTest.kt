package app.chamey.android.designsystem

import app.chamey.android.designsystem.components.ChameyControlState
import app.chamey.android.designsystem.components.ChameyControlVisualState
import app.chamey.android.designsystem.motion.ChameyMotion
import app.chamey.android.designsystem.theme.ChameyContrast
import app.chamey.android.designsystem.theme.ChameyThemeMode
import app.chamey.android.designsystem.theme.ChameyThemeResolution
import app.chamey.android.designsystem.tokens.ChameyColorTokens
import app.chamey.android.designsystem.tokens.ChameyHex
import app.chamey.android.designsystem.tokens.ChameyLayoutTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChameyDesignSystemTest {
    @Test
    fun darkOledCanvasIsTrueBlack() {
        assertEquals(ChameyHex.OledCanvas, ChameyColorTokens.darkOled.canvas)
        assertEquals(0xFF000000, ChameyColorTokens.darkOled.canvas)
    }

    @Test
    fun themeResolutionHonorsSystem() {
        assertTrue(ChameyThemeResolution.isDark(ChameyThemeMode.DarkOled, systemDark = false))
        assertFalse(ChameyThemeResolution.isDark(ChameyThemeMode.Light, systemDark = true))
        assertTrue(ChameyThemeResolution.isDark(ChameyThemeMode.System, systemDark = true))
        assertFalse(ChameyThemeResolution.isDark(ChameyThemeMode.System, systemDark = false))
    }

    @Test
    fun semanticTextPairsMeetWcagAaInBothThemes() {
        listOf(ChameyColorTokens.darkOled, ChameyColorTokens.light).forEach { colors ->
            assertAa(colors.textPrimary, colors.canvas)
            assertAa(colors.textPrimary, colors.surface)
            assertAa(colors.textPrimary, colors.surfaceRaised)
            assertAa(colors.textSecondary, colors.canvas)
            assertAa(colors.textSecondary, colors.surface)
            assertAa(colors.textMuted, colors.canvas)
            assertAa(colors.textInverse, colors.actionPrimary)
            assertAa(colors.actionPrimary, colors.canvas)
            assertAa(colors.actionDanger, colors.canvas)
            assertAa(colors.success, colors.canvas)
        }
    }

    @Test
    fun reducedMotionShortensLongDurations() {
        assertEquals(240, ChameyMotion.durationMs(ChameyMotion.baseMs, reducedMotion = false))
        assertEquals(80, ChameyMotion.durationMs(ChameyMotion.baseMs, reducedMotion = true))
        assertEquals(80, ChameyMotion.durationMs(ChameyMotion.instantMs, reducedMotion = true))
        assertEquals(1f, ChameyMotion.pressScale(reducedMotion = true))
        assertEquals(0.97f, ChameyMotion.pressScale(reducedMotion = false))
    }

    @Test
    fun controlStatePriorityIsStable() {
        assertEquals(ChameyControlVisualState.Disabled, ChameyControlState(enabled = false, loading = true).visual)
        assertEquals(ChameyControlVisualState.Loading, ChameyControlState(loading = true, error = true).visual)
        assertEquals(ChameyControlVisualState.Error, ChameyControlState(error = true, pressed = true).visual)
        assertEquals(ChameyControlVisualState.Pressed, ChameyControlState(pressed = true, focused = true).visual)
        assertEquals(ChameyControlVisualState.Focused, ChameyControlState(focused = true).visual)
        assertEquals(ChameyControlVisualState.Normal, ChameyControlState().visual)
        assertFalse(ChameyControlState(loading = true).interactive)
    }

    @Test
    fun spacingScaleIsMonotonicAndTouchTargetIs48() {
        val space = ChameyLayoutTokens.space
        val values = listOf(space.none, space.xxs, space.xs, space.sm, space.md, space.lg, space.xl, space.xxl, space.xxxl, space.huge, space.massive, space.giant)
        values.zipWithNext().forEach { (a, b) -> assertTrue(b.value >= a.value) }
        assertEquals(48f, ChameyLayoutTokens.size.touchMin.value)
    }

    private fun assertAa(foreground: Long, background: Long) {
        val ratio = ChameyContrast.ratio(foreground, background)
        assertTrue("contrast $ratio for ${foreground.toString(16)} on ${background.toString(16)}", ratio >= 4.5)
    }
}
