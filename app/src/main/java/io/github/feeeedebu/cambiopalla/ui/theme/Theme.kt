package io.github.feeeedebu.cambiopalla.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colori fissi ad alto contrasto: in palestra la luce è forte, niente colori dinamici di sistema.
private val BluPalla = Color(0xFF0B4F9C)
private val GialloPalla = Color(0xFFF5B700)

private val LightColors = lightColorScheme(
    primary = BluPalla,
    onPrimary = Color.White,
    secondary = GialloPalla,
    onSecondary = Color.Black,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CC3FF),
    onPrimary = Color(0xFF002F66),
    secondary = GialloPalla,
    onSecondary = Color.Black,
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
