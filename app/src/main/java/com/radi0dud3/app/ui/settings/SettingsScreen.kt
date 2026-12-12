package com.radi0dud3.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.radi0dud3.app.theme.currentThemeSpec
import com.radi0dud3.app.theme.themeBodyFont
import com.radi0dud3.app.theme.themeDisplayFont
import com.radi0dud3.app.ui.components.BackButton
import com.radi0dud3.app.ui.components.ThemedPanel
import com.radi0dud3.app.ui.components.ThemeSurface
import com.radi0dud3.app.ui.home.HomeViewModel
import com.radi0dud3.core.model.themeLabel

internal const val PRIVACY_POLICY_URL =
    "https://alexey-ogorodnikov.github.io/RadioScan/privacy-policy.html"

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val themeId by viewModel.themeId.collectAsState()
    val listAction by viewModel.listAction.collectAsState()
    val context = LocalContext.current
    val spec = currentThemeSpec()
    val colors = spec.colors
    val label = themeLabel(themeId)
    val displayWeight = if (spec.typography.singleWeight) FontWeight.Normal else FontWeight.Bold

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        ThemeSurface()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bg)
                    .drawBehind {
                        drawLine(
                            colors.line,
                            Offset(0f, size.height),
                            Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackButton(onClick = { navController.popBackStack() })
                Text(
                    "Settings",
                    color = colors.text,
                    fontFamily = themeDisplayFont(),
                    fontWeight = displayWeight,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.size(40.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsListItem(
                    title = "Change theme",
                    detail = "current: $label",
                    action = "SWITCH",
                    description = "Сменить тему, текущая $label",
                    footnote = "${spec.voice.brandPrimary}${spec.voice.brandAccent} · ${spec.voice.sectionStations}",
                    onClick = viewModel::cycleTheme,
                )
                SettingsListItem(
                    title = "Save current list",
                    detail = "stations on screen now",
                    action = "SAVE",
                    description = "Сохранить текущий список станций",
                    enabled = !listAction.busy,
                    onClick = viewModel::saveStationList,
                )
                SettingsListItem(
                    title = "Load saved list",
                    detail = "the list you saved",
                    action = "LOAD",
                    description = "Загрузить сохранённый список станций",
                    enabled = !listAction.busy,
                    onClick = viewModel::loadSavedStationList,
                )
                SettingsListItem(
                    title = "Load default list",
                    detail = "top stations",
                    action = "DEFAULT",
                    description = "Загрузить список станций по умолчанию",
                    enabled = !listAction.busy,
                    onClick = viewModel::loadDefaultStationList,
                )
                SettingsListItem(
                    title = "Load default 2",
                    detail = "Radio Record",
                    action = "DEFAULT 2",
                    description = "Загрузить второй список по умолчанию",
                    enabled = !listAction.busy,
                    onClick = viewModel::loadDefault2StationList,
                )
                SettingsListItem(
                    title = "Privacy policy",
                    detail = "what this app stores and sends",
                    action = "OPEN",
                    description = "Открыть политику конфиденциальности",
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
                        if (intent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(intent)
                        }
                    },
                )
                if (listAction.message.isNotEmpty()) {
                    Text(
                        listAction.message,
                        color = if (listAction.error) colors.error else colors.muted,
                        fontFamily = themeBodyFont(),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsListItem(
    title: String,
    detail: String,
    action: String,
    description: String,
    onClick: () -> Unit,
    footnote: String? = null,
    enabled: Boolean = true,
) {
    val spec = currentThemeSpec()
    val colors = spec.colors
    val displayWeight = if (spec.typography.singleWeight) FontWeight.Normal else FontWeight.Bold
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        ThemedPanel {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        title,
                        color = colors.text,
                        fontFamily = themeBodyFont(),
                        fontSize = 16.sp,
                    )
                    Text(
                        detail,
                        color = colors.muted,
                        fontFamily = themeBodyFont(),
                        fontSize = 13.sp,
                    )
                    if (footnote != null) {
                        Text(
                            footnote,
                            color = colors.muted,
                            fontSize = 11.sp,
                            fontFamily = themeBodyFont(),
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    action,
                    color = colors.red,
                    fontFamily = themeDisplayFont(),
                    fontWeight = displayWeight,
                    fontSize = 13.sp,
                    letterSpacing = 0.3.sp,
                )
            }
        }
    }
}
