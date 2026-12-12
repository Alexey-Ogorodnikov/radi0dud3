package com.radi0dud3.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radi0dud3.app.theme.CardCut
import com.radi0dud3.app.theme.OverlayType
import com.radi0dud3.app.theme.currentThemeSpec
import com.radi0dud3.app.theme.themeBodyFont
import com.radi0dud3.core.model.ThemeId

@Composable
fun ThemedPanel(
    active: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val shape = spec.shape
    val accent = if (active) colors.lineActive else colors.line
    val fill = when {
        active -> colors.panelActive
        shape.panelFill -> colors.panel
        else -> Color.Transparent
    }
    val radius = shape.radiusCard.dp
    val cornerShape = RoundedCornerShape(radius)

    val bevelModifier = if (shape.cardCut == CardCut.BEVEL) {
        Modifier.drawBehind {
            val w = shape.borderWidth.dp.toPx()
            val topLeft = if (active) colors.red else colors.line
            drawLine(topLeft, Offset(0f, 0f), Offset(size.width, 0f), w)
            drawLine(topLeft, Offset(0f, 0f), Offset(0f, size.height), w)
            drawLine(colors.artBg, Offset(0f, size.height), Offset(size.width, size.height), w)
            drawLine(colors.artBg, Offset(size.width, 0f), Offset(size.width, size.height), w)
        }
    } else {
        Modifier.border(shape.borderWidth.dp, accent, cornerShape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cornerShape)
            .background(fill)
            .then(bevelModifier)
            .then(
                when (shape.cardCut) {
                    CardCut.BRACKET -> Modifier.drawBehind {
                        drawBracketCorners(
                            color = if (active) colors.red else colors.line,
                            arm = 12.dp.toPx(),
                            thick = 2.dp.toPx(),
                        )
                    }
                    CardCut.CORNERS -> Modifier.drawBehind {
                        drawCornerCuts(
                            color = if (active) colors.live else colors.red,
                            offset = 4.dp.toPx(),
                            size = 10.dp.toPx(),
                            thick = 2.dp.toPx(),
                        )
                    }
                    else -> Modifier
                },
            ),
        content = content,
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBracketCorners(
    color: Color,
    arm: Float,
    thick: Float,
) {
    val stroke = Stroke(width = thick)
    drawLine(color, Offset(0f, 0f), Offset(arm, 0f), stroke.width)
    drawLine(color, Offset(0f, 0f), Offset(0f, arm), stroke.width)
    drawLine(color, Offset(this.size.width, 0f), Offset(this.size.width - arm, 0f), stroke.width)
    drawLine(color, Offset(this.size.width, 0f), Offset(this.size.width, arm), stroke.width)
    drawLine(color, Offset(0f, this.size.height), Offset(arm, this.size.height), stroke.width)
    drawLine(color, Offset(0f, this.size.height), Offset(0f, this.size.height - arm), stroke.width)
    drawLine(color, Offset(this.size.width, this.size.height), Offset(this.size.width - arm, this.size.height), stroke.width)
    drawLine(color, Offset(this.size.width, this.size.height), Offset(this.size.width, this.size.height - arm), stroke.width)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCornerCuts(
    color: Color,
    offset: Float,
    size: Float,
    thick: Float,
) {
    val w = thick
    val corners = listOf(
        Offset(offset, offset),
        Offset(this.size.width - offset, offset),
        Offset(offset, this.size.height - offset),
        Offset(this.size.width - offset, this.size.height - offset),
    )
    for ((i, origin) in corners.withIndex()) {
        val hDir = if (i % 2 == 0) 1f else -1f
        val vDir = if (i < 2) 1f else -1f
        drawLine(color, origin, Offset(origin.x + size * hDir, origin.y), w)
        drawLine(color, origin, Offset(origin.x, origin.y + size * vDir), w)
    }
}

/**
 * Full-screen atmospheric overlay. Reports zero layout size so it never
 * steals space from a Column (RN equivalent: absoluteFill + pointerEvents=none).
 * Place as the first child of a Box so content draws on top and receives taps.
 */
@Composable
fun ThemeSurface(modifier: Modifier = Modifier) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val surface = spec.surface

    if (surface.overlay == OverlayType.NONE && surface.secondaryOverlay == OverlayType.NONE) return

    Box(
        modifier = modifier
            .overlayBehindContent()
            .drawBehind {
                when (surface.overlay) {
                    OverlayType.GRID -> drawPerspectiveGrid(colors.red, surface.overlayOpacity)
                    OverlayType.SCANLINES -> drawScanlines(colors.text, surface.overlayOpacity)
                    OverlayType.VIGNETTE -> drawVignette(Color.Black, surface.overlayOpacity)
                    OverlayType.NOISE -> drawNoiseDots(colors.muted, surface.overlayOpacity)
                    OverlayType.NONE -> Unit
                }
                when (surface.secondaryOverlay) {
                    OverlayType.VIGNETTE -> drawVignette(Color.Black, surface.secondaryOpacity)
                    OverlayType.SCANLINES -> drawScanlines(colors.text, surface.secondaryOpacity)
                    OverlayType.NOISE -> drawNoiseDots(colors.muted, surface.secondaryOpacity)
                    else -> Unit
                }
            },
    )
}

/** Measure at parent max size, report 0×0 so siblings keep their layout. */
private fun Modifier.overlayBehindContent(): Modifier = layout { measurable, constraints ->
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(0, 0) {
        placeable.placeRelative(0, 0)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPerspectiveGrid(color: Color, opacity: Float) {
    val gridColor = color.copy(alpha = opacity)
    val gridHeight = size.height * 0.45f
    val gridTop = size.height - gridHeight
    for (i in 0 until 10) {
        val y = size.height - 12.dp.toPx() - i * 14.dp.toPx()
        if (y < gridTop) break
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
    }
    for (i in 0 until 9) {
        val t = i / 8f
        val x = size.width * (0.04f + t * 0.92f)
        val skew = (t - 0.5f) * 26f
        withTransform({
            rotate(skew, pivot = Offset(x, size.height))
        }) {
            drawLine(
                gridColor,
                Offset(x, gridTop),
                Offset(x, size.height),
                strokeWidth = 1f,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawScanlines(color: Color, opacity: Float) {
    val lineColor = color.copy(alpha = opacity)
    var y = 0f
    val step = size.height / 60f
    var i = 0
    while (y < size.height) {
        if (i % 2 == 0) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        y += step
        i++
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVignette(color: Color, opacity: Float) {
    val c = color.copy(alpha = opacity)
    drawRect(c, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.16f))
    drawRect(
        c,
        topLeft = Offset(0f, size.height * 0.8f),
        size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.2f),
    )
    drawRect(c, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(size.width * 0.07f, size.height))
    drawRect(
        c,
        topLeft = Offset(size.width * 0.93f, 0f),
        size = androidx.compose.ui.geometry.Size(size.width * 0.07f, size.height),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNoiseDots(color: Color, opacity: Float) {
    val dotColor = color.copy(alpha = opacity)
    for (i in 0 until 40) {
        val x = size.width * ((i * 17) % 100) / 100f
        val y = size.height * ((i * 29) % 100) / 100f
        drawCircle(dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
    }
}

@Composable
fun StatusCursor(live: Boolean) {
    val spec = currentThemeSpec()
    if ((spec.id != ThemeId.TERMINAL && spec.id != ThemeId.NORTON) || !live) return

    val transition = rememberInfiniteTransition(label = "cursor")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(420),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cursorAlpha",
    )

    Text(
        text = "█",
        color = spec.colors.red.copy(alpha = alpha),
        fontSize = 12.sp,
        fontFamily = themeBodyFont(),
        modifier = Modifier.padding(start = 2.dp),
    )
}

@Composable
fun HeaderBorder(content: @Composable () -> Unit) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val rule = spec.chrome.headerRule

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val strokeWidth = when (rule) {
                    com.radi0dud3.app.theme.HeaderRule.DOUBLE -> 2.dp.toPx()
                    else -> 1.dp.toPx()
                }
                val borderColor = when (rule) {
                    com.radi0dud3.app.theme.HeaderRule.GLOW -> colors.live
                    else -> colors.line
                }
                val y = size.height - strokeWidth / 2
                if (rule == com.radi0dud3.app.theme.HeaderRule.DASHED) {
                    drawLine(
                        borderColor,
                        Offset(0f, y),
                        Offset(size.width, y),
                        strokeWidth = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f)),
                    )
                } else {
                    drawLine(borderColor, Offset(0f, y), Offset(size.width, y), strokeWidth = strokeWidth)
                }
                if (rule == com.radi0dud3.app.theme.HeaderRule.DOUBLE) {
                    drawLine(
                        colors.red,
                        Offset(0f, size.height),
                        Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            },
    ) {
        content()
    }
}
