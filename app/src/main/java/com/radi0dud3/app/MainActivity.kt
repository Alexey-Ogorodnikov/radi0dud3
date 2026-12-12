package com.radi0dud3.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.radi0dud3.app.theme.Radi0Dud3Theme
import com.radi0dud3.app.ui.home.HomeScreen
import com.radi0dud3.app.ui.home.HomeViewModel
import com.radi0dud3.app.ui.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            val navController = rememberNavController()
            val viewModel: HomeViewModel = hiltViewModel()
            val themeId by viewModel.themeId.collectAsState()
            Radi0Dud3Theme(themeId = themeId) {
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") { HomeScreen(navController, viewModel) }
                    composable("settings") { SettingsScreen(navController, viewModel) }
                }
            }
        }
    }
}
