package kz.sukaloriya.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Диаграмма түстері: ақшыл да, қараңғы режимде де бірдей. */
object AppColors {
    val Protein = Color(0xFFF08A5D)
    val Fat = Color(0xFFF2C14E)
    val Carbs = Color(0xFF5CC8B8)
    val Water = Color(0xFF4DB5EA)
    val HeroStart = Color(0xFF2F8455)
    val HeroEnd = Color(0xFF1F6340)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF2A7549),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EEDC),
    onPrimaryContainer = Color(0xFF0E3820),
    secondary = Color(0xFF0B6A94),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5EEDC),
    onSecondaryContainer = Color(0xFF0E3820),
    background = Color(0xFFF2F6F2),
    surface = Color(0xFFF2F6F2),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AD6A4),
    onPrimary = Color(0xFF0A3319),
    primaryContainer = Color(0xFF24503A),
    onPrimaryContainer = Color(0xFFD5EEDC),
    secondary = Color(0xFF8BCDF0),
    onSecondary = Color(0xFF00344B),
    secondaryContainer = Color(0xFF24503A),
    onSecondaryContainer = Color(0xFFD5EEDC),
    background = Color(0xFF101512),
    surface = Color(0xFF101512),
    surfaceContainer = Color(0xFF1B231E),
    surfaceContainerHigh = Color(0xFF1F2822),
    surfaceContainerHighest = Color(0xFF1F2822),
)

@Composable
fun SuKaloriyaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
