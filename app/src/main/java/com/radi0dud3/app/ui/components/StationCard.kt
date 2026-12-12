package com.radi0dud3.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.radi0dud3.app.theme.ArtFrame
import com.radi0dud3.app.theme.PlayingMark
import com.radi0dud3.app.theme.currentThemeSpec
import com.radi0dud3.app.theme.themeBodyFont
import com.radi0dud3.app.theme.themeDisplayFont
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.model.sameId
import com.radi0dud3.core.util.artworkOf
import com.radi0dud3.core.util.stationFacts
import com.radi0dud3.core.util.stationSite
import com.radi0dud3.core.util.trackLine

@Composable
fun StationCard(
    station: Station,
    playingId: String?,
    onPlay: (Station) -> Unit,
    onRemove: (String) -> Unit,
) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val chrome = spec.chrome
    val playing = sameId(playingId, station.id)
    val song = trackLine(station.track).ifEmpty { if (station.custom) "" else "No data" }
    val site = stationSite(station)
    val facts = stationFacts(station)
    val art = artworkOf(station)
    val titleColor = if (playing && chrome.invertPlaying) colors.onAccent else colors.text
    val secondaryColor = if (playing && chrome.invertPlaying) colors.onAccent else colors.muted
    val bracketColor = if (playing && chrome.invertPlaying) colors.onAccent else colors.red
    val label = if (playing) "${station.title}, стоп" else "${station.title}, слушать"
    val artRadius = when (chrome.artFrame) {
        ArtFrame.CIRCLE -> 28.dp
        ArtFrame.PIXEL -> 0.dp
        else -> spec.shape.radiusArt.dp
    }
    val titleLetterSpacing = if (spec.typography.titleTransformUppercase) 0.6.sp else (-0.2).sp
    val displayTitle = if (spec.typography.titleTransformUppercase) {
        station.title.uppercase()
    } else {
        station.title
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onPlay(station) },
            ),
    ) {
        ThemedPanel(active = playing) {
            PlayingMark(
                mark = chrome.playingMark,
                active = playing,
                color = colors.red,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(artRadius))
                            .background(colors.artBg)
                            .then(
                                if (chrome.artFrame == ArtFrame.BEVEL || chrome.artFrame == ArtFrame.PIXEL) {
                                    Modifier.border(
                                        1.dp,
                                        if (playing) colors.lineActive else colors.line,
                                        RoundedCornerShape(artRadius),
                                    )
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
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(artRadius)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    Text(
                        text = buildAnnotatedString {
                            if (chrome.playingMark == PlayingMark.BRACKETS && playing) {
                                withStyle(SpanStyle(color = bracketColor, fontFamily = themeBodyFont())) {
                                    append("[")
                                }
                            }
                            withStyle(
                                SpanStyle(
                                    color = titleColor,
                                    fontFamily = themeDisplayFont(),
                                    fontWeight = if (spec.typography.singleWeight) FontWeight.Normal else FontWeight.Bold,
                                    letterSpacing = titleLetterSpacing,
                                ),
                            ) {
                                append(displayTitle)
                            }
                            if (chrome.playingMark == PlayingMark.BRACKETS && playing) {
                                withStyle(SpanStyle(color = bracketColor, fontFamily = themeBodyFont())) {
                                    append("]")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                when {
                                    playing && chrome.invertPlaying -> colors.onAccent.copy(alpha = 0.2f)
                                    playing -> colors.mutedWash
                                    else -> colors.redWash
                                },
                                RoundedCornerShape(chrome.playHitRadius.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (playing) chrome.playGlyphActive else chrome.playGlyphIdle,
                            color = when {
                                playing && chrome.invertPlaying -> colors.onAccent
                                playing -> colors.muted
                                else -> colors.red
                            },
                            fontSize = 14.sp,
                            fontFamily = themeBodyFont(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Удалить ${station.title}" }
                            .clickable { onRemove(station.id) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "×",
                            color = if (playing && chrome.invertPlaying) colors.onAccent else colors.muted,
                            fontSize = 22.sp,
                            lineHeight = 22.sp,
                            fontFamily = themeBodyFont(),
                        )
                    }
                }
                if (song.isNotEmpty() || site.isNotEmpty() || facts.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(start = 68.dp, top = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (song.isNotEmpty()) {
                            Text(
                                text = song,
                                color = secondaryColor,
                                fontFamily = themeBodyFont(),
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (site.isNotEmpty()) {
                            Text(
                                text = site,
                                color = secondaryColor,
                                fontFamily = themeBodyFont(),
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (facts.isNotEmpty()) {
                            Text(
                                text = facts,
                                color = secondaryColor,
                                fontFamily = themeBodyFont(),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.PlayingMark(mark: PlayingMark, active: Boolean, color: androidx.compose.ui.graphics.Color) {
    if (!active) return
    when (mark) {
        PlayingMark.BRACKETS -> Unit
        PlayingMark.CHEVRON -> {
            Text(
                text = "»",
                color = color,
                fontSize = 16.sp,
                fontFamily = themeBodyFont(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 10.dp),
            )
        }
        PlayingMark.SCAN -> {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(color),
            )
        }
        PlayingMark.BAR -> {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(color),
            )
        }
    }
}
