package com.radi0dud3.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.radi0dud3.app.theme.currentThemeSpec
import com.radi0dud3.app.theme.themeBodyFont
import com.radi0dud3.app.theme.themeDisplayFont
import com.radi0dud3.app.theme.themeDisplayStyle
import com.radi0dud3.app.theme.themeSectionStyle
import com.radi0dud3.app.ui.components.AddStationForm
import com.radi0dud3.app.ui.components.HeaderBorder
import com.radi0dud3.app.ui.components.MiniPlayer
import com.radi0dud3.app.ui.components.StationCard
import com.radi0dud3.app.ui.components.StatusCursor
import com.radi0dud3.app.ui.components.ThemeSurface
import com.radi0dud3.core.util.findStationById
import com.radi0dud3.core.util.formatUpdatedAt
import com.radi0dud3.core.util.homeStatus

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val spec = currentThemeSpec()
    val colors = spec.colors
    var input by rememberSaveable { mutableStateOf("") }

    val stations = uiState.nowPlaying?.stations.orEmpty()
    val current = findStationById(stations, uiState.playingId)
    val stamp = formatUpdatedAt(uiState.nowPlaying?.updatedAt)
    val status = homeStatus(uiState.playError, uiState.fetchFailed, stamp)
    val chipRadius = minOf(spec.shape.radiusControl, 10f).dp

    Box(Modifier.fillMaxSize().background(colors.bg)) {
        ThemeSurface()
        Scaffold(
            containerColor = colors.bg.copy(alpha = 0f),
            bottomBar = {
                if (current != null) {
                    MiniPlayer(station = current, onStop = viewModel::stopPlayback)
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                HeaderBorder {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = colors.text,
                                            fontFamily = themeDisplayFont(),
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    ) {
                                        append(spec.voice.brandPrimary)
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = colors.red,
                                            fontFamily = themeDisplayFont(),
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    ) {
                                        append(spec.voice.brandAccent)
                                    }
                                },
                                style = themeDisplayStyle(),
                                fontSize = 22.sp,
                            )
                            Text(
                                spec.voice.subtitle,
                                color = colors.muted,
                                fontSize = 12.sp,
                                fontFamily = themeBodyFont(),
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(0.52f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .background(
                                        when {
                                            status.error -> colors.errorWash
                                            spec.shape.panelFill -> colors.panel
                                            else -> colors.bg
                                        },
                                        RoundedCornerShape(chipRadius),
                                    )
                                    .border(
                                        spec.shape.borderWidth.dp,
                                        if (status.error) colors.error else colors.line,
                                        RoundedCornerShape(chipRadius),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (status.live) {
                                    Box(
                                        Modifier
                                            .padding(end = 7.dp)
                                            .size(7.dp)
                                            .background(colors.live, RoundedCornerShape(4.dp)),
                                    )
                                }
                                Text(
                                    status.text,
                                    color = if (status.error) colors.error else colors.muted,
                                    fontSize = 12.sp,
                                    fontFamily = themeBodyFont(),
                                    maxLines = 1,
                                )
                                StatusCursor(status.live)
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .semantics { contentDescription = "Настройки" }
                                    .clickable { navController.navigate("settings") }
                                    .background(
                                        if (spec.shape.panelFill) colors.panel else colors.bg,
                                        RoundedCornerShape(spec.shape.radiusControl.dp),
                                    )
                                    .border(
                                        spec.shape.borderWidth.dp,
                                        colors.line,
                                        RoundedCornerShape(spec.shape.radiusControl.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "⚙",
                                    fontSize = 18.sp,
                                    color = colors.muted,
                                    fontFamily = themeBodyFont(),
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 16.dp,
                        bottom = 18.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            spec.voice.sectionStations.uppercase(),
                            color = colors.muted,
                            fontSize = 11.sp,
                            style = themeSectionStyle(),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp).padding(bottom = 12.dp),
                        )
                        AddStationForm(
                            value = input,
                            onValueChange = { input = it },
                            onSubmit = {
                                viewModel.addFromInput(input)
                                if (uiState.addState.kind == AddKind.OK) input = ""
                            },
                            disabled = uiState.addState.adding,
                            message = uiState.addState.message,
                            kind = uiState.addState.kind,
                            candidates = uiState.addState.candidates,
                            onPick = { candidate ->
                                viewModel.addCandidate(candidate)
                                input = ""
                            },
                        )
                        if (uiState.isLoading && uiState.nowPlaying == null) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    color = colors.red,
                                    modifier = Modifier.padding(vertical = 16.dp).size(36.dp),
                                )
                            }
                        }
                        if (!uiState.isLoading && stations.isEmpty()) {
                            Text(
                                spec.voice.emptyList,
                                color = colors.muted,
                                fontFamily = themeBodyFont(),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                    items(stations, key = { it.id }) { station ->
                        StationCard(
                            station = station,
                            playingId = uiState.playingId,
                            onPlay = viewModel::togglePlay,
                            onRemove = viewModel::removeStation,
                        )
                    }
                }
            }
        }
    }
}
