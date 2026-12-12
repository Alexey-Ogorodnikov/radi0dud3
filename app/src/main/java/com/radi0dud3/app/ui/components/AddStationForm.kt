package com.radi0dud3.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.radi0dud3.app.theme.currentThemeSpec
import com.radi0dud3.app.theme.themeBodyFont
import com.radi0dud3.app.theme.themeDisplayFont
import com.radi0dud3.app.ui.home.AddKind
import com.radi0dud3.core.model.Candidate

@Composable
fun AddStationForm(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    disabled: Boolean,
    message: String,
    kind: AddKind,
    candidates: List<Candidate>,
    onPick: (Candidate) -> Unit,
) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val shape = spec.shape
    val controlRadius = RoundedCornerShape(shape.radiusControl.dp)

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = !disabled,
                singleLine = true,
                textStyle = TextStyle(
                    color = colors.text,
                    fontFamily = themeBodyFont(),
                    fontSize = 16.sp,
                ),
                cursorBrush = SolidColor(colors.red),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = "URL или название станции" }
                    .background(
                        if (shape.panelFill) colors.panel else colors.bg,
                        controlRadius,
                    )
                    .border(shape.borderWidth.dp, colors.line, controlRadius)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                spec.voice.addPlaceholder,
                                color = colors.muted,
                                fontFamily = themeBodyFont(),
                                fontSize = 16.sp,
                            )
                        }
                        inner()
                    }
                },
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = "Найти станцию" }
                    .clickable(enabled = !disabled, onClick = onSubmit)
                    .background(
                        colors.red.copy(alpha = if (disabled) 0.55f else 1f),
                        controlRadius,
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    spec.voice.addButton,
                    color = colors.onAccent,
                    fontFamily = themeDisplayFont(),
                    fontWeight = if (spec.typography.singleWeight) FontWeight.Normal else FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                )
            }
        }
        Text(
            text = message.ifEmpty { " " },
            color = when (kind) {
                AddKind.ERROR -> colors.error
                AddKind.OK -> colors.ok
                AddKind.NONE -> colors.muted
            },
            fontFamily = themeBodyFont(),
            fontSize = 13.sp,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .padding(bottom = 10.dp)
                .heightIn(min = 18.dp),
        )
        candidates.forEach { item ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .semantics { contentDescription = "Добавить ${item.title}" }
                    .clickable { onPick(item) },
            ) {
                ThemedPanel {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.icon.isNotEmpty()) {
                            AsyncImage(
                                model = item.icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(shape.radiusArt.dp))
                                    .background(colors.artBg),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(shape.radiusArt.dp))
                                    .background(colors.artBg),
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.title.ifEmpty { "Station" },
                                color = colors.text,
                                fontFamily = themeBodyFont(),
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                item.stream,
                                color = colors.muted,
                                fontFamily = themeBodyFont(),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
