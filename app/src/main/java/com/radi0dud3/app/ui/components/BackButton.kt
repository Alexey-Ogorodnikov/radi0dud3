package com.radi0dud3.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.radi0dud3.app.theme.currentThemeSpec

@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val shape = spec.shape
    val stroke = maxOf(shape.borderWidth, 2f).dp

    Box(
        modifier = modifier
            .size(40.dp)
            .semantics { contentDescription = "Назад" }
            .clickable(onClick = onClick)
            .background(
                if (shape.panelFill) colors.panel else colors.bg,
                RoundedCornerShape(shape.radiusControl.dp),
            )
            .border(
                shape.borderWidth.dp,
                colors.line,
                RoundedCornerShape(shape.radiusControl.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) {
            val sw = stroke.toPx()
            val head = 8.dp.toPx()
            val path = Path().apply {
                moveTo(head, size.height / 2 - head / 2)
                lineTo(0f, size.height / 2)
                lineTo(head, size.height / 2 + head / 2)
            }
            drawPath(path, colors.text, style = Stroke(width = sw))
            drawLine(
                colors.text,
                Offset(head * 0.35f, size.height / 2),
                Offset(size.width, size.height / 2),
                strokeWidth = sw,
            )
        }
    }
}
