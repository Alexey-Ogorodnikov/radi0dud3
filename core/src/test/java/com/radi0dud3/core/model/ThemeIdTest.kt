package com.radi0dud3.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ThemeIdTest {
    @Test
    fun cyclesThemesInOrder() {
        assertEquals(ThemeId.NORTON, nextThemeId(ThemeId.NEW_RETRO))
        assertEquals(ThemeId.TERMINAL, nextThemeId(ThemeId.NORTON))
        assertEquals(ThemeId.NEW_RETRO, nextThemeId(ThemeId.TERMINAL))
    }

    @Test
    fun labelsMatchProduct() {
        assertEquals("New Retro", themeLabel(ThemeId.NEW_RETRO))
        assertEquals("Norton Commander", themeLabel(ThemeId.NORTON))
        assertEquals("Terminal", themeLabel(ThemeId.TERMINAL))
    }

    @Test
    fun stringRoundTrip() {
        for (id in ThemeId.entries) {
            assertEquals(id, themeIdFromString(themeIdToString(id)))
        }
        assertEquals(ThemeId.NEW_RETRO, themeIdFromString(null))
        assertEquals(ThemeId.NEW_RETRO, themeIdFromString("classic"))
    }
}
