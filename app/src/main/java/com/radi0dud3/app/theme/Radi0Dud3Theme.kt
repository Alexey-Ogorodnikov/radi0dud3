package com.radi0dud3.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.radi0dud3.app.R
import com.radi0dud3.core.model.ThemeId

val LocalThemeSpec = staticCompositionLocalOf { getThemeSpec(ThemeId.NEW_RETRO) }

object AppFonts {
    val swanston = FontFamily(Font(R.font.swanston))
    val orbitron = FontFamily(
        Font(R.font.orbitron_regular, FontWeight.Normal),
        Font(R.font.orbitron_bold, FontWeight.Bold),
    )
    val ibmPlexMono = FontFamily(
        Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_mono_bold, FontWeight.Bold),
    )
}

@Composable
fun Radi0Dud3Theme(themeId: ThemeId, content: @Composable () -> Unit) {
    val spec = getThemeSpec(themeId)
    val scheme = darkColorScheme(
        background = spec.colors.bg,
        surface = spec.colors.panel,
        onBackground = spec.colors.text,
        onSurface = spec.colors.text,
        primary = spec.colors.red,
        onPrimary = spec.colors.onAccent,
        error = spec.colors.error,
    )
    CompositionLocalProvider(LocalThemeSpec provides spec) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
fun currentThemeSpec(): ThemeSpec = LocalThemeSpec.current

@Composable
fun themeDisplayFont(): FontFamily {
    val spec = currentThemeSpec()
    return when (spec.id) {
        ThemeId.NORTON -> AppFonts.swanston
        ThemeId.TERMINAL -> AppFonts.ibmPlexMono
        ThemeId.NEW_RETRO -> AppFonts.orbitron
    }
}

@Composable
fun themeBodyFont(): FontFamily = themeDisplayFont()

@Composable
fun themeMonoFont(): FontFamily = themeDisplayFont()

@Composable
fun themeDisplayStyle(): androidx.compose.ui.text.TextStyle {
    val spec = currentThemeSpec()
    val weight = if (spec.typography.singleWeight) FontWeight.Normal else FontWeight.Bold
    return androidx.compose.ui.text.TextStyle(
        fontFamily = themeDisplayFont(),
        fontWeight = weight,
        letterSpacing = spec.typography.brandTracking.sp,
    )
}

@Composable
fun themeSectionStyle(): androidx.compose.ui.text.TextStyle {
    val spec = currentThemeSpec()
    val weight = if (spec.typography.singleWeight) FontWeight.Normal else FontWeight.Bold
    return androidx.compose.ui.text.TextStyle(
        fontFamily = themeDisplayFont(),
        fontWeight = weight,
        letterSpacing = spec.typography.sectionTracking.sp,
    )
}
