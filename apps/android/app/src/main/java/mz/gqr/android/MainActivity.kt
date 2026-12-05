package mz.gqr.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mz.gqr.android.core.preferences.*
import mz.gqr.android.core.designsystem.GqrTheme
import mz.gqr.android.core.navigation.GqrNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val legacy = getSharedPreferences("gqr_appearance", MODE_PRIVATE)
        val preferences = LocalPreferences(applicationContext)
        setContent {
            val scope = rememberCoroutineScope()
            val prefs by preferences.state.collectAsStateWithLifecycle(initialValue = AppPreferences(theme = legacy.getString("theme", "system") ?: "system"))
            val mode = prefs.theme
            val systemDark = isSystemInDarkTheme()
            val dark = when (mode) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }
            fun changeMode(value: String) {
                scope.launch {
                    try { preferences.theme(value) }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: java.io.IOException) {
                        android.widget.Toast.makeText(this@MainActivity, "Não foi possível guardar o tema.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            GqrTheme(dark) {
                GqrNavigation(dark, { changeMode(if (dark) "light" else "dark") }, { changeMode("system") }, prefs, preferences)
            }
        }
    }
}
