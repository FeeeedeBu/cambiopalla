package io.github.feeeedebu.cambiopalla.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colori fissi ad alto contrasto: in palestra la luce è forte, niente colori dinamici di sistema.
// Superfici neutre (non le tinte lilla di default di Material) e contenitori nel blu dell'app.
private val BluPalla = Color(0xFF0B4F9C)
private val GialloPalla = Color(0xFFF5B700)
private val BluChiaro = Color(0xFFD6E3FF)
private val BluNotte = Color(0xFF001B3E)

private val LightColors = lightColorScheme(
    primary = BluPalla,
    onPrimary = Color.White,
    primaryContainer = BluChiaro,
    onPrimaryContainer = BluNotte,
    secondary = GialloPalla,
    onSecondary = Color.Black,
    secondaryContainer = BluChiaro,
    onSecondaryContainer = BluNotte,
    background = Color(0xFFFCFCFF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFCFCFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF43474E),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6D0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F7FB),
    surfaceContainer = Color(0xFFF0F2F7),
    surfaceContainerHigh = Color(0xFFEAEDF2),
    surfaceContainerHighest = Color(0xFFE4E7EC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF00468C),
    onPrimaryContainer = BluChiaro,
    secondary = GialloPalla,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF00468C),
    onSecondaryContainer = BluChiaro,
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF43474E),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF1A1C20),
    surfaceContainer = Color(0xFF1E2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
)

@Composable
fun CambioPallaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
