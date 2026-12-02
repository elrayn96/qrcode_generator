package mz.gqr.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import mz.gqr.android.core.designsystem.GqrTheme
import mz.gqr.android.core.navigation.GqrNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = getSharedPreferences("gqr_appearance", MODE_PRIVATE)
        setContent {
            var mode by remember { mutableStateOf(preferences.getString("theme", "system") ?: "system") }
            val systemDark = isSystemInDarkTheme()
            val dark = when (mode) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }
            fun changeMode(value: String) {
                mode = value
                preferences.edit().putString("theme", value).apply()
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            GqrTheme(dark) {
                GqrNavigation(dark, { changeMode(if (dark) "light" else "dark") }, { changeMode("system") })
            }
        }
    }
}
