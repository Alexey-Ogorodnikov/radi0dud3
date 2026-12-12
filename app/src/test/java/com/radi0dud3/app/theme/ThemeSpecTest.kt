package com.radi0dud3.app.theme

import com.radi0dud3.core.model.ThemeId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class ThemeSpecTest {
    @Test
    fun allThemesPresent() {
        assertEquals(3, themeSpecs.size)
        assertEquals(ThemeId.NEW_RETRO, getThemeSpec(ThemeId.NEW_RETRO).id)
        assertEquals(ThemeId.NORTON, getThemeSpec(ThemeId.NORTON).id)
        assertEquals(ThemeId.TERMINAL, getThemeSpec(ThemeId.TERMINAL).id)
    }

    @Test
    fun newRetroHasGridOverlay() {
        assertEquals(OverlayType.GRID, getThemeSpec(ThemeId.NEW_RETRO).surface.overlay)
    }

    @Test
    fun terminalHasScanlines() {
        assertEquals(OverlayType.SCANLINES, getThemeSpec(ThemeId.TERMINAL).surface.overlay)
    }

    @Test
    fun nortonHasNoOverlay() {
        assertEquals(OverlayType.NONE, getThemeSpec(ThemeId.NORTON).surface.overlay)
        assertEquals(OverlayType.NONE, getThemeSpec(ThemeId.NORTON).surface.secondaryOverlay)
    }

    @Test
    fun skinsChangeShapeNotOnlyColors() {
        val retro = getThemeSpec(ThemeId.NEW_RETRO)
        val norton = getThemeSpec(ThemeId.NORTON)
        val terminal = getThemeSpec(ThemeId.TERMINAL)
        assertEquals(CardCut.CORNERS, retro.shape.cardCut)
        assertEquals(CardCut.BRACKET, norton.shape.cardCut)
        assertEquals(CardCut.BRACKET, terminal.shape.cardCut)
        assertEquals(DockStyle.KEYBAR, norton.chrome.dockStyle)
        assertEquals(true, norton.chrome.invertPlaying)
        assertFalse(terminal.shape.panelFill)
    }
}

