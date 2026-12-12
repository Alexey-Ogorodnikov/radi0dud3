package com.radi0dud3.app.theme

import androidx.compose.ui.graphics.Color
import com.radi0dud3.core.model.ThemeId

data class ThemeColors(
    val bg: Color,
    val panel: Color,
    val panelActive: Color,
    val line: Color,
    val lineActive: Color,
    val text: Color,
    val muted: Color,
    val red: Color,
    val redDim: Color,
    val redWash: Color,
    val mutedWash: Color,
    val errorWash: Color,
    val live: Color,
    val error: Color,
    val ok: Color,
    val dock: Color,
    val artBg: Color,
    val onAccent: Color,
)

data class ThemeShape(
    val radiusCard: Float,
    val radiusControl: Float,
    val radiusArt: Float,
    val borderWidth: Float,
    val cardCut: CardCut,
    val panelFill: Boolean,
)

enum class CardCut { NONE, CORNERS, BEVEL, BRACKET }

data class ThemeTypography(
    val brandTracking: Float,
    val titleTransformUppercase: Boolean,
    val sectionTracking: Float,
    val singleWeight: Boolean,
)

data class ThemeChrome(
    val headerRule: HeaderRule,
    val playingMark: PlayingMark,
    val playGlyphIdle: String,
    val playGlyphActive: String,
    val stopGlyph: String,
    val artFrame: ArtFrame,
    val dockStyle: DockStyle,
    val playHitRadius: Float,
    val invertPlaying: Boolean,
)

enum class HeaderRule { LINE, DOUBLE, DASHED, GLOW }
enum class PlayingMark { BAR, BRACKETS, CHEVRON, SCAN }
enum class ArtFrame { SQUARE, BEVEL, CIRCLE, PIXEL }
enum class DockStyle { FLAT, HUD, TERMINAL, KEYBAR }

data class ThemeVoice(
    val brandPrimary: String,
    val brandAccent: String,
    val sectionStations: String,
    val subtitle: String,
    val addPlaceholder: String,
    val addButton: String,
    val customBadge: String,
    val dockPrefix: String,
    val emptyList: String,
)

data class ThemeSurfaceSpec(
    val overlay: OverlayType,
    val overlayOpacity: Float,
    val secondaryOverlay: OverlayType,
    val secondaryOpacity: Float,
)

enum class OverlayType { NONE, SCANLINES, GRID, VIGNETTE, NOISE }

data class ThemeSpec(
    val id: ThemeId,
    val colors: ThemeColors,
    val shape: ThemeShape,
    val typography: ThemeTypography,
    val chrome: ThemeChrome,
    val voice: ThemeVoice,
    val surface: ThemeSurfaceSpec,
)

private fun c(hex: Long, alpha: Float = 1f) = Color(
    red = ((hex shr 16) and 0xFF) / 255f,
    green = ((hex shr 8) and 0xFF) / 255f,
    blue = (hex and 0xFF) / 255f,
    alpha = alpha,
)

private val newRetroColors = ThemeColors(
    bg = c(0x090414),
    panel = c(0x160C2E),
    panelActive = c(0x1E1440),
    line = c(0x3A1A5A),
    lineActive = c(0xFF2BD6),
    text = c(0xF4ECFF),
    muted = c(0x9A88C0),
    red = c(0xFF2BD6),
    redDim = c(0x8A1870),
    redWash = c(0xFF2BD6, 0.18f),
    mutedWash = c(0x9A88C0, 0.14f),
    errorWash = c(0xFF648C, 0.1f),
    live = c(0x00F0FF),
    error = c(0xFF6B9A),
    ok = c(0x00F0FF),
    dock = c(0x0E081C),
    artBg = c(0x0A0414),
    onAccent = c(0xFFFFFF),
)

private val nortonColors = ThemeColors(
    bg = c(0x0000AA),
    panel = c(0x0000AA),
    panelActive = c(0x00AAAA),
    line = c(0x55FFFF),
    lineActive = c(0xFFFFFF),
    text = c(0xFFFFFF),
    muted = c(0x55FFFF),
    red = c(0xFFFF55),
    redDim = c(0xAAAA00),
    redWash = c(0xFFFF55, 0.2f),
    mutedWash = c(0x00AAAA, 0.35f),
    errorWash = c(0xFF5555, 0.2f),
    live = c(0x55FF55),
    error = c(0xFF5555),
    ok = c(0x55FF55),
    dock = c(0x000000),
    artBg = c(0x000055),
    onAccent = c(0x000000),
)

private val terminalColors = ThemeColors(
    bg = c(0x000000),
    panel = c(0x041004),
    panelActive = c(0x0A1A0A),
    line = c(0x1A4A1A),
    lineActive = c(0x00FF41),
    text = c(0x33FF66),
    muted = c(0x1A9940),
    red = c(0x00FF41),
    redDim = c(0x0A7A28),
    redWash = c(0x00FF41, 0.12f),
    mutedWash = c(0x1A9940, 0.14f),
    errorWash = c(0xFF3C28, 0.12f),
    live = c(0x66FF99),
    error = c(0xFF4422),
    ok = c(0x66FF99),
    dock = c(0x020802),
    artBg = c(0x000000),
    onAccent = c(0x001408),
)

val themeSpecs: Map<ThemeId, ThemeSpec> = mapOf(
    ThemeId.NEW_RETRO to ThemeSpec(
        id = ThemeId.NEW_RETRO,
        colors = newRetroColors,
        shape = ThemeShape(12f, 14f, 10f, 1f, CardCut.CORNERS, true),
        typography = ThemeTypography(3f, true, 3.2f, false),
        chrome = ThemeChrome(
            HeaderRule.DOUBLE, PlayingMark.BRACKETS, "▶", "■", "■",
            ArtFrame.SQUARE, DockStyle.HUD, 20f, false,
        ),
        voice = ThemeVoice(
            "RADI0", "DUD3", "STATIONS", "NOW ON AIR",
            "URL or station name", "SEARCH", "USER", "ON AIR", "NO SIGNAL",
        ),
        surface = ThemeSurfaceSpec(OverlayType.GRID, 0.12f, OverlayType.VIGNETTE, 0.25f),
    ),
    ThemeId.TERMINAL to ThemeSpec(
        id = ThemeId.TERMINAL,
        colors = terminalColors,
        shape = ThemeShape(0f, 0f, 0f, 1f, CardCut.BRACKET, false),
        typography = ThemeTypography(0.6f, false, 0.4f, false),
        chrome = ThemeChrome(
            HeaderRule.DASHED, PlayingMark.SCAN, ">", "*", "^C",
            ArtFrame.PIXEL, DockStyle.TERMINAL, 0f, false,
        ),
        voice = ThemeVoice(
            "radi0", "@dude:~$", "ls stations/", "status: live",
            "stream_url | name", "./search", "local", "▶ playing:", "(empty)",
        ),
        surface = ThemeSurfaceSpec(OverlayType.SCANLINES, 0.11f, OverlayType.VIGNETTE, 0.3f),
    ),
    ThemeId.NORTON to ThemeSpec(
        id = ThemeId.NORTON,
        colors = nortonColors,
        shape = ThemeShape(0f, 0f, 0f, 2f, CardCut.BRACKET, true),
        typography = ThemeTypography(1.2f, true, 1.4f, true),
        chrome = ThemeChrome(
            HeaderRule.DOUBLE, PlayingMark.BRACKETS, "►", "■", "F10",
            ArtFrame.PIXEL, DockStyle.KEYBAR, 0f, true,
        ),
        voice = ThemeVoice(
            "C:\\RADI0", "\\DUD3", "Name      Size", "Left panel",
            "path\\url\\or\\name", "Search", "USR", "3View", "No files found",
        ),
        surface = ThemeSurfaceSpec(OverlayType.NONE, 0f, OverlayType.NONE, 0f),
    ),
)

fun getThemeSpec(id: ThemeId): ThemeSpec = themeSpecs[id] ?: themeSpecs.getValue(ThemeId.NEW_RETRO)

const val MINI_PLAYER_HEIGHT_DP = 76
