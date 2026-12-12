package com.radi0dud3.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.radi0dud3.app.theme.ArtFrame
import com.radi0dud3.app.theme.DockStyle
import com.radi0dud3.app.theme.currentThemeSpec
import com.radi0dud3.app.theme.themeBodyFont
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.util.artworkOf
import com.radi0dud3.core.util.stationDetail

@Composable
fun MiniPlayer(station: Station, onStop: () -> Unit) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val chrome = spec.chrome
    val art = artworkOf(station)
    val detail = stationDetail(station)
    val keybar = chrome.dockStyle == DockStyle.KEYBAR
    val accentColor = if (chrome.dockStyle == DockStyle.TERMINAL) colors.ok else colors.red
    val topBorderWidth = when {
        keybar -> 0.dp
        chrome.dockStyle == DockStyle.HUD -> 2.dp
        else -> 1.dp
    }
    val topBorderColor = when (chrome.dockStyle) {
        DockStyle.HUD -> colors.red
        else -> colors.line
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .semantics { contentDescription = "${station.title}, стоп" }
            .clickable(onClick = onStop)
            .background(colors.dock)
            .border(topBorderWidth, topBorderColor),
    ) {
        if (chrome.dockStyle == DockStyle.FLAT || chrome.dockStyle == DockStyle.HUD) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accentColor),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (keybar) {
                Text(
                    spec.voice.dockPrefix.ifEmpty { "3View" },
                    color = colors.onAccent,
                    fontSize = 11.sp,
                    fontFamily = themeBodyFont(),
                    modifier = Modifier
                        .background(colors.muted)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                )
            } else {
                val artRadius = when (chrome.artFrame) {
                    ArtFrame.CIRCLE -> 24.dp
                    ArtFrame.PIXEL -> 0.dp
                    else -> spec.shape.radiusArt.dp.coerceAtMost(10.dp)
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(artRadius))
                        .background(colors.artBg)
                        .then(
                            if (chrome.artFrame == ArtFrame.BEVEL || chrome.artFrame == ArtFrame.PIXEL) {
                                Modifier.border(1.dp, colors.line, RoundedCornerShape(artRadius))
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (art.isNotEmpty()) {
                        AsyncImage(
                            model = art,
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(artRadius)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
            }
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                if (!keybar && spec.voice.dockPrefix.isNotEmpty()) {
                    Text(
                        spec.voice.dockPrefix,
                        color = colors.red,
                        fontSize = 10.sp,
                        fontFamily = themeBodyFont(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = when (chrome.dockStyle) {
                        DockStyle.TERMINAL -> "playing: ${station.title}"
                        DockStyle.KEYBAR -> "${station.title}>"
                        else -> station.title
                    },
                    color = colors.muted,
                    fontSize = 12.sp,
                    fontFamily = themeBodyFont(),
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = detail,
                    color = colors.text,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontFamily = themeBodyFont(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .widthIn(min = if (keybar) 52.dp else 44.dp)
                    .background(
                        if (keybar) colors.muted else colors.mutedWash,
                        RoundedCornerShape(chrome.playHitRadius.dp),
                    )
                    .then(
                        if (chrome.dockStyle == DockStyle.TERMINAL) {
                            Modifier.border(1.dp, colors.line, RoundedCornerShape(chrome.playHitRadius.dp))
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    chrome.stopGlyph,
                    color = if (keybar) colors.onAccent else colors.muted,
                    fontSize = if (chrome.stopGlyph.length > 1) 12.sp else 14.sp,
                    fontFamily = themeBodyFont(),
                )
            }
        }
    }
}
