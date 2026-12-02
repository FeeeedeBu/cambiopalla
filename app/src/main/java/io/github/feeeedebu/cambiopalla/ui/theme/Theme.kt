package io.github.feeeedebu.cambiopalla.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.feeeedebu.cambiopalla.R

// Grafica "Giovanile": viola, giallo sole e menta, forme morbide, caratteri tondi.
// Colori fissi ad alto contrasto: in palestra la luce è forte, niente colori dinamici di sistema.
private val Viola = Color(0xFF5B3FD9)
private val Lilla = Color(0xFFE4DEFF)
private val Notte = Color(0xFF23194D)
private val Sole = Color(0xFFFFC83D)
private val Menta = Color(0xFF3DDBB0)
private val Corallo = Color(0xFFFF7A59)
private val SuCorallo = Color(0xFF3B0D00)

private val LightColors = lightColorScheme(
    primary = Viola,
    onPrimary = Color.White,
    primaryContainer = Lilla,
    onPrimaryContainer = Notte,
    secondary = Menta,
    onSecondary = Color(0xFF0E3B2E),
    secondaryContainer = Color(0xFFD7F7EC),
    onSecondaryContainer = Color(0xFF0E4D3B),
    tertiary = Sole,
    onTertiary = Notte,
    tertiaryContainer = Color(0xFFFFF0C2),
    onTertiaryContainer = Color(0xFF3D2E00),
    // Il punto degli avversari è corallo; error resta un rosso scuro per i testi di avviso.
    errorContainer = Corallo,
    onErrorContainer = SuCorallo,
    background = Color(0xFFF7F5FF),
    onBackground = Notte,
    surface = Color(0xFFF7F5FF),
    onSurface = Notte,
    surfaceVariant = Color(0xFFECE8FF),
    onSurfaceVariant = Color(0xFF544D7A),
    outline = Color(0xFF7A72A6),
    outlineVariant = Color(0xFFD6D0F2),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1EEFF),
    surfaceContainer = Color(0xFFECE8FF),
    surfaceContainerHigh = Color(0xFFE6E1FF),
    surfaceContainerHighest = Color(0xFFE0DAFC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC9BFFF),
    onPrimary = Color(0xFF2B1A84),
    primaryContainer = Color(0xFF4328B8),
    onPrimaryContainer = Lilla,
    secondary = Menta,
    onSecondary = Color(0xFF003828),
    secondaryContainer = Color(0xFF005140),
    onSecondaryContainer = Color(0xFFA6F5DA),
    tertiary = Sole,
    onTertiary = Notte,
    tertiaryContainer = Color(0xFF5C4500),
    onTertiaryContainer = Color(0xFFFFF0C2),
    errorContainer = Corallo,
    onErrorContainer = SuCorallo,
    background = Color(0xFF14112A),
    onBackground = Color(0xFFE7E2FF),
    surface = Color(0xFF14112A),
    onSurface = Color(0xFFE7E2FF),
    surfaceVariant = Color(0xFF3A3557),
    onSurfaceVariant = Color(0xFFCBC4EA),
    outline = Color(0xFF948DB5),
    outlineVariant = Color(0xFF3A3557),
    surfaceContainerLowest = Color(0xFF0F0C22),
    surfaceContainerLow = Color(0xFF1C1834),
    surfaceContainer = Color(0xFF211C3B),
    surfaceContainerHigh = Color(0xFF2B2646),
    surfaceContainerHighest = Color(0xFF363052),
)

/** Colori del tabellone dello scouting live: viola con i numeri gialli, in chiaro e in scuro. */
@Immutable
data class ColoriTabellone(val sfondo: Color, val testo: Color, val numeri: Color)

private val TabelloneChiaro = ColoriTabellone(sfondo = Viola, testo = Color.White, numeri = Sole)
private val TabelloneScuro = ColoriTabellone(sfondo = Color(0xFF3A2A9E), testo = Color(0xFFE7E2FF), numeri = Sole)

val LocalTabellone = staticCompositionLocalOf { TabelloneChiaro }

// Font inclusi nell'APK (variabili, licenza OFL in assets/licenze): funzionano anche senza rete.
private fun variabile(res: Int, peso: Int) =
    Font(res, FontWeight(peso), variationSettings = FontVariation.Settings(FontVariation.weight(peso)))

/** Fredoka: titoli e numeri. */
val Fredoka = FontFamily(
    variabile(R.font.fredoka, 400),
    variabile(R.font.fredoka, 500),
    variabile(R.font.fredoka, 600),
    variabile(R.font.fredoka, 700),
)

/** Nunito: testo, etichette e pulsanti. */
val Nunito = FontFamily(
    variabile(R.font.nunito, 400),
    variabile(R.font.nunito, 500),
    variabile(R.font.nunito, 600),
    variabile(R.font.nunito, 700),
    variabile(R.font.nunito, 800),
)

private val Base = Typography()

private fun TextStyle.titolo(peso: FontWeight = FontWeight.SemiBold) = copy(fontFamily = Fredoka, fontWeight = peso)
private fun TextStyle.testo(peso: FontWeight? = null) = copy(fontFamily = Nunito, fontWeight = peso ?: fontWeight)

private val Tipografia = Typography(
    displayLarge = Base.displayLarge.titolo(),
    displayMedium = Base.displayMedium.titolo(),
    displaySmall = Base.displaySmall.titolo(),
    headlineLarge = Base.headlineLarge.titolo(),
    headlineMedium = Base.headlineMedium.titolo(),
    headlineSmall = Base.headlineSmall.titolo(),
    titleLarge = Base.titleLarge.titolo(),
    titleMedium = Base.titleMedium.titolo(FontWeight.Medium),
    titleSmall = Base.titleSmall.titolo(FontWeight.Medium),
    bodyLarge = Base.bodyLarge.testo(),
    bodyMedium = Base.bodyMedium.testo(),
    bodySmall = Base.bodySmall.testo(),
    labelLarge = Base.labelLarge.testo(FontWeight.Bold),
    labelMedium = Base.labelMedium.testo(FontWeight.Bold),
    labelSmall = Base.labelSmall.testo(FontWeight.Bold),
)

private val Forme = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CambioPallaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalTabellone provides if (darkTheme) TabelloneScuro else TabelloneChiaro) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Tipografia,
            shapes = Forme,
            content = content,
        )
    }
}
