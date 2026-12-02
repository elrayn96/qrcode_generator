package mz.gqr.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BootstrapScreen() }
    }
}

@Preview(showBackground = true)
@Composable
fun BootstrapScreen() {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFFC4B5FD), onPrimary = Color(0xFF211044),
            background = Color(0xFF14111C), surface = Color(0xFF211C2D),
            onBackground = Color(0xFFF5F0FF), onSurface = Color(0xFFF5F0FF))
    } else {
        lightColorScheme(primary = Color(0xFF6D28D9), onPrimary = Color.White,
            background = Color(0xFFFAF8FF), surface = Color.White,
            onBackground = Color(0xFF211A30), onSurface = Color(0xFF211A30))
    }
    MaterialTheme(colorScheme = colors) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.bootstrap_message), color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}
