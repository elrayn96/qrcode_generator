package mz.gqr.android.core.designsystem

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import mz.gqr.android.R

val BrandPurple = Color(0xFF6D28D9)
val BrandOnPurple = Color.White
val QrOnWhite = Color(0xFF5D536B)

private val LightColors = lightColorScheme(
    primary = BrandPurple, onPrimary = BrandOnPurple,
    primaryContainer = Color(0xFFECE7FC), onPrimaryContainer = Color(0xFF482087),
    background = Color(0xFFFAF8FF), onBackground = Color(0xFF211A30),
    surface = Color.White, onSurface = Color(0xFF211A30),
    surfaceVariant = Color(0xFFF0ECF8), onSurfaceVariant = Color(0xFF5D536B),
    outlineVariant = Color(0xFFE3DDEC),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFC4B5FD), onPrimary = Color(0xFF211044),
    primaryContainer = Color(0xFF34244F), onPrimaryContainer = Color(0xFFE8DFFF),
    background = Color(0xFF14111C), onBackground = Color(0xFFF5F0FF),
    surface = Color(0xFF211C2D), onSurface = Color(0xFFF5F0FF),
    surfaceVariant = Color(0xFF2D263C), onSurfaceVariant = Color(0xFFC9BDD9),
    outlineVariant = Color(0xFF493F59),
)

// Bundled fonts bypass the manufacturer's user-selected handwriting font.
private val GqrFont = FontFamily(
    Font(R.font.open_sans_regular, FontWeight.Normal),
    Font(R.font.open_sans_semibold, FontWeight.Medium),
    Font(R.font.open_sans_semibold, FontWeight.SemiBold),
    Font(R.font.open_sans_bold, FontWeight.Bold),
)
private val GqrTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = GqrFont),
        displayMedium = displayMedium.copy(fontFamily = GqrFont),
        displaySmall = displaySmall.copy(fontFamily = GqrFont),
        headlineLarge = headlineLarge.copy(fontFamily = GqrFont),
        headlineMedium = headlineMedium.copy(fontFamily = GqrFont),
        headlineSmall = headlineSmall.copy(fontFamily = GqrFont),
        titleLarge = titleLarge.copy(fontFamily = GqrFont),
        titleMedium = titleMedium.copy(fontFamily = GqrFont),
        titleSmall = titleSmall.copy(fontFamily = GqrFont),
        bodyLarge = bodyLarge.copy(fontFamily = GqrFont),
        bodyMedium = bodyMedium.copy(fontFamily = GqrFont),
        bodySmall = bodySmall.copy(fontFamily = GqrFont),
        labelLarge = labelLarge.copy(fontFamily = GqrFont),
        labelMedium = labelMedium.copy(fontFamily = GqrFont),
        labelSmall = labelSmall.copy(fontFamily = GqrFont),
    )
}

@Composable
fun GqrTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors,
        typography = GqrTypography, content = content)
}
